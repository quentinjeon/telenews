# 공시 클러스터링 결함 진단 및 개선 계획

- **작성일**: 2026-05-24
- **대상**: `openclaw-news/backend`의 DART 공시 클러스터링 로직
- **사용자 보고**: *"공시가 회사별로 클러스터링되어야 하는데 발행주체별로 클러스터링된 것 같다."*

---

## 0. TL;DR

| 항목 | 결론 |
|---|---|
| 사용자 가설 정확한가? | **부분적으로 맞음, 원인은 다름.** 코드는 발행주체(`reporterName`)를 클러스터 키로 쓰지 않음. 그러나 결과적으로 "다른 회사의 같은 유형 공시"가 한 클러스터에 묶이는 현상은 **발생 가능함**. |
| 진짜 원인 | `AssignArticleToClusterUseCase.assignDisclosure()`의 3단계 폴백(임베딩 ≥ 0.65)에 **"종목코드가 다르면 묶지 마라"는 가드가 없음**. 그래서 다른 회사의 같은 형식 공시가 임베딩 유사도만으로 흡수될 수 있음. |
| 영향 범위 | 특히 **5% 지분 대량보유 공시, 자기주식 매매, 정기보고서, 자산운용사가 여러 회사에 동시 제출하는 공시** 등에서 다른 회사가 한 클러스터로 묶이는 오염 가능성. |
| 수정 난이도 | **낮음**. 한 메서드에 가드 1줄 추가 + 동일 종목 후보만 임베딩 비교 대상으로 좁히기. |

---

## 1. 사용자 가설 검증 — 코드를 직접 읽었다

### 1.1 클러스터 키로 무엇이 쓰이는가?

`AssignArticleToClusterUseCase.kt:120-160` (assignDisclosure):

```kotlin
private fun assignDisclosure(...) {
    // 1) 정정공시 강제 흡수
    if (detail != null && isCorrection(detail.disclosureType)) {
        val target = findCorrectionTargetCluster(detail, articleId)
        //   ↑ stockCode 기준으로 원본 탐색
    }

    val activeClusters = clusterRepository.findActiveClusters(ContentType.DISCLOSURE, since)

    // 2) 동일 종목 + 동일 유형 룰 기반 흡수
    if (detail?.stockCode != null && detail.disclosureType != null) {
        val ruleMatch = findSameStockAndTypeCluster(detail, activeClusters)
        //   ↑ stockCode + disclosureType 기준
    }

    // 3) 임베딩 폴백 (낮춘 임계값 0.65)
    val best = findMostSimilarCluster(embedding, activeClusters)
    //   ↑ ⚠️ 종목코드 무관! 12시간 윈도우 전체 DISCLOSURE 후보 중 가장 유사한 것
    return if (best != null && best.second >= disclosureSimilarityThreshold) {
        absorbIntoCluster(best.first, article, embedding, best.second, ...)
    } else {
        createNewCluster(...)
    }
}
```

**키 사용 매트릭스:**

| 필드 | 1단계 | 2단계 | 3단계 |
|---|---|---|---|
| `stockCode` (종목코드) | ✅ | ✅ | ❌ |
| `disclosureType` (공시유형) | (정정 여부) | ✅ | ❌ |
| `reporterName` (발행주체/제출인) | ❌ | ❌ | ❌ |
| 임베딩 코사인 유사도 | — | — | ✅ |

**결론**: 코드 어디에도 `reporterName`을 클러스터 키로 쓰는 곳은 없다. 사용자의 "발행주체별 묶임" 가설은 **코드 의도상으로는** 틀리다.

### 1.2 그런데 왜 사용자는 그렇게 느꼈을까?

3단계 폴백 때문이다. 다음 시나리오를 보자.

---

## 2. 결함 시나리오 — 왜 다른 회사가 한 클러스터에 묶일 수 있나

### 시나리오 A — 5%+ 대량보유 공시 (가장 흔한 케이스)

**상황**: 국민연금공단이 오전 9시에 5개 회사에 대해 동시에 대량보유 공시를 제출.

