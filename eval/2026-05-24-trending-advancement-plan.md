# 트렌딩 고도화 계획 — Daum 실검 / Twitter Trending 벤치마크

- **작성일**: 2026-05-24
- **연관 문서**: `2026-05-24-pipeline-audit.md` §2.6, §2.7 (현재 트렌딩 점수 진단)
- **출발점**: 현재 트렌딩 점수
  ```
  score = ln(memberCount + 1) × exp(-0.087·hours) × source_bonus × trust_bonus
  ```
  → 단순 누적량 + 시간 감쇠. 1세대 알고리즘. Daum/Twitter는 다년간 축적된 트렌딩 노하우가 더 많음.

---

## 0. TL;DR

| Layer | 현재 | 고도화 후 |
|---|---|---|
| **점수 모델** | 누적량 기반 | **속도(velocity) 기반** + 누적량 + 사용자 신호 다중 인자 |
| **시간 윈도우** | 12시간 단일 | **이중 윈도우** (5분·1시간 burst + 12시간 sustained) 분리 |
| **다양성 보증** | 없음 | 출처 분산 강제 + 같은 종목/주제 도배 방지 |
| **편집 슬롯** | "트렌딩" 단일 피드 | **속보 / 급상승 / 지속 이슈 / 카테고리 1면** 4개 슬롯 |
| **이상치 방어** | 없음 | 봇/도배 매체/제목 표절 자동 디스카운트 |
| **노출 단위** | 클러스터 (사건) | 클러스터 + **키워드/엔티티** (Twitter "Topic" + "Hashtag" 양분) |
| **개인화** | 없음 | (장기) 카테고리 가중 / 지역 가중 |

---

## 1. 벤치마크 분해 — Daum 실검과 Twitter Trending이 *왜* 잘 됐나

### 1.1 Daum 실시간 검색 (2020 종료, 그러나 알고리즘은 잘 알려져 있음)

| 특성 | 설명 | 시스템 함의 |
|---|---|---|
| **검색량 기반 (volume)** | 1분 단위 검색 카운트 | 우리 시스템엔 검색 대신 *기사 유입* 카운트가 해당 |
| **순위 변동률 표시** | "↑3" "NEW" "↓5" 같은 메타 | 사용자 *호기심*을 끌어내는 강력한 UX 신호 |
| **이상 급등 검출** | 시간대 baseline 대비 σ-편차 | 새벽 3시 100건 ≠ 오후 3시 100건 |
| **검색어 군집화** | "삼성전자 실적" + "삼성전자 주가" → 하나의 묶음 | 우리 클러스터링과 같은 사상 |
| **연관어 추천** | "삼성전자" 클릭 시 "갤럭시 S25" 같이 표시 | 이슈의 *맥락 확장* |
| **시간대별 baseline** | 시간대·요일별 평균 검색량과 비교 | 야간에 뜨는 작은 신호도 포착 |
| **스팸/조작 방지** | 같은 IP 반복, 자동 봇 패턴 디스카운트 | 우리는 매체 한쪽 편향 디스카운트 필요 |
| **유지시간 (TTL)** | 너무 오래 1위면 강제 강등 | 도배 방지 |

### 1.2 Twitter Trending

| 특성 | 설명 | 시스템 함의 |
|---|---|---|
| **"Trending now" — velocity 1순위** | 절대량보다 *증가율*. 1만 트윗 정체 vs 1천 트윗 급증 → 후자 우선 | 우리도 velocity를 *기본* 점수에 넣어야 |
| **Topic vs Hashtag 양분** | 자동 추출된 토픽 + 사용자 입력 해시태그 둘 다 노출 | 우리도 *클러스터(사건)* + *엔티티(종목/인물/키워드)* 양분 가능 |
| **시간 + 지역 + 관심사 컨텍스트** | "For You", "Trending in Korea", "Sports" 등 슬롯 다중화 | 단일 피드를 다중 슬롯으로 분해 |
| **반복 노출 제한** | 같은 트렌드가 며칠 1위 유지 시 강등 | 우리도 saturation dampening 필요 |
| **봇 트래픽 필터링** | 신규 계정·botnet 가중 페널티 | 우리는 *덤프 보도자료* / *RSS 어그리게이터* 디스카운트 |
| **에디토리얼 큐레이션 슬롯** | "What's happening" — 알고리즘 + 인간 편집자 | 우리 도메인에선 자동 발행 정책에 가까움 |
| **시리즈 토픽** | 관련 트렌드 묶기 ("Trump-Putin Summit" 안에 여러 세부 토픽) | *이슈 내러티브 체인* — 우리에겐 미구현 |

