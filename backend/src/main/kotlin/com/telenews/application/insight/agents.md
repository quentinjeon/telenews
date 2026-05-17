# 🟡 application/insight — 인사이트/적중률 UseCase

**레이어**: Application (UseCase)
**의존성**: Domain 레이어만 의존 (Infrastructure / Presentation 의존 금지)
**최종 업데이트**: 2026-05-17 (Phase 4 — DEV-BE-DOM-001 시그널 적중률 자동 추적 배치)

---

## 패키지 목적

에이전트 시그널(`agent/`)이 생성한 투자 시그널에 대해 **사후 검증·인사이트**를 생성하는 UseCase 모음.

- 시그널 발급 → (1/3/7/30일 경과) → 실제 주가와 비교 → 적중 여부 기록
- 향후: 적중률 기반 에이전트 가중치 보정, 인사이트 리포트 생성, 일일 브리핑 통합

---

## usecase/TrackSignalAccuracyUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 발급된 `AgentSignal` 에 대해 N일 후 실제 주가와 비교하여 적중 여부를 자동 기록 (ADR-030) |
| **의존성** | `AgentSignalRepository`, `SignalAccuracyCheckRepository`, `StockPriceRepository` |
| **어노테이션** | `@Service`, `@Transactional` |
| **호출 컨텍스트** | 인프라 스케줄러(매일 1회 권장) — 등록은 DEV-BE-INF 슬롯에서 처리 |

| 메서드 | 입력 | 출력 | 설명 |
|--------|------|------|------|
| `trackForToday()` | — | `SignalAccuracyTrackingResult` | 오늘(Asia/Seoul) 기준 일괄 평가 |
| `trackOn(evaluatedOn)` | `LocalDate` | `SignalAccuracyTrackingResult` | 지정 날짜 기준 일괄 평가 (백필 가능) |

### 평가 파이프라인

```
for horizon in [DAY_1, DAY_3, DAY_7, DAY_30]:
    generatedDate = evaluatedOn - horizon.days
    signals = AgentSignalRepository.findSignalsForAccuracyCheck(generatedDate, horizon)
    signals.filter { 아직 해당 horizon 으로 평가되지 않은 시그널만 }
    for each signal:
        P0 = StockPriceRepository.findByCodeAndDate(stockCode, generatedDate)
        P1 = StockPriceRepository.findByCodeAndDate(stockCode, evaluatedOn)
        if P0 or P1 is null:
            save(SignalAccuracyCheck.insufficientData(...))   # 재시도 대상
        else:
            check = SignalAccuracyCheck.evaluate(signalId, horizon, signalType, P0, P1, evaluatedOn)
            save(check)
            if horizon == DAY_30 and outcome in [HIT, MISS, NEUTRAL]:
                AgentSignalRepository.save(signal.markAccuracyChecked())
```

### 적중 판정 규칙 (`SignalAccuracyCheck.decideOutcome`)

| 시그널 타입 | HIT 조건 | MISS 조건 | NEUTRAL |
|------------|----------|-----------|---------|
| STRONG_BUY / BUY | `delta ≥ +1%` | `delta ≤ -1%` | 그 사이 |
| STRONG_SELL / SELL | `delta ≤ -1%` | `delta ≥ +1%` | 그 사이 |
| HOLD | `\|delta\| < 1%` | 그 외 | — |
| (주가 누락) | — | — | `INSUFFICIENT_DATA` (재시도 가능) |

> `delta = (P1 - P0) / P0 × 100`, 단위는 percent.

### 출력 DTO

| DTO | 필드 |
|-----|------|
| `SignalAccuracyTrackingResult` | evaluatedOn, perHorizon, totalSignals, totalHits, totalMisses, totalNeutrals, totalInsufficient |
| `HorizonEvaluationStat` | horizon, evaluated, hits, misses, neutrals, insufficient |

### 보류 작업 (DEV-BE-INF 슬롯)

1. `AgentSignalRepository.findSignalsForAccuracyCheck(generatedDate, horizon)` 의 정밀 SQL 구현
   - 현재 기본 구현은 `emptyList()` — JPA 쿼리(`@Query`) 또는 spec 으로 `DATE(generated_at) = :generatedDate` 조건 보강 필요
2. 일일 스케줄러 등록 (`ScrapingScheduler` 또는 별도 스케줄러)
   - 권장 cron: `0 30 19 * * MON-FRI` (장 마감 + 주가 수집 직후)
3. `signal_accuracy_checks` 테이블에 `outcome` / `evaluated_on` 컬럼 추가 마이그레이션
   - 현재 도메인은 `outcome`/`evaluatedOn` 필드를 가지지만 JPA 매핑은 미반영 → `isAccurate` 로 다운캐스트되어 영속화됨