| 회사 | corp_name | stock_code | reporterName | title (Article) |
|---|---|---|---|---|
| 삼성전자 | 삼성전자 | 005930 | 국민연금공단 | `[삼성전자] 주식등의대량보유상황보고서` |
| SK하이닉스 | SK하이닉스 | 000660 | 국민연금공단 | `[SK하이닉스] 주식등의대량보유상황보고서` |
| 현대차 | 현대차 | 005380 | 국민연금공단 | `[현대차] 주식등의대량보유상황보고서` |

**임베딩 입력 텍스트** (`GenerateEmbeddingUseCase.buildEmbeddingText`):
```
[삼성전자] 주식등의대량보유상황보고서
보유자: 국민연금공단. 보고구분: 신규보고. 보유주식수: ...
```
세 회사 텍스트가 거의 동일 구조. 회사명(2~5글자)만 다름. **bge-m3 코사인 유사도는 0.85+ 나올 가능성 매우 높음.**

**현재 로직 흐름:**

1. 첫 공시(삼성전자) 클러스터링 → 신규 클러스터 생성
2. 두 번째 공시(SK하이닉스) 클러스터링:
   - 1단계: 정정 아님 → skip
   - 2단계: `findSameStockAndTypeCluster` → 종목코드 `000660`인 클러스터 없음 → skip
   - **3단계**: 활성 DISCLOSURE 클러스터 중 임베딩 유사도 가장 높은 것 → **삼성전자 클러스터 (sim ≈ 0.88)** → **흡수**
3. 세 번째 공시(현대차)도 같은 경로 → 삼성전자 클러스터에 흡수
4. 결과: "삼성전자 대량보유" 클러스터 안에 SK하이닉스/현대차 공시가 섞임
5. 사용자가 보면: "왜 삼성전자 공시에 다른 회사가 들어가지? 아 발행주체(국민연금)가 같으니 그걸로 묶었나보다" → 가설 발생

### 시나리오 B — 자산운용사 정기보고 묶음 (분기 말)

같은 자산운용사가 여러 보유 종목에 대해 같은 날 분기보고를 제출하면 위와 동일 패턴.

### 시나리오 C — 표준 양식 공시

`정기주주총회개최`, `현금배당결정` 같은 표준 양식은 회사 다른데도 본문이 거의 동일 → 시나리오 A 재현.

### 시나리오 D — 동일 회사 stockCode 누락 (드물지만 발생)

DART API의 `stock_code`가 빈 문자열인 케이스 (비상장사 자회사 → 모회사 보고서). 이 경우 `findSameStockAndTypeCluster`가 null 반환 → 3단계 폴백 → 임베딩 유사로 무관 클러스터에 흡수 가능.

---

## 3. 진짜 원인 정리

> **"같은 종목이면 묶어준다"는 화이트리스트 룰은 있지만, "다른 종목이면 묶지 마라"는 블랙리스트 가드가 없다.**

`findMostSimilarCluster`는 12시간 윈도우의 **모든 DISCLOSURE 클러스터**를 후보로 본다. 종목코드 필터가 없다. 임베딩이 충분히 비슷하기만 하면 (0.65 임계값은 같은 표준 양식 공시끼리는 너무 쉽게 넘김) 다른 회사 공시가 흡수된다.

추가 악화 요인:
- 0.65 임계값이 표준 양식 공시에는 너무 낮음 (체감상 0.80~0.85까지 올려야 안전)
- 임베딩 텍스트가 `[회사명] 보고서명` + summary 구조라, 회사명의 임베딩 기여도가 전체에서 차지하는 비중이 작음 (특히 summary가 길수록)
- centroid가 흡수될수록 평균화돼 점점 더 "표준 양식 공시 일반"의 벡터가 됨 → 추가 흡수가 더 쉬워지는 양성 피드백 루프

---

## 4. 사용자 가설("발행주체별 묶임")에 대한 정확한 답