### 1.3 두 서비스의 공통 핵심 5가지

1. **Velocity가 Volume보다 우선**
2. **시간대·요일 baseline 정규화**
3. **다양성/도배 방지 강제**
4. **순위 변동을 사용자에게 보여줌** ("↑" "NEW" "+450%")
5. **단일 피드가 아니라 다중 슬롯**

지금 시스템은 이 5가지 중 **1가지도** 제대로 구현돼 있지 않음. 그래서 트렌딩이 "어제 가장 많이 묶인 클러스터" 수준에 그침.

---

## 2. 현재 시스템과의 갭 매트릭스

| # | 핵심 개념 | 현재 상태 | Daum/Twitter | 갭 크기 |
|---|---|---|---|---|
| G1 | Velocity 1급 인자 | advanced에만 있음 (기본 점수에는 없음) | 1순위 | 🔴 큼 |
| G2 | 시간대 baseline | 없음 | 있음 | 🔴 큼 |
| G3 | 출처 다양성 강제 | source_bonus만 (≥3건이면 1.2x) | 1매체 비중 상한 + 페널티 | 🟡 중간 |
| G4 | 도배 방지 (saturation) | 없음 | TTL + 강등 | 🔴 큼 |
| G5 | 순위 변동 표시 | 없음 | 핵심 UX | 🔴 큼 |
| G6 | 카테고리별 반감기 | 단일 12h | 카테고리별 다름 (스포츠 짧음, 정치 김) | 🟡 중간 |
| G7 | Burst detection | 없음 | Kleinberg 류 | 🔴 큼 |
| G8 | 엔티티/키워드 트렌딩 | 없음 (클러스터만) | hashtag/topic 양분 | 🟡 중간 |
| G9 | 다중 슬롯 (속보/급상승/지속) | "트렌딩" 단일 | 4~5개 슬롯 | 🔴 큼 |
| G10 | 사용자 신호 (CTR, dwell) | `avgMemberView24h`만 advanced에 | 강력 활용 | 🟡 중간 |
| G11 | 이슈 내러티브 체인 | 없음 | 시리즈 토픽 | 🟢 장기 |
| G12 | 개인화 (지역/관심사) | 없음 | 있음 | 🟢 장기 |

---

## 3. 고도화 로드맵 — 단계별 구체안

### Phase A — Velocity 1급화 + Baseline 정규화 (1~2주, P0)

#### A1. 이중 윈도우 velocity 측정 (G1)

**개념**: "지금 폭증 중인가" vs "오래 지속되고 있는가"를 분리 측정.

```kotlin
data class ClusterVelocitySignals(
    val members5m: Int,      // 최근 5분 유입 멤버
    val members1h: Int,      // 최근 1시간 유입 멤버
    val members12h: Int,     // 최근 12시간 누적
    val velocityShort: Double,  // members5m / 5min  (분당 유입)
    val velocityMid: Double,    // members1h / 60min
)
```

**데이터 요건**: `cluster_members.created_at` 인덱스 (이미 있을 것). 1분 주기 배치로 windowing → `cluster_velocity_snapshots` 테이블에 적재.

**점수 반영**:
```
breakout_score = velocityShort × (velocityShort / velocityMid + 1)
                 ↑ 직전 5분이 직전 1시간 평균 대비 얼마나 가파른가
```

#### A2. 시간대 baseline 정규화 (G2)

**개념**: 새벽 3시 5건 유입은 점심 12시 5건보다 *훨씬* 이례적.

