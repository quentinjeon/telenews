# 파이프라인 점검: 뉴스 → 클러스터 → 배포 + 테마별 상위노출

- **작성일**: 2026-05-24
- **대상**: `openclaw-news/backend`
- **관점**: "내가 각 카테고리의 편집장이라면" — 실시간성·속보·노출 우선순위·품질 보증을 어떻게 판단할 것인가
- **사용자 질문 요약**:
  1. 뉴스가 자동 클러스터링으로 넘어갈지 판단이 잘 되어 있는가?
  2. 기사가 잘 클러스터링되고 있고, 잘 배포되고 있는가?
  3. 실시간성·속보를 잘 표출해내는가?

> 공시 클러스터링 이슈(회사별 vs 발행주체별)는 별도 문서: `2026-05-24-disclosure-clustering-improvement.md`

---

## 0. TL;DR — 편집장의 한 줄 평

| 항목 | 평가 | 비고 |
|---|---|---|
| **수집 → 임베딩 진입 판단** | 🟡 보통 | "들어갈지 말지"의 명시적 게이트가 약함. 사실상 *모든* SUMMARIZED 기사가 임베딩 대기열에 들어감 |
| **클러스터링 알고리즘 자체** | 🟢 양호 | Online threshold + centroid 갱신, 합리적. 단 임계값(0.62)이 너무 관대해 보임 |
| **공시 클러스터링** | 🔴 결함 | 종목이 다른데 임베딩 유사도만으로 묶이는 게이트 부재 — **별도 문서 참조** |
| **자동 발행 정책** | 🟢 양호 | "신뢰 매체 + 멤버 ≥ 3 OR 단독+importance ≥ 0.7" — 보수적이고 합리적 |
| **테마별(카테고리별) 상위노출** | 🟡 보통 | `getTrendingByCategory` 있음. 다만 카테고리 화이트리스트와 트렌딩 점수가 분리돼 운영 튜닝이 흩어져 있음 |
| **실시간성·속보** | 🔴 약함 | "속보"의 1급 개념이 없음. 단발성 high-importance가 트렌딩 점수의 `ln(memberCount+1)`에 묻힘 |

**핵심 결론 3가지**:
1. **속보(breaking) 신호가 1급 개념으로 없음** — 단일 신뢰 매체에서 high-impact 한 건이 떴을 때, 후속 기사 2~3건이 들어오기 전까지는 트렌딩에 노출되기 어렵다. 편집장이라면 "단독+high importance"는 즉시 노출하고 후속 기사가 들어오면 자연스럽게 묶이는 흐름이 필요.
2. **클러스터 진입 자체에 품질 게이트가 없음** — title이 너무 짧거나 summary가 비어도 임베딩이 생성되고, 결과적으로 노이즈 클러스터가 양산될 위험.
3. **테마별 상위노출의 다양성 보증 장치 없음** — 같은 종목 클러스터 5~6개가 한 카테고리 상위를 도배할 수 있음. 편집장이라면 같은 회사/같은 출처가 상위에 중복 노출되는 걸 막는 De-dup 로직이 필요.

---

## 1. 파이프라인 전체 흐름 (편집장 시점)

