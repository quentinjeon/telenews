# 🚦 Phase 4 운영 진입 전 안정화 (Audit 후속) — PRD

**작성일**: 2026-05-17
**문서 버전**: v1.0.0
**대상**: 백엔드 + 프론트엔드 + DB 마이그레이션 (소규모, 단일 사이클)
**참조 문서**:
- `eval/2026-05-17-handoff.md` (§3 즉시 조치, §4 P1, §8.3 V26 충돌)
- `backend/src/test/kotlin/com/telenews/eval/DB_CLEAN_ARCH_AUDIT.md` (§3.4 JSON 직렬화 후속)
- `LOCK.md` (DEV-BE-DOM-AUDIT-004 완료, In Progress 비어 있음)

---

## 1. 개요 (Overview)

### 1.1 문제 정의
2026-05-17 2개 라운드(10 서브에이전트)의 결과로 운영 진입 직전 **4개의 잔여 리스크**가 확인되었다.

| 분류 | 항목 | 영향 |
|---|---|---|
| 🔴 P0 — 부팅 차단 | `V26__` 파일 2건 동시 존재 → Flyway 부팅 실패 | 백엔드 재시작 불가 |
| 🔴 P0 — 런타임 | `AgentType` enum 백(`AGGREGATED`) ↔ 프론트(`AGGREGATOR`) 불일치 | 종합 시그널 카드 렌더 누락, undefined 룩업 |
| 🟡 P1 — 수치 정합 | `SignalAggregatorUseCase` 가중 평균 수식이 nothing-op (`÷W × W`) | 종합 점수 ±100 범위 벗어남 / 가중치 의미 상실 |
| 🟡 후속 — 데이터 안전 | `stock_news_daily_summary.top_keywords` 수동 쉼표 split (쉼표 포함 키워드 손상) | 검색/분석 정확도 저하 |

### 1.2 해결 목표
- 운영 환경에서 **백엔드 부팅 → 종합 시그널 카드 정상 표시 → 가중 평균 수치 정확 → JSON 키워드 무손실 저장** 4단계가 모두 통과되는 상태 확보.
- 단일 사이클(추정 30~45분) 안에 직렬로 처리하고 빌드/린트 0건 유지.

### 1.3 비목표 (Out of Scope)
- P1 후속 7건 중 본 PRD 항목 외 5건 (followup-cls / followup-prompt / followup-research-section / followup-admin-stock-api / followup-content-*): 별도 라운드.
- P2 후속 6건: 별도 라운드.
- MySQL 8.0.45 → 8.4.4 업그레이드: Phase 6.
- PageQuery / PageResult 도입 (Spring `Pageable` 제거): 별도 라운드, 도메인 영향 큼.
- 누락 어댑터 6건 (UserPortfolio/Decision/Watchlist + Signal* + TechnicalIndicator RepositoryImpl): 별도 라운드.

---

## 2. 제품 비전

> **"운영 진입 직전 잔여 부팅·런타임·수치·데이터 위험 4건을 한 사이클에 무손실로 정리한다."**

운영팀이 다음 명령으로 부팅 → 종합 시그널 화면 진입 → 가중치 정합 검증 → 키워드 안전 저장 4단계를 끊김 없이 수행할 수 있는 것이 본 PRD의 결과 상태이다.

```bash
./gradlew flywayMigrate && ./gradlew bootRun
# → V27 정상 적용 (V26 충돌 해소)
# → /stocks/{code} 진입 → 종합 시그널 카드 정상 표시 (AgentType 일치)
# → 가중치 합 검증 통과 (±100 범위)
# → top_keywords JSON 무손실 저장 (쉼표 포함 키워드)
```

---

## 3. 사용자 페르소나 및 시나리오

### 3.1 페르소나 — 운영 엔지니어 (Ops-Engineer)
- **현재 차단**: V26 파일 충돌로 `bootRun` 첫 실행 시 `FlywayException: Found more than one migration with version 26`.
- **기대 결과**: PRD 적용 후 부팅 성공 → 백엔드 응답 가능.

### 3.2 페르소나 — 종목 분석 사용자 (End-User)
- **현재 증상**: 종목 페이지 진입 시 종합 시그널 카드의 아이콘/라벨이 빈 박스로 표시되거나 `signals.filter(s => s.agentType === 'AGGREGATOR')` 가 빈 배열을 반환해 카드 자체가 사라짐.
- **기대 결과**: 종합 시그널 카드에 🤖 아이콘과 라벨이 정상 표시 + 점수가 ±100 범위 안에서 가중 평균으로 계산.