```kotlin
// hourly_category_baseline 테이블
// (hour_of_day_kst, category, avg_members_per_hour, stddev)
// 일간 배치로 직전 30일 학습

fun normalizedVelocity(velocity: Double, baseline: Double, stddev: Double): Double {
    if (stddev < 0.5) return velocity / (baseline + 1)  // 분산 작으면 단순 비율
    return ((velocity - baseline) / stddev).coerceAtLeast(0.0)  // z-score
}
```

**효과**: 야간에 뜬 작은 단독 속보가 묻히지 않음. 정치/속보 카테고리는 새벽에 baseline이 매우 낮아 작은 신호도 잡힘.

#### A3. 새 기본 점수 식

```
trendingScore =
    w_breakout    × breakout_score_normalized
  + w_sustained   × ln(members12h + 1)
  + w_importance  × avgImportance
  + w_diversity   × source_diversity_score    (A4 참조)
  + w_quality     × trust_bonus
  - p_saturation  × saturation_penalty        (B 단계)
)
× categoryDecay(hours, category)              (B 단계, G6)
```

권장 초기 가중치 (운영하며 grid search):
- w_breakout = 0.40  (Twitter처럼 속도 1순위)
- w_sustained = 0.15
- w_importance = 0.20
- w_diversity = 0.15
- w_quality = 0.10

#### A4. 출처 다양성 정량화 (G3)

**개념**: 한 매체가 클러스터 멤버의 60% 이상이면 *어그리게이터* 또는 *도배* 가능성.

```kotlin
fun sourceDiversityScore(members: List<ClusterMember>): Double {
    val sourceCounts = members.groupingBy { it.sourceId }.eachCount()
    val total = members.size.toDouble()
    val shares = sourceCounts.values.map { it / total }
    // Herfindahl-Hirschman Index 역수: 분산되면 1.0에 가깝게, 집중되면 0에 가깝게
    val hhi = shares.sumOf { it * it }
    return (1.0 - hhi).coerceIn(0.0, 1.0)  // 1.0 = 완전 분산, 0.0 = 1사 독점
}
```

**기존 `sourceBonus` (≥3건이면 1.2x)는 제거**하고 이걸로 대체. 더 연속적이고 의미 있는 신호.

**예상 작업**: Phase A 통째로 1~2주. 데이터 적재 1주 + 점수식 교체 + AB 비교 1주.

---

### Phase B — Saturation / 카테고리 반감기 / 도배 방지 (2~3주, P1)

#### B1. Saturation dampening (G4)

**개념**: 같은 클러스터가 N시간 이상 상위 K위 안에 머무르면 점수 페널티.

```kotlin
// cluster_exposure_log 테이블: (cluster_id, rank, snapshot_at)
fun saturationPenalty(cluster: ArticleCluster, exposureHistory: List<ExposureLog>): Double {
    val topRankHours = exposureHistory.count { it.rank <= 5 } / 60.0  // 분 단위 스냅샷 → 시간
    return when {
        topRankHours < 3 -> 0.0
        topRankHours < 6 -> 0.15
        topRankHours < 12 -> 0.40
        else -> 0.70
    }
}
```

**효과**: "어제 뜬 클러스터가 오늘도 1위" 도배 방지. 새 사건에 자리를 양보.

#### B2. 카테고리별 반감기 (G6)

```kotlin
val categoryHalfLifeHours: Map<ArticleCategory, Double> = mapOf(
    ArticleCategory.MARKET       to 2.0,   // 시황: 2시간 후 절반
    ArticleCategory.DISCLOSURE   to 6.0,   // 공시: 6시간
    ArticleCategory.POLITICS     to 12.0,  // 정치: 12시간
    ArticleCategory.INDUSTRY     to 8.0,
    ArticleCategory.ENTERTAINMENT to 4.0,
    ArticleCategory.SPORTS       to 1.5,   // 스포츠: 매우 짧음
    // ...
)

fun categoryDecay(hours: Double, category: ArticleCategory): Double {
    val halfLife = categoryHalfLifeHours[category] ?: 6.0
    val lambda = ln(2.0) / halfLife
    return exp(-lambda * hours)
}
```