```
┌─────────────────────────────────────────────────────────────────────────┐
│  ① 수집  (RSS 19사 / Telegram / DART)                                  │
│     ScrapingScheduler  →  Article.DRAFT                                 │
└────────────────────┬────────────────────────────────────────────────────┘
                     │ contentType, category, importanceScore 결정
                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  ② 요약·분류  (Ollama qwen2.5:3b)                                       │
│     OllamaSummarizerAdapter  →  Article.SUMMARIZED + summary/keywords  │
│     ※ 자동 발행 high-impact 공시는 여기서 바로 PUBLISHED 분기            │
└────────────────────┬────────────────────────────────────────────────────┘
                     │ embedding_status=PENDING 으로 마킹
                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  ③ 임베딩  (bge-m3 1024d, 1분 주기, batch=200)                          │
│     GenerateEmbeddingUseCase                                            │
│     embedding_text = title + "\n" + summary  (최대 1200자)              │
└────────────────────┬────────────────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  ④ 클러스터링  (2분 주기, batch=50, half NEWS + half DISCLOSURE)        │
│     AssignArticleToClusterUseCase                                       │
│     NEWS:        threshold=0.62, window=12h                             │
│     DISCLOSURE:  ①정정공시 강제흡수 → ②동일종목+유형 룰 → ③임베딩 0.65 │
└────────────────────┬────────────────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  ⑤ 자동 발행 판정  (ApplyClusterPublishRulesUseCase)                    │
│     멤버≥3 + 신뢰소스 + avg importance≥0.5 + 화이트리스트 카테고리      │
│     OR 단독 멤버 + 신뢰소스 + importance≥0.7                            │
└────────────────────┬────────────────────────────────────────────────────┘
                     │
                     ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  ⑥ 노출  (프론트 /api/v1/clusters/trending[/by-category])               │
│     GetTrendingClustersUseCase                                          │
│     정렬: trendingScore = ln(members+1) × exp(-0.087·hours) × bonuses  │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 2. 단계별 정밀 점검

### 2.1 ① 수집 → ② 요약 분기

**관찰:**
- RSS는 `needsScraping()`이 채널별 `scrapeIntervalSeconds`를 보고 throttle.
- DART는 10분 주기, page=5 (≈ 500건/사이클).
- Telegram은 5분 주기, 증분 수집.

**편집장 시점 평가:**
- ✅ **잘 됨**: URL 기반 중복 (RSS) + `dart_rcept_no`/`content_hash` 이중 중복 방지 (DART) — 같은 사건 중복 수집 차단됨.
- ⚠️ **약점**: 수집 단계에서 "이 기사가 클러스터링 가치가 있는가"를 판단하지 않음. 부고/날씨/광고성 보도자료까지 모두 임베딩 대기열에 들어감.
- ⚠️ **약점**: Telegram 채널이 "어떤 신뢰도"의 채널인지 메타데이터 부재. RSS의 `trustedSources` 화이트리스트와 결이 다름.

**개선 제안 (저비용):**
- `Article` 단계에서 `is_clusterable: Boolean` 컬럼 추가. 부고/광고/날씨 등 카테고리는 false로 마킹 → 임베딩 자체를 스킵하면 GPU 시간 절약.

---

### 2.2 ② 요약 → ③ 임베딩

**관찰** (`GenerateEmbeddingUseCase:122-126`):
```kotlin
private fun buildEmbeddingText(article: Article): String {
    val title = article.title.trim()
    val summary = article.summary.trim().take(MAX_TEXT_LEN - title.length - 1)
    return if (summary.isBlank()) title else "$title\n$summary"
}
```

**편집장 시점 평가:**
- 🟢 **합리적**: bge-m3는 8K 토큰까지 받으니 1200자 자르기는 적절.
- ⚠️ **숨은 위험**: title이 빈 문자열일 가능성 차단 안 됨. RSS title이 누락된 경우 summary만으로 임베딩 → 의미가 일반화돼 무관 클러스터에 흡수될 위험.
- ⚠️ **공시에서의 위험 (핵심)**: title = `[삼성전자] 주요사항보고서(타법인주식및출자증권취득결정)` 같은 패턴. **회사명**은 1개 토큰이지만 **보고서명**이 길고 표준화돼 있어, 다른 회사 같은 유형의 공시는 임베딩이 매우 비슷해진다. → 별도 문서 참조.

**개선 제안:**
- 임베딩 텍스트에 종목코드/카테고리 같은 "구조적 라벨"을 prefix로 붙여 다른 카테고리/종목과 자연 분리:
  ```
  [DISCLOSURE|005930|증자] [삼성전자] 주요사항보고서…
  ```
  (bge-m3는 구조적 라벨도 의미 벡터로 인코딩함)

---

### 2.3 ④ 클러스터링 — NEWS

**관찰** (`AssignArticleToClusterUseCase:165-183`):
- 12시간 윈도우 활성 클러스터의 centroid와 코사인 유사도 비교.
- 최대 유사도 ≥ 0.62 → 흡수, 아니면 신규 생성.
- centroid는 (기존*memberCount + 신규) / (memberCount+1) 가중 평균.

**편집장 시점 평가:**
- 🟢 **합리적**: 단순한 online threshold 클러스터링은 뉴스 도메인에서 검증된 방식.
- ⚠️ **임계값 0.62는 다소 관대**: bge-m3 코사인은 의미 무관한 한국어 뉴스끼리도 0.55~0.6 나오는 경우가 잦음. 0.62는 "같은 사건" 보장이 약함. 0.70(원래 기본값)으로 되돌리고, 단순 *주제 유사*는 별도 "테마 추천" 레이어로 분리하는 게 편집장 관점에선 깔끔.
- ⚠️ **centroid 드리프트 문제**: 한 클러스터에 20건 흡수되면 centroid가 평균쪽으로 이동 → 정작 21번째 신규 사건은 흡수되지 않거나, 무관 사건이 흡수되는 경계 사례 가능. 멤버 수 상한(예: 30건)을 두거나 centroid drift 모니터링 필요.

**개선 제안:**
- 카테고리 게이트: `cluster.category == article.category` 일 때만 흡수 (이미 메타데이터에 있음, 코드에서는 아직 안 씀).
- `findMostSimilarCluster` 단계에서 카테고리가 다른 후보는 제외.

---

### 2.4 ④ 클러스터링 — DISCLOSURE

**관찰** (`AssignArticleToClusterUseCase:120-160`):
3단계 우선순위:
1. 정정공시 → 동일 종목 7일 내 원본 클러스터에 강제 흡수 (sim=1.0)
2. 동일 종목 + 동일 유형 활성 클러스터 → 임계값 무시 흡수
3. 임베딩 ≥ 0.65 → 흡수, 아니면 신규

**편집장 시점 평가:**
- 🟢 **잘 된 부분**: 정정공시 자동 흡수 — 편집장이 매번 손으로 잇는 작업을 자동화. 훌륭.
- 🟢 **잘 된 부분**: 동일 종목+유형 룰 — "같은 회사의 같은 유형 공시는 같은 사건"이라는 도메인 지식이 코드에 명시돼 있음.
- 🔴 **결함**: "다른 종목이면 절대 묶지 마라"는 가드가 **없음**. 3단계의 임베딩 폴백이 이를 우회할 수 있음 → **별도 문서 참조**.

---

### 2.5 ⑤ 자동 발행 (`ApplyClusterPublishRulesUseCase`)

**관찰**:
```
다중 멤버 자동발행:  memberCount ≥ 3 AND hasTrustedSource AND avgImportance ≥ 0.5
                    AND category ∈ 화이트리스트