### 3.3 페르소나 — 백엔드 데이터 분석가 (Data-Analyst)
- **현재 위험**: `top_keywords` JSON 에 `["인공지능, 머신러닝", "M&A"]` 같이 콤마 포함 키워드 저장 시 split 손상 (`["인공지능", "머신러닝", "M&A"]` 로 잘못 파싱).
- **기대 결과**: Jackson 기반 안전 직렬화로 원본 그대로 저장/복원.

---

## 4. 핵심 기능 정의

### 4.1 기능 1 — V26 파일명 충돌 해소 (P0, 부팅 차단)

| 항목 | 내용 |
|---|---|
| **현 상태** | `V26__enforce_dedup_uniqueness.sql` (foxtrot, 5212 bytes, 22:35) + `V26__signal_accuracy_check_outcome.sql` (golf, 4245 bytes, 22:36) |
| **결정** | golf 의 `V26__signal_accuracy_check_outcome.sql` 은 **유지** (시그널 적중률 인프라가 즉시 운영 필요 + 22:36 작성으로 더 이른 V26 점유 의도). foxtrot 의 `V26__enforce_dedup_uniqueness.sql` 을 **V27 로 rename**. |
| **이유** | (1) DEV-BE-INF-005 가 V26 을 먼저 LOCK 에서 점유, (2) audit 후속 무결성 마이그레이션은 운영 적용까지 시간 여유가 있음, (3) 두 파일을 V26 하나로 병합하면 도메인 경계가 흐려짐 (시그널 적중률 + 통합 콘텐츠 중복 방지는 별도 책임). |
| **DB 영향** | 없음. Flyway `schema_history` 에 V26 이 아직 미적용 상태이므로 단순 rename 으로 충분. |
| **Touch files** | `backend/src/main/resources/db/migration/V26__enforce_dedup_uniqueness.sql` → `V27__enforce_dedup_uniqueness.sql` (내용 헤더 주석만 갱신) |

### 4.2 기능 2 — `AgentType` enum 통일 (P0, 런타임 위험)

| 항목 | 내용 |
|---|---|
| **현 상태** | 백엔드 `AgentType.AGGREGATED` (직렬화 시 `"AGGREGATED"`) ↔ 프론트 4곳에서 `"AGGREGATOR"` 비교 |
| **결정** | **옵션 A — 프론트엔드를 백엔드에 맞춤**. 백엔드는 `AgentSignal.aggregated()` 팩토리 + DB 응답 캐시까지 영향, 변경 범위 작음 (FE 4곳). 핸드오프 §3.1 권고 옵션 A 채택. |
| **Touch files (4건)** | `frontend/src/entities/signal.ts` (라인 7, 32) / `frontend/src/features/stocks/components/SignalCard.tsx` (라인 36) / `frontend/src/features/stocks/components/SignalPanel.tsx` (라인 302) / `frontend/src/features/stocks/components/StockOverview.tsx` (라인 103) ⚠️ 핸드오프가 놓친 5번째 위치 — 본 PRD 에서 추가 식별 |
| **검증** | `pnpm tsc --noEmit` + 종합 시그널 화면 수동 검증 (런타임 시 `AgentType` literal union 타입이 컴파일타임 검출) |

### 4.3 기능 3 — `SignalAggregatorUseCase` 가중 평균 수식 수정 (P1, 수치 정합)

| 항목 | 내용 |
|---|---|
| **현 코드** | `aggregatedScore.divide(totalWeight, 2, HALF_UP).multiply(totalWeight)` (라인 94-95) → 나누고 곱하면 원래 값(또는 반올림 손실만 남음) |
| **수정 후** | `aggregatedScore.divide(totalWeight, 2, HALF_UP)` (multiply 제거) |
| **수학적 근거** | `Σ(score_i × weight_i) / Σ(weight_i)` 가 표준 가중 평균. multiply 가 붙으면 가중치 합이 곱해져 ±100 범위 이탈. NEWS(0.35)+CHART(0.40)+PORTFOLIO(0.25)=1.0 일 때만 우연히 같은 값. 일부 에이전트가 데이터 부족으로 빠지면(`Σweight < 1`) 점수가 과소평가됨. |
| **Touch files** | `backend/src/main/kotlin/com/telenews/application/agent/usecase/SignalAggregatorUseCase.kt` (라인 94-95) |
| **테스트 영향** | 기존 단위 테스트가 가중치 합 = 1.0 케이스만 검증한다면 통과. 가중치 부분합 케이스에서는 새 값이 정답 (테스트가 잘못된 기대값을 가지고 있다면 함께 수정 필요). |

### 4.4 기능 4 — `StringListJsonConverter` 확장 적용 (후속, 데이터 안전)