**근거**: 시장 시황은 분 단위로 변동 → 단명. 정치 이슈는 며칠 갈 수 있음. 단일 0.087/시간(=8시간 반감기)은 모든 카테고리에 부적합.

#### B3. 도배 매체 디스카운트 (G3 강화)

**개념**: "1시간에 같은 매체에서 같은 사건 보도 3건 이상" → 어그리게이터/봇 의심 → 가중치 ↓.

```kotlin
// cluster_members에서 (source_id, cluster_id, hour_bucket) 단위 카운트
// 3건 이상이면 그 매체의 source_count 기여를 1로 capping
```

#### B4. 제목 표절 검출 (G3 강화)

같은 사건이라도 매체들이 보도자료 *복붙* 하는 경우와 진짜 *취재* 하는 경우는 다름.

```kotlin
fun titleOriginality(members: List<Article>): Double {
    val titles = members.map { it.title }
    // 각 제목 쌍의 Jaccard 유사도 평균
    // 1.0 = 모두 복붙, 0.0 = 모두 독자적
    val pairs = titles.indices.flatMap { i -> ((i+1) until titles.size).map { j -> i to j } }
    val avgJaccard = pairs.map { (i, j) -> jaccard(tokens(titles[i]), tokens(titles[j])) }.average()
    return 1.0 - avgJaccard  // 독창성 점수
}
```

`trendingScore`에 곱연산으로 적용 (0.5~1.0 범위 clamp). 효과: 동일 보도자료 5개 묶인 클러스터는 진짜 5사 취재 클러스터의 50% 점수.

---

### Phase C — 다중 슬롯 + 순위 변동 UX (1~2주, P1)

#### C1. 4개 슬롯 분리 (G9)

기존 단일 `/api/v1/clusters/trending` 을 다음으로 분기:

| 슬롯 | 엔드포인트 | 정렬 키 | 표시 의도 |
|---|---|---|---|
| **속보** (Breaking) | `/api/v1/clusters/breaking` | importance × trust × recency (5분 내) | "지금 막 일어난" |
| **급상승** (Rising) | `/api/v1/clusters/rising` | breakout_score | "갑자기 폭증한" |
| **지속 이슈** (Top) | `/api/v1/clusters/top` | 기존 trendingScore | "오늘 가장 중요한" |
| **카테고리 1면** | `/api/v1/clusters/by-category` (기존, De-dup 강화) | 카테고리별 trendingScore | "각 분야 헤드라인" |

**효과**: 사용자가 *지금 뜬* / *오래 갈* / *분야별*을 골라 볼 수 있음. UX 다양성 → engagement ↑.

#### C2. 순위 변동 메타 (G5)

응답에 다음 필드 추가:
```kotlin
data class TrendingClusterResponse(
    // 기존 필드들...
    val rankChange: Int?,        // -3, 0, +5 (이전 스냅샷 대비)
    val rankStatus: RankStatus,  // NEW, RISING, FALLING, STABLE, RETURNING
    val velocityChange: Double?, // "+250%" 같은 표시용
    val firstSeenAt: Instant,    // "30분 전 시작"
)

enum class RankStatus { NEW, RISING, STABLE, FALLING, RETURNING }
```

**데이터 요건**: `cluster_ranking_snapshots` 테이블에 5분 단위로 상위 50개 적재.

**프론트 UX 예시**:
```
🔥 [NEW]      삼성전자 — 미국 반도체 보조금 확정      [방금 시작]
↑ [+12]       SK하이닉스 — HBM 신규 수주             [+340% 5분]
↑ [+3]        현대차 — 인도 공장 증설 발표           [↑1시간]
─ [0]         코스피 1.8% 하락 마감                  [4시간 지속]
↓ [−5]        환율 안정세                            [12시간 지속]
```

**Daum/Twitter의 핵심 호기심 트리거.** 사용자가 "오? 새로 뭐 떴지" 클릭하게 만드는 강력한 UX 신호. 알고리즘은 그대로여도 UX 효과는 큼.

#### C3. 강등 룰 (TTL)

```kotlin
// 같은 클러스터가 24시간 이상 상위 10위 내면 강제 강등
// 단, importance ≥ 0.9 (중대 사건)이면 예외
```