| 사용자 표현 | 시스템 실상 | 일치? |
|---|---|---|
| "발행주체별로 묶인다" | 발행주체는 키로 안 씀. 단, **발행주체가 같으면 본문 구조도 비슷하므로 결과적으로 비슷한 사건처럼 보임** | △ |
| "회사별로 묶여야 한다" | 종목코드 기반 룰이 있지만 폴백이 이를 우회 | ◯ (의도는 맞으나 구현이 부족) |
| 사용자가 본 화면이 잘못 된 것 | 화면 표시 자체보다는 **클러스터 합쳐진 결과가 실제로 다른 회사 섞여 있을 가능성** | ◯ |

**검증 방법** (실제 운영 DB에서 1분 안에 확인 가능):
```sql
-- 한 클러스터에 종목코드가 여러 개 섞인 케이스 찾기
SELECT
    ac.id AS cluster_id,
    ac.label,
    COUNT(DISTINCT dd.stock_code) AS distinct_stocks,
    GROUP_CONCAT(DISTINCT dd.stock_code) AS stocks,
    GROUP_CONCAT(DISTINCT dd.stock_name) AS names,
    COUNT(*) AS member_count
FROM article_clusters ac
JOIN cluster_members cm ON cm.cluster_id = ac.id
JOIN disclosure_details dd ON dd.article_id = cm.article_id
WHERE ac.content_type = 'DISCLOSURE'
  AND ac.last_updated_at >= NOW() - INTERVAL 7 DAY
GROUP BY ac.id
HAVING distinct_stocks >= 2
ORDER BY distinct_stocks DESC, member_count DESC
LIMIT 50;
```
- **정상**: 결과 0건 (또는 매우 적음)
- **결함 존재**: 결과 다수, 같은 발행주체 패턴이 보일 것

---

## 5. 개선 계획

### 5.1 P0 — 즉시 가능 (수정 1~2시간)

#### 패치 1: 3단계 임베딩 폴백에 "같은 종목" 가드 추가

**파일**: `AssignArticleToClusterUseCase.kt:151-159`

```diff
- // 3) 임베딩 기반 후보 매칭 (낮춘 임계값)
- val best = findMostSimilarCluster(embedding, activeClusters)
- return if (best != null && best.second >= disclosureSimilarityThreshold) {
+ // 3) 임베딩 기반 후보 매칭 — 단, 같은 종목 클러스터로만 한정
+ val sameStockClusters = if (detail?.stockCode.isNullOrBlank()) {
+     emptyList()  // 종목코드 없으면 안전하게 신규 생성
+ } else {
+     filterClustersBySameStock(activeClusters, detail!!.stockCode!!)
+ }
+ val best = findMostSimilarCluster(embedding, sameStockClusters)
+ return if (best != null && best.second >= disclosureSimilarityThreshold) {
      absorbIntoCluster(best.first, article, embedding, best.second, isTrustedSource)
      AssignmentOutcome.Absorbed(best.first.id!!, best.second)
  } else {
      val newCluster = createNewCluster(article, embedding, isTrustedSource)
      AssignmentOutcome.CreatedNew(newCluster.id!!)
  }
```

새 메서드:
```kotlin
private fun filterClustersBySameStock(
    candidates: List<ArticleCluster>,
    stockCode: String,
): List<ArticleCluster> {
    if (candidates.isEmpty()) return emptyList()
    val repIds = candidates.map { it.representativeArticleId }
    val details = disclosureDetailRepository.findByArticleIds(repIds).associateBy { it.articleId }
    return candidates.filter { c ->
        details[c.representativeArticleId]?.stockCode == stockCode
    }
}
```

**효과**: 다른 종목 공시가 임베딩으로 흡수되는 경로 완전 차단. 시나리오 A~C 즉시 해소.

#### 패치 2: 임베딩 임계값 인상 (보조)

표준 양식 공시는 본질적으로 임베딩이 비슷하므로, **같은 종목 안에서도** 임계값을 조금 올려 "정말 같은 사건"만 묶이도록.

`application.yml:140` 근처:
```diff
- disclosure-similarity-threshold: 0.65
+ disclosure-similarity-threshold: 0.78
```