| 항목 | 내용 |
|---|---|
| **현 코드** | `StockNewsDailySummaryEntity.topKeywords: String?` + 수동 `parseKeywords` / `serializeKeywords` (쉼표 포함 키워드 손상) |
| **수정 후** | `topKeywords: List<String> = emptyList()` + `@Convert(converter = StringListJsonConverter::class)` |
| **재사용 자산** | `DEV-BE-DOM-AUDIT-004` 에서 도입한 `infrastructure/persistence/common/StringListJsonConverter.kt` 그대로 사용 |
| **Touch files** | `backend/src/main/kotlin/com/telenews/infrastructure/persistence/stock/StockNewsDailySummaryEntity.kt` |
| **DB 마이그레이션** | 불필요. 컬럼 타입(`JSON`)은 그대로, 직렬화 방식만 안전 변경. 기존 데이터는 `[]` 또는 `["a","b"]` 형식이라 Jackson 으로 정상 파싱. |

---

## 5. DB 설계

본 PRD 는 신규 테이블/컬럼 없음. 다만 **V26 → V27 rename** 으로 마이그레이션 순서가 다음과 같이 정리된다.

| 버전 | 파일 | 책임 |
|---|---|---|
| `V26__signal_accuracy_check_outcome.sql` | (agent-golf) | `signal_accuracy_checks.outcome`, `evaluated_on` 컬럼 + `is_accurate` 백필 |
| `V27__enforce_dedup_uniqueness.sql` | (본 PRD) | `articles.content_hash`, `disclosure_details.dart_rcept_no` UNIQUE 승격 (비파괴) |

`db-lite.mdc` 의 마이그레이션 표 동기 갱신 필요.

---

## 6. AI 프롬프트 레이어 상세 설계

**N/A** — AI 변경 없음.

---

## 7. API 설계

**N/A** — API 변경 없음. 단, `AgentType` 응답 JSON 의 enum literal 은 그대로 `"AGGREGATED"` 유지.

---

## 8. 상태 머신

**N/A** — 상태 변경 없음.

---

## 9. 프론트엔드 설계

### 9.1 `AgentType` literal union 통일

```diff
- export type AgentType = 'NEWS_AGENT' | 'CHART_AGENT' | 'PORTFOLIO_AGENT' | 'AGGREGATOR';
+ export type AgentType = 'NEWS_AGENT' | 'CHART_AGENT' | 'PORTFOLIO_AGENT' | 'AGGREGATED';

  export const AGENT_TYPE_META: Record<AgentType, ...> = {
    ...
-   AGGREGATOR: { label: '종합 의견', emoji: '🤖', description: '3개 에이전트 가중 합산' },
+   AGGREGATED: { label: '종합 의견', emoji: '🤖', description: '3개 에이전트 가중 합산' },
  };
```

### 9.2 영향 컴포넌트
- `SignalCard.tsx::AGENT_ICON` 키 변경
- `SignalPanel.tsx` 의 `signals.filter(s => s.agentType === ...)` 비교 문자열 변경
- `StockOverview.tsx` 의 `signals.find(s => s.agentType === ...)` 비교 문자열 변경

타입 검사가 컴파일타임에 4곳 모두 잡아주므로 누락 위험은 `pnpm tsc --noEmit` 으로 보장.

---

## 10. 백엔드 클린 아키텍처 구조

### 10.1 `SignalAggregatorUseCase` 수식

```kotlin
// application/agent/usecase/SignalAggregatorUseCase.kt
if (totalWeight > BigDecimal.ZERO) {
-    aggregatedScore = aggregatedScore.divide(totalWeight, 2, RoundingMode.HALF_UP)
-        .multiply(totalWeight) // 참여 에이전트 수 반영
+    aggregatedScore = aggregatedScore.divide(totalWeight, 2, RoundingMode.HALF_UP)
    aggregatedConfidence = aggregatedConfidence.divide(totalWeight, 2, RoundingMode.HALF_UP)
}
```

### 10.2 `StockNewsDailySummaryEntity` 컨버터 적용

```kotlin
// infrastructure/persistence/stock/StockNewsDailySummaryEntity.kt
+ import com.telenews.infrastructure.persistence.common.StringListJsonConverter

- @Column(name = "top_keywords", columnDefinition = "JSON")
- var topKeywords: String? = null,
+ @Convert(converter = StringListJsonConverter::class)
+ @Column(name = "top_keywords", columnDefinition = "JSON")
+ var topKeywords: List<String> = emptyList(),
```

`parseKeywords` / `serializeKeywords` 헬퍼는 제거. `toDomain/fromDomain` 의 변환 호출도 컬렉션 직접 패스스루.

---

## 11. 구현 우선순위 및 마일스톤

### 단일 사이클 (추정 30~45분, 직렬 진행)