단독 자동발행:       hasTrustedSource AND importance ≥ 0.7
```

**편집장 시점 평가:**
- 🟢 **균형 잡힘**: "혼자 떠들면 importance 높아야" + "여럿이 떠들면 평균만 OK" — 편집장의 "복수 출처 컨펌" 본능과 일치.
- 🟢 **카테고리 화이트리스트**: 광고/연예 카테고리를 자동 발행에서 빼는 안전장치 좋음.
- ⚠️ **`diagnoseSkipReason`이 로그로만 나감**: 어떤 클러스터가 왜 안 떴는지를 운영자가 사후 디버깅하기 어려움. 클러스터 엔티티에 `last_skip_reason` 컬럼이 있으면 좋겠음.
- 🔴 **속보 처리 약점**: importance 0.7 미만의 단독 신뢰 매체 속보는 후속 기사가 들어오기 전까진 잠자고 있음. 편집장이라면 "이건 단독이지만 즉시 띄워야 한다"고 판단할 사건이 묻힘.

**개선 제안:**
- "Breaking" 1급 플래그 도입: `category ∈ {증시, 거시경제, 정치}` AND `importance ≥ 0.85` AND `매체.tier == TIER_1` 이면 단독이라도 즉시 PENDING_REVIEW가 아닌 BREAKING으로 분류 → 별도 슬롯에 노출.

---

### 2.6 ⑥ 노출 — 트렌딩 점수

**관찰** (`ArticleCluster.kt:85-95`):
```
score = ln(memberCount + 1)
      × exp(-0.087 × hoursSinceUpdate)   ← 12h 후 0.35
      × (sourceCount ≥ 3 ? 1.2 : 1.0)
      × (hasTrustedSource ? 1.15 : 1.0)