---

### Phase D — 엔티티/키워드 트렌딩 (3~4주, P1)

#### D1. 엔티티 추출 (G8)

각 기사에서 엔티티 추출:
- **종목** (이미 `tagStock` 있음 — 활용)
- **인물** (Ollama NER 또는 사전 매칭)
- **기관/조직**
- **이슈 키워드** (기존 `keywords` 필드 활용)

#### D2. 엔티티 트렌딩 점수

```kotlin
data class EntityTrendingScore(
    val entityId: String,
    val entityType: EntityType,  // STOCK, PERSON, ORG, KEYWORD
    val displayName: String,
    val mention1h: Int,
    val mention12h: Int,
    val velocityScore: Double,
    val relatedClusters: List<Long>,  // 이 엔티티가 등장한 클러스터들
)
```

각 엔티티의 멘션 카운트 windowing → velocity 동일하게 계산.

**노출**:
```
🔥 인물 트렌딩: 윤석열 · 이재명 · 일론머스크 · ...
📈 종목 트렌딩: 삼성전자 · SK하이닉스 · 테슬라 · ...
🏷️ 키워드 트렌딩: #반도체 #HBM #금리인하 #방위산업 · ...
```

**효과**: Twitter의 "Trending hashtags" 같은 *제2의 발견 경로*. 클러스터(사건) 진입이 어려운 신규 이슈를 키워드 단위로 미리 노출.

#### D3. 엔티티 ↔ 클러스터 양방향 네비

엔티티 클릭 → 그 엔티티가 등장한 모든 클러스터 (시간순). 클러스터 진입 → 등장 엔티티 칩으로 표시 → 클릭으로 엔티티 페이지로.

---

### Phase E — Burst Detection 도입 (1~2주, P2)

#### E1. Kleinberg burst detection

**개념**: 학술적으로 검증된 burst detection. "정상 상태"와 "burst 상태" 두 모드 HMM으로 시계열에 적용.

```
입력: 시간 시퀀스의 멘션 카운트 [t1, t2, ..., tn]
출력: 각 시점의 burst level (0=정상, 1=약함, 2=강함, 3=폭발)
```

라이브러리: Kotlin port은 없을 수 있으니, Java의 `bursty-events` 류 또는 자체 구현 (알고리즘 자체는 ~100줄).

**활용**: burst level ≥ 2가 검출된 클러스터는 *급상승* 슬롯에 강제 진입 + 별도 알림.

#### E2. Spike vs Sustained 분류

```kotlin
enum class ClusterPattern {
    SPIKE,      // 1~2시간 폭증 후 빠른 감쇠
    SUSTAINED,  // 12시간+ 꾸준
    OSCILLATING,// 등락 반복 (논란 이슈)
    EMERGING,   // 점진적 상승 (미래 큰 이슈 가능)
}
```

패턴별로 다른 UX 슬롯 + 다른 유지 시간 적용.

---

### Phase F — 사용자 신호 통합 (3~4주, P2)

#### F1. CTR + Dwell 적재

프론트에서 다음 이벤트 백엔드 전송:
- `cluster_impressed` (노출됨)
- `cluster_clicked` (클릭)
- `cluster_dwelled` (30초 이상 머무름)
- `article_clicked` (멤버 기사 클릭)
- `shared` (공유)

테이블 `cluster_engagement_events`.

#### F2. 점수 반영

```kotlin
val engagementScore = (
    0.5 * normalize(ctr1h) +
    0.3 * normalize(dwellRate1h) +
    0.2 * normalize(shareRate1h)
)
```

**중요**: engagement는 *후행 신호* — 노출되어야 측정됨. **신규 클러스터에는 적용하지 않고** 1시간 이상 노출된 클러스터에만 보정.

#### F3. 봇/도배 클릭 필터

같은 IP 5초 내 50건 클릭 → 가중치 0. 신뢰도 낮은 user agent → 가중치 ↓.

---

### Phase G — 내러티브 체인 + 개인화 (2~3개월, P3)

#### G1. 이슈 내러티브 체인 (G11)