| 순서 | 작업 | 추정 | 검증 |
|---|---|---|---|
| 1 | V26 → V27 rename + 파일 헤더 주석 갱신 | 5분 | `ls V2*.sql` 로 V26 1개 / V27 1개 확인 |
| 2 | `AgentType` 프론트 4곳 통일 | 10분 | `pnpm tsc --noEmit` + Grep 잔존 `AGGREGATOR` 0건 |
| 3 | `SignalAggregatorUseCase` 수식 수정 | 5분 | `ReadLints` 0건 + 코드 수동 검증 (해당 단위 테스트 존재 시 동기) |
| 4 | `StockNewsDailySummaryEntity` 컨버터 적용 | 10분 | `ReadLints` 0건 + Grep 잔존 `parseKeywords`/`serializeKeywords` 0건 |
| 5 | 문서 동기화 (handoff §3.1, §4, §8.3 ✅ 표시 / `db-lite.mdc` 마이그레이션 표 / DB_CLEAN_ARCH_AUDIT) | 10분 | 본 PRD 변경 이력 + LOCK Completed |

### 검증 명령 (필수)
```bash
# 1. 백엔드 컴파일 (가능한 환경에서)
cd backend && ./gradlew compileKotlin compileTestKotlin

# 2. 프론트 타입 + 린트
cd frontend && pnpm tsc --noEmit && pnpm lint

# 3. 마이그레이션 충돌 해소 확인
ls backend/src/main/resources/db/migration/V26__*.sql | wc -l   # → 1
ls backend/src/main/resources/db/migration/V27__*.sql | wc -l   # → 1
```

---

## 12. 비기능 요구사항

| 항목 | 기준 |
|---|---|
| 빌드 시간 영향 | 없음 (소규모 변경) |
| 런타임 성능 영향 | 없음 (Jackson 직렬화 vs 수동 split — 직렬화는 O(N) 동일, 키 5개 미만이라 무시 가능) |
| 메모리 영향 | 없음 |
| API 호환성 | 100% 유지 (백엔드 응답 JSON 변경 없음) |
| DB 호환성 | 100% 유지 (컬럼 타입 동일, 마이그레이션 비파괴) |

---

## 13. 보안 요구사항

본 PRD 의 변경은 보안 영향 없음. 단 핸드오프 §3.2.3 의 `JWT_SECRET` placeholder 교체는 본 PRD 와 **별도로 즉시 처리 필요** (운영 진입 차단).

---

## 14. 성공 지표

| 지표 | 목표 |
|---|---|
| Flyway 마이그레이션 V26/V27 부팅 성공 | ✅ |
| 종합 시그널 카드 정상 렌더링 (`/stocks/{code}`) | ✅ |
| `pnpm tsc --noEmit` 통과 | ✅ |
| `ReadLints` 0건 | ✅ |
| 가중치 부분합 케이스 수치 정합 (예: NEWS+CHART 만 참여 시 점수 = `(s_n × 0.35 + s_c × 0.40) / 0.75`) | ✅ (수동 계산 일치) |
| `stock_news_daily_summary.top_keywords` 쉼표 포함 키워드 보존 | ✅ (직렬화 라운드트립 단위 검증) |

---

## 15. 리스크 및 대응

| 리스크 | 영향 | 대응 |
|---|---|---|
| `AgentType` enum 변경 시 기존 응답 캐시 (Redis) 에 `AGGREGATOR` 키 잔존 | 캐시 적중률 일시 저하 | Redis 캐시는 enum literal 을 키로 안 쓰는 구조 (값으로만 사용) → 영향 없음 확인됨 |
| V27 로 rename 시 다른 에이전트가 이미 V27 을 점유 | rename 충돌 | `ls V2*.sql` 사전 확인 (현재 V25/V27 모두 비어 있음 — 안전) |
| `SignalAggregatorUseCase` 의 단위 테스트가 잘못된 기대값으로 작성되어 있을 경우 | 테스트 실패 | 테스트 발견 시 새 수식으로 기대값 동기화 (테스트는 우리 변경의 종속물이지 결정권자가 아님) |
| Jackson 컨버터의 기존 데이터 호환성 | 기존 `topKeywords` 가 `null` 또는 `[]` | 컨버터는 `null/blank → emptyList` 폴백, 정상 |
| 잔존 다른 JSON 컬럼 (refined_context 등) 미통일 | 데이터 손상 가능성 잠재 | 본 PRD 비목표. 별도 후속 라운드로 분리 — `DB_CLEAN_ARCH_AUDIT §3.4` 후속 |

---

## 16. 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|---|---|---|---|
| v1.0.0 | 2026-05-17 | 최초 작성 — 운영 진입 차단 P0 2건 + P1 1건 + 데이터 안전 1건 (총 4건) 정리 PRD | agent-foxtrot (Phase 4 안정화 라인) |