근거: 패치 1로 같은 종목만 비교하면, 같은 종목 안에서 정말 같은 사건은 0.78도 쉽게 넘김. 다른 사건은 0.65~0.75에 머무름. 운영하면서 false-merge가 보이면 0.80~0.82까지 단계적 인상.

#### 패치 3: 단위 테스트 추가

새 파일: `backend/src/test/kotlin/com/telenews/application/cluster/usecase/AssignArticleToClusterUseCaseDisclosureTest.kt`

테스트 케이스:
1. 다른 종목 같은 유형 공시 2개 → 별도 클러스터 2개 생성되어야 함
2. 같은 종목 같은 유형 공시 2개 → 1개 클러스터로 흡수
3. 같은 종목 다른 유형 공시 2개 → 임베딩 sim 충분히 높으면 1개, 아니면 2개
4. 정정공시 → 7일 내 원본 클러스터에 흡수
5. stockCode null인 공시 → 신규 클러스터 (다른 클러스터로 흡수되지 않음)

#### 패치 4: 운영 모니터링 SQL을 헬스체크에 추가

`HealthIndicator` 빈으로 등록해 위 4번의 SQL을 1분 주기로 실행, `distinct_stocks >= 2` 클러스터 수를 Prometheus 메트릭 `cluster_stock_contamination_total`로 노출.

**예상 작업 시간**: 패치 1~4 합쳐 4~6시간 (테스트 포함).

---

### 5.2 P1 — 중기 (1~2주)

#### 개선 1: 임베딩 텍스트 구조화

`GenerateEmbeddingUseCase.buildEmbeddingText`에 구조 라벨 prefix:

```kotlin
private fun buildEmbeddingText(article: Article): String {
    val title = article.title.trim()
    val summary = article.summary.trim().take(MAX_TEXT_LEN - title.length - 50)
    val prefix = buildStructuralPrefix(article)  // 새 메서드
    return "$prefix\n$title\n$summary"
}

private fun buildStructuralPrefix(article: Article): String {
    if (article.contentType != ContentType.DISCLOSURE) return ""
    val detail = disclosureDetailRepository.findByArticleId(article.id!!)
    val stock = detail?.stockCode ?: "UNKNOWN"
    val type = detail?.disclosureType ?: "OTHER"
    return "[DISCLOSURE|$stock|$type]"
}
```

**효과**: bge-m3가 prefix를 의미 벡터에 반영 → 다른 종목/다른 유형은 임베딩 공간에서 더 멀어짐. 임계값 0.78 운영 안정성 ↑.

#### 개선 2: DisclosureDetail에 영속 인덱스 추가

```sql
CREATE INDEX idx_disclosure_details_stock_filing
    ON disclosure_details (stock_code, filing_date);
CREATE INDEX idx_disclosure_details_stock_type
    ON disclosure_details (stock_code, disclosure_type);
```

`filterClustersBySameStock` / `findSameStockAndTypeCluster` 쿼리 성능 보장.

#### 개선 3: 클러스터 라벨 자동 정합성 검사

자동 발행 직전(`ApplyClusterPublishRulesUseCase`)에서, 클러스터 라벨에 들어 있는 회사명과 모든 멤버 공시의 `stockName`이 일치하는지 검사 → 불일치 시 발행 보류 + 알림.

---

### 5.3 P2 — 장기 (1개월+)

#### 장기개선 1: "공시 클러스터링" 전용 알고리즘 분리

뉴스와 달리 공시는 도메인 시그널(종목코드, 공시유형, 발행일, 정정관계)이 매우 강하다. 임베딩 폴백을 아예 빼고:

```
공시 클러스터 키 = (stock_code, disclosure_type, 사건 식별자)
사건 식별자 = 정정관계 그래프의 루트 노드의 rcept_no
```

이렇게 결정론적 키로 가면 임베딩이 필요 없다. 임베딩은 "관련 뉴스 추천"용으로만 쓰면 됨.