```

**편집장 시점 평가:**
- 🟢 **로그 가중**: 멤버 1→3 증가가 3→100 증가보다 가산점이 큼. "사건이 처음 확산되는 순간"을 잘 잡음. 합리적.
- 🟢 **12시간 반감**: 뉴스의 신선도와 잘 맞음.
- ⚠️ **importance 가중치 부재**: 클러스터의 `avgImportance`가 트렌딩 점수에 안 들어감. "중요한 사건이지만 멤버가 적은" 케이스가 묻힘.
- ⚠️ **velocity 신호 없음 (기본 점수)**: `ClusterRankingService.computeAdvancedScore`에는 30분/1시간 velocity가 있지만, *기본* `trendingScore`에는 없음. 둘이 따로 굴러가는 게 운영 복잡도를 높임.

**개선 제안:**
- 기본 점수에 importance 가중 포함:
  ```
  score = ln(members+1) × avgImportance × decay × bonuses
  ```
- velocity는 그대로 advanced에만 두되, 기본 점수와의 사용 분기를 명확히.

---

### 2.7 ⑥ 노출 — 테마(카테고리)별 상위노출

**관찰** (`GetTrendingClustersUseCase:35-50`):
```kotlin
fun getTrending(category: ArticleCategory?, windowHours=12, minMembers=2, limit=10)
```
- 카테고리 필터 + 트렌딩 점수 정렬.
- `/api/v1/clusters/trending/by-category`는 카테고리별 묶음 응답.

**편집장 시점 평가:**
- 🟢 **API 형태**: 카테고리별 묶어 보여주는 패턴 적절.
- 🔴 **다양성 보증 부재**: 같은 종목 클러스터가 5개 떴을 때 모두 상위에 노출되면 신문 1면이 한 회사 도배. 편집장이라면 "1개 회사당 상위 N건만" 같은 De-dup이 필요.
- 🔴 **시간 다양성 부재**: 최근 1시간 내 사건이 12시간 전 사건보다 점수에서 밀릴 수 있음 (decay가 약함). 편집장이라면 "방금 일어난 일"을 별도 슬롯에 띄움.
- ⚠️ **minMembers=2 기본값**: 단독 속보(멤버=1)는 by-category에 안 뜸. 위 2.5에서 지적한 속보 처리 부재와 같은 문제.

**개선 제안:**
- 응답 후처리:
  1. 같은 `stockCode`/같은 `topSource` 클러스터는 카테고리당 최대 1개만 노출 (필요시 "관련 클러스터" 묶음으로 접기).
  2. `breakingClusters` 별도 슬롯 분리 (멤버=1이라도 importance≥0.85 + trusted).
  3. `freshClusters` (최근 30분 내 생성) 별도 슬롯.

---

## 3. 실시간성·속보 처리 — 편집장 진단

### 3.1 현재 구조의 "속보 시계열"

| t (분) | 이벤트 | 시스템 상태 |
|---|---|---|
| 0 | 신뢰 매체 A가 단독 속보 송출 (RSS) | RSS 채널 scrape 대기 |
| 0~5 | RSS scrape 사이클 도착 | Article.DRAFT 저장 |
| 5~7 | 즉시 분류 규칙 + Ollama 요약 (2분 주기) | Article.SUMMARIZED |
| 7~8 | 임베딩 사이클 (1분 주기) | embedding_status=COMPLETED |
| 8~10 | 클러스터링 사이클 (2분 주기) | 신규 클러스터 (단독 멤버) |
| 10~15 | 자동 발행 사이클 (5분 주기) | importance≥0.7이면 발행 |
| 15~20 | 트렌딩 재계산 + 프론트 polling | 노출 |

**편집장 한줄평**: **사건 발생 → 노출까지 평균 15~20분.** 카카오톡 뉴스봇 수준은 가능하지만, "지금 시장에 영향 줄 속보"로는 느림.

### 3.2 더 빠를 수 있는 경로

| 단계 | 현재 지연 | 개선 가능성 |
|---|---|---|
| RSS scrape 주기 | 5분 | 신뢰 매체만 1분 주기로 분리 (별도 스케줄러 빈) |
| 요약 주기 | 2분 | importance hint 있는 기사는 즉시 처리 (이벤트 큐) |
| 임베딩 주기 | 1분 | 이미 적정. 단, breaking 마커 있으면 즉시 처리 |
| 클러스터링 주기 | 2분 | breaking은 동기 처리 (요약 완료 시 즉시) |
| 자동 발행 주기 | 5분 | breaking 클러스터는 트리거 호출 (이벤트) |

**제안**: "breaking lane"을 도입. 신뢰 매체 + 일부 키워드 패턴 (예: "긴급", "속보", "단독" 또는 importance hint ≥ 0.85) 매칭 시:
1. 일반 큐가 아닌 우선 큐로 라우팅
2. 각 단계가 동기적으로 이어짐 (이벤트 chain)
3. 별도 `/api/v1/clusters/breaking` 엔드포인트로 즉시 노출

---

## 4. 카테고리별 편집 품질 체크 (편집장 시뮬레이션)

### 4.1 시뮬레이션: "내가 시황(MARKET) 카테고리 편집장이라면"

**아침 8시, 미국장 마감 직후 RSS 30건 유입 가정**

| 체크 항목 | 현재 시스템 응답 | 편집장 기대 |
|---|---|---|
| 같은 사건의 매체별 보도가 묶이는가? | ✅ 임베딩 0.62 임계값이면 묶임 | OK |
| 다우/나스닥/S&P 별로 분리되는가? | ⚠️ 임베딩에 따라 다름. 같이 묶일 가능성 | 분리되어야 |
| "코스피 개장 전 체크" 류 요약 기사가 1면 도배되는가? | 🔴 가능. 멤버 수만 보면 상위에 갈 수 있음 | 1개만 |
| 1~2시간 전 사건이 신선한 사건을 누르는가? | ⚠️ decay 약해서 가능 | 30분 내 사건 보호 |

**점수: B-**. 자동 발행은 잘 되지만 1면 편집(상위노출) 품질이 약함.

### 4.2 시뮬레이션: "내가 산업(INDUSTRY) 편집장이라면"

**오후 3시, 반도체 빅뉴스 1건 + 자동차 보도자료 5건 가정**

| 체크 항목 | 현재 시스템 응답 | 편집장 기대 |
|---|---|---|
| 반도체 빅뉴스가 즉시 떠야 | 🔴 단독 멤버라서 importance≥0.7 못 넘기면 묻힘 | 떠야 |
| 보도자료 5건이 자동차 카테고리 1면 도배? | 🔴 신뢰 매체로 분류되면 1면 도배 | 1면에 1건만 |
| 보도자료끼리는 묶여야 (5건 → 1 클러스터) | ✅ 임베딩으로 묶일 가능성 높음 | OK |

**점수: C**. 보도자료와 진짜 뉴스를 구분하는 신호가 없음.

### 4.3 시뮬레이션: "내가 공시(DISCLOSURE) 편집장이라면"

→ **별도 문서**: `2026-05-24-disclosure-clustering-improvement.md`

---

## 5. 정량 모니터링 지표 (편집장이 매일 봐야 할 것)

운영 시 다음을 일간 대시보드로 띄울 것을 권장:

### 수집 단계
- [ ] RSS 채널별 수집 성공률, scrape 평균 지연시간
- [ ] DART 일일 API 콜 수 / 한도 (20,000)
- [ ] 전문 수집 성공률 (`CONTENT_ENCODED` + `WEB_SCRAPED` 비율)

### 임베딩 단계
- [ ] PENDING 백로그 (목표: 항상 < 500건)
- [ ] 임베딩 평균 응답 시간 (bge-m3, 목표 < 1초)
- [ ] FAILED 비율 (목표 < 1%)

### 클러스터링 단계
- [ ] 신규 클러스터 / 흡수 비율 (정상: 흡수 60~70%, 신규 30~40%)
- [ ] **카테고리 불일치 흡수 비율** (있으면 알람) — 현재 코드는 불일치도 흡수함
- [ ] **공시 클러스터의 종목 일관성** — 한 클러스터 내 stockCode 종류 수 (정상: 1)
- [ ] 평균 멤버 수 / 최대 멤버 수 (최대가 30 넘으면 centroid drift 의심)

### 발행 단계
- [ ] 자동 발행률 (PENDING_REVIEW 중 몇 %가 AUTO_PUBLISHED 되는가)
- [ ] `diagnoseSkipReason` 분포 (어디서 막히는지)

### 노출 단계
- [ ] 트렌딩 상위 10개 중 같은 종목 중복 비율
- [ ] 트렌딩 상위 10개의 평균 생성 시간 (얼마나 신선한가)
- [ ] 단독 멤버 클러스터의 노출 비율 (속보가 잘 뜨는지)

---

## 6. 우선순위별 액션 아이템

### P0 (즉시 — 1~3일)
1. **공시 클러스터링 다른-종목 가드 추가** → 별도 문서
2. **카테고리 일치 가드 추가** (NEWS도 마찬가지)
   - `AssignArticleToClusterUseCase.findMostSimilarCluster`에서 `cluster.category != article.category` 후보 제외
3. **`diagnoseSkipReason` DB 영속화**
   - `article_clusters`에 `last_skip_reason VARCHAR(64)` 컬럼 추가

### P1 (1~2주)
4. **트렌딩 점수에 importance 가중 포함**
5. **테마별 상위노출 De-dup 후처리**
   - 같은 stockCode/topSource 카테고리당 최대 1개
6. **Breaking lane 1차 구현**
   - 키워드/importance 기반 분류
   - `/api/v1/clusters/breaking` 엔드포인트

### P2 (1개월+)
7. **신뢰 매체만 1분 스크래퍼 분리**
8. **임베딩 텍스트 구조화** (prefix tag)
9. **centroid drift 모니터링** (멤버 수 상한 + 경보)
10. **편집 품질 정성 평가 루틴** (주 1회 30분, 인간이 상위노출 샘플 채점)

---

## 7. 참고: 점검 시 본 핵심 코드 위치

| 단계 | 파일 | 핵심 라인 |
|---|---|---|
| 수집 스케줄러 | `infrastructure/scheduler/ScrapingScheduler.kt` | 33~436 |
| RSS 수집 | `application/scraper/usecase/CollectRssFeedsUseCase.kt` | 32~775 |
| DART 수집 | `application/disclosure/usecase/CollectDartDisclosuresUseCase.kt` | 25~416 |
| 임베딩 텍스트 | `application/embedding/usecase/GenerateEmbeddingUseCase.kt` | 122~126 |
| 클러스터링 디스패치 | `application/cluster/usecase/AssignArticleToClusterUseCase.kt` | 93~110 |
| NEWS 클러스터링 | 동 파일 | 165~183 |
| DISCLOSURE 클러스터링 | 동 파일 | 120~160 |
| centroid 갱신 | `domain/cluster/ArticleCluster.kt` | 100~128 |
| 트렌딩 점수 (기본) | `domain/cluster/ArticleCluster.kt` | 85~95 |
| 트렌딩 점수 (고급) | `domain/cluster/ClusterRankingService.kt` | 21~53 |
| 자동 발행 | `application/cluster/usecase/ApplyClusterPublishRulesUseCase.kt` | 16~128 |
| 트렌딩 조회 | `application/cluster/usecase/GetTrendingClustersUseCase.kt` | 16~109 |
| 설정값 | `resources/application.yml` | 110~221 |