같은 사건의 시간 흐름을 묶음. 예:
- 1일차: "현대차 인도 공장 진출 검토"
- 3일차: "현대차 인도 공장 부지 선정"
- 7일차: "현대차 인도 공장 착공"

서로 다른 클러스터지만 *같은 내러티브*. `narrative_chains` 테이블 + LLM 기반 자동 연결.

**노출**: 클러스터 우측에 "📖 이슈 흐름 (3건)" 칩 → 클릭 시 시간순 뷰.

#### G2. 개인화 가중 (G12)

장기 — 사용자 카테고리 클릭 분포 학습 → 그 카테고리 trendingScore에 1.1~1.5x 가중. 다만 *필터링은 안 함* (Daum 실검은 비개인화가 핵심 가치). "For You" 별도 탭으로.

---

## 4. 우선순위 및 타임라인

| 우선순위 | Phase | 항목 | 작업 기간 | 의존성 | 기대 효과 |
|---|---|---|---|---|---|
| **P0** | A | Velocity + Baseline 정규화 | 1~2주 | 없음 | 트렌딩 본질 개선 |
| **P0** | C2 | 순위 변동 메타 | 3일 | A 완료 | UX 즉시 효과 |
| **P1** | C1 | 4개 슬롯 분리 | 1주 | A 완료 | 다중 발견 경로 |
| **P1** | B1, B2 | Saturation + 카테고리 반감기 | 1주 | A 완료 | 도배 방지 |
| **P1** | B3, B4 | 도배 매체 + 표절 검출 | 1주 | 없음 | 품질 ↑ |
| **P1** | D | 엔티티/키워드 트렌딩 | 3~4주 | 없음 | 제2 발견 경로 |
| **P2** | E | Burst detection | 1~2주 | A 완료 | 폭증 정밀 검출 |
| **P2** | F | 사용자 신호 통합 | 3~4주 | 프론트 이벤트 구축 | 장기 품질 |
| **P3** | G | 내러티브 + 개인화 | 2~3개월 | 데이터 축적 | 차별화 |

---

## 5. 데이터/코드 변경 요약

### 새 테이블 (Phase A)
```sql
CREATE TABLE cluster_velocity_snapshots (
    cluster_id BIGINT NOT NULL,
    snapshot_at TIMESTAMP NOT NULL,
    members_5m INT NOT NULL,
    members_1h INT NOT NULL,
    members_12h INT NOT NULL,
    velocity_short DOUBLE NOT NULL,
    velocity_mid DOUBLE NOT NULL,
    PRIMARY KEY (cluster_id, snapshot_at),
    INDEX idx_snapshot_at (snapshot_at)
);

CREATE TABLE hourly_category_baseline (
    hour_of_day_kst TINYINT NOT NULL,    -- 0~23
    day_of_week TINYINT NOT NULL,        -- 1~7
    category VARCHAR(32) NOT NULL,
    avg_members_per_hour DOUBLE NOT NULL,
    stddev DOUBLE NOT NULL,
    sample_count INT NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    PRIMARY KEY (hour_of_day_kst, day_of_week, category)
);
```

### 새 테이블 (Phase C)
```sql
CREATE TABLE cluster_ranking_snapshots (
    snapshot_at TIMESTAMP NOT NULL,
    slot VARCHAR(32) NOT NULL,      -- BREAKING / RISING / TOP / CATEGORY_xxx
    cluster_id BIGINT NOT NULL,
    rank INT NOT NULL,
    score DOUBLE NOT NULL,
    PRIMARY KEY (snapshot_at, slot, cluster_id),
    INDEX idx_cluster_recent (cluster_id, snapshot_at)
);

CREATE TABLE cluster_exposure_log (
    cluster_id BIGINT NOT NULL,
    snapshot_at TIMESTAMP NOT NULL,
    rank INT NOT NULL,
    slot VARCHAR(32) NOT NULL,
    PRIMARY KEY (cluster_id, snapshot_at, slot)
);
```