#### 장기개선 2: 그룹사·자회사 매핑 테이블

5%+ 보유 공시가 모회사 종목코드로 들어오는데 사용자는 그룹 전체로 보고 싶을 수 있음. `stock_groups` 테이블로 모회사-자회사 매핑을 두고, "삼성그룹 공시 모아보기" 같은 별도 *추천 뷰*를 제공 (클러스터링 자체는 종목 단위 유지).

#### 장기개선 3: 발행주체별 *별도 인덱스* (사용자가 원할 경우)

만약 사용자가 "국민연금이 이번 분기에 어디에 5% 신고했나" 같은 뷰를 원했던 것이라면, 이는 **클러스터링이 아니라 검색/필터링 기능**이다. `disclosure_details`에 `reporter_name` 인덱스를 추가하고, `/api/v1/disclosures?reporter=국민연금공단` 엔드포인트를 별도로 제공하면 됨. (클러스터링 의미론을 손대지 않고 사용자의 니즈를 충족)

> 사용자가 "발행주체별로 묶여야 한다"고 본 게 아니라 **"발행주체별로 보고 싶었다"**였다면 이 길이 정답일 수 있음. 작업 들어가기 전 한 번 사용자와 확인할 것.

---

## 6. 우선순위 요약

| 순서 | 항목 | 기대 효과 | 작업 시간 |
|---|---|---|---|
| **P0-1** | `filterClustersBySameStock` 가드 추가 | 다른 회사 섞임 즉시 차단 | 30분 |
| **P0-2** | 임계값 0.65 → 0.78 | false-merge 감소 | 5분 + 1주 모니터링 |
| **P0-3** | 단위 테스트 5건 | 회귀 방지 | 2시간 |
| **P0-4** | 종목 오염 모니터링 SQL/메트릭 | 운영 가시성 | 1시간 |
| **P1-1** | 임베딩 텍스트 구조화 prefix | 임베딩 분리도 향상 | 4시간 |
| **P1-2** | DB 인덱스 추가 | 쿼리 성능 | 30분 + migration |
| **P1-3** | 자동 발행 직전 라벨 정합성 검사 | 사고 직전 차단 | 3시간 |
| **P2-1** | 결정론적 공시 클러스터링 재설계 | 임베딩 의존 제거 | 1~2주 |
| **P2-2** | 그룹사 매핑 테이블 | 그룹 뷰 제공 | 1주 |
| **P2-3** | 발행주체별 검색 엔드포인트 | 사용자 니즈가 *검색*이었다면 직격 | 2일 |

---

## 7. 사용자에게 확인이 필요한 한 가지

> "공시가 발행주체별로 묶인 것 같다"고 하셨는데, 이게:
>
> - (A) **클러스터가 다른 회사 공시 섞여 있는 걸 보고** → "발행주체가 같아서 그런가보다"고 해석하신 거라면 → **P0 패치가 해결**
> - (B) **발행주체별로 모아보고 싶었던** 거라면 → **P2-3 (별도 검색 엔드포인트)**가 정답
>
> 어느 쪽인지 알려주시면 작업 순서가 더 명확해집니다.

---

## 8. 참고 코드 위치

| 항목 | 파일 | 라인 |
|---|---|---|
| 공시 클러스터링 본체 | `application/cluster/usecase/AssignArticleToClusterUseCase.kt` | 120~160 |
| 정정공시 원본 탐지 | 동 파일 | 193~208 |
| 동일 종목+유형 룰 | 동 파일 | 214~231 |
| 임베딩 폴백 | 동 파일 | 273~289 (findMostSimilarCluster) |
| 임베딩 텍스트 구성 | `application/embedding/usecase/GenerateEmbeddingUseCase.kt` | 122~126 |
| DART 수집 / Article 생성 | `application/disclosure/usecase/CollectDartDisclosuresUseCase.kt` | 280~310 |
| DisclosureDetail 엔티티 | `domain/article/DisclosureDetail.kt` | 12~51 |
| 설정값 | `resources/application.yml` | 134~150 |