### 새 테이블 (Phase D)
```sql
CREATE TABLE entities (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_type ENUM('STOCK','PERSON','ORG','KEYWORD'),
    canonical_name VARCHAR(255),
    aliases JSON,
    UNIQUE INDEX idx_type_name (entity_type, canonical_name)
);

CREATE TABLE article_entities (
    article_id BIGINT NOT NULL,
    entity_id BIGINT NOT NULL,
    relevance_score DOUBLE,
    PRIMARY KEY (article_id, entity_id),
    INDEX idx_entity (entity_id, article_id)
);
```

### 새/변경 클래스

| 파일 | 변경 |
|---|---|
| `domain/cluster/ClusterRankingService.kt` | `computeAdvancedScore` 전면 재작성 (Phase A 식) |
| `domain/cluster/ArticleCluster.kt:85-95` | 기본 `computeTrendingScore`는 deprecate, advanced로 통일 |
| `application/cluster/usecase/SnapshotClusterVelocityUseCase.kt` (신규) | 1분 주기로 velocity 스냅샷 적재 |
| `application/cluster/usecase/UpdateCategoryBaselineUseCase.kt` (신규) | 일간 배치로 baseline 학습 |
| `application/cluster/usecase/SnapshotClusterRankingUseCase.kt` (신규) | 5분 주기로 순위 스냅샷 |
| `application/cluster/usecase/GetBreakingClustersUseCase.kt` (신규) | Phase C1 |
| `application/cluster/usecase/GetRisingClustersUseCase.kt` (신규) | Phase C1 |
| `infrastructure/scheduler/ScrapingScheduler.kt` | 신규 스케줄 등록 (velocity 1분, baseline 일간, ranking 5분) |
| `application/cluster/dto/TrendingClusterResponse.kt` | rankChange, rankStatus 필드 추가 (C2) |
| 신규 도메인: `domain/entity/Entity.kt`, `EntityRepository.kt` (Phase D) |  |

---

## 6. 주의사항 / 함정

1. **데이터 축적 기간 필요**: Baseline (A2)는 최소 30일 데이터 필요. 초반엔 fallback으로 단순 비율 사용.
2. **점수식 변경은 항상 A/B**: 사용자 engagement가 떨어지지 않는지 검증. 1주씩 A/B 돌리기.
3. **slot 추가는 운영 복잡도 증가**: 4개 슬롯 = 4배 모니터링 + 4배 디버깅. Phase C는 천천히.
4. **엔티티 추출의 노이즈**: Ollama NER이 한국어 인명·기관명 정확도가 낮을 수 있음. 사전 매칭(KOSPI 종목, 주요 인물 사전) 우선, NER 보조.
5. **봇/조작 방어는 항상 후행**: 처음엔 정상 트래픽 가정. 운영 6개월 후 패턴 보이면 F3 강화.
6. **개인화는 마지막**: 트렌딩 본질은 *비개인화 객관성*. 개인화는 별도 탭으로만, 메인 슬롯은 손대지 말 것.

---

## 7. 시범 운영 KPI

각 Phase 종료 시 다음 지표로 효과 검증:

| 지표 | Baseline (Phase 0) | 목표 (Phase A 후) | 목표 (Phase C 후) |
|---|---|---|---|
| 트렌딩 상위 10개 평균 신선도 (시간) | ? | < 6h | < 3h |
| 단독 멤버 노출 비율 (속보 슬롯) | 0% | — | > 20% |
| 같은 종목 상위 10 내 중복 | ? | — | ≤ 1건/종목 |
| CTR (Click-through Rate) | 측정 시작 | +20% | +50% |
| 평균 세션 클러스터 조회 수 | ? | +30% | +80% |
| 운영자 수동 강등 빈도 (필요 시) | — | 주 0건 | 주 0건 |

---

## 8. 한 줄 요약 (편집장에게)

> "현재 시스템은 *어제 가장 많이 묶인 클러스터*를 보여주고 있다. Daum 실검과 Twitter Trending이 사람들을 끌었던 본질은 *지금 갑자기 뜨는 것* + *어제까진 없던 것* + *순위 변화 그 자체*였다. 알고리즘을 *누적량 모델*에서 *변화율 모델*로 바꾸고, 단일 피드를 *속보/급상승/지속*의 3슬롯으로 쪼개는 것이 가장 큰 도약."
