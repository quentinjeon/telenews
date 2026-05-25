package com.telenews.domain.agent

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate

/**
 * 시그널 적중률 추적 도메인 엔티티
 * - 시그널 생성 후 1/3/7/30일 뒤 실제 주가와 비교하여 적중 여부 판정 (ADR-030)
 * - DEV-BE-DOM-001: TrackSignalAccuracyUseCase 가 사용
 *
 * 적중 판정 규칙 (delta = (P1 - P0) / P0)
 * - BUY 류  : delta >= +1% → HIT, delta <= -1% → MISS, 그 사이 → NEUTRAL
 * - SELL 류 : delta <= -1% → HIT, delta >= +1% → MISS, 그 사이 → NEUTRAL
 * - HOLD    : |delta| < 1% → HIT, 그 외 → MISS
 * - 가격 데이터 누락 → INSUFFICIENT_DATA (재시도 대상)
 */
data class SignalAccuracyCheck(
    val id: Long? = null,
    val signalId: Long,
    val checkType: CheckType,
    // 시그널 시점 주가 (P0)
    val signalPrice: Long,
    // 확인 시점 주가 (P1)
    val checkPrice: Long? = null,
    val priceChangePct: BigDecimal? = null,
    // 적중 판정 — 기존 컬럼 (TRUE=적중 / FALSE=빗나감 / NULL=미확인)
    val isAccurate: Boolean? = null,
    val checkedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    // === DEV-BE-DOM-001 추가 필드 (도메인 전용, JPA 매핑은 DEV-BE-INF 슬롯에서 보강) ===
    val outcome: OutcomeType? = null,
    val evaluatedOn: LocalDate? = null,
) {
    /**
     * 적중 여부 판정 (기존 시그니처 — 하위 호환 유지)
     * - 새 코드에서는 [SignalAccuracyCheck.Companion.evaluate] 팩토리 사용 권장
     */
    fun evaluate(
        currentPrice: Long,
        signalType: SignalType,
    ): SignalAccuracyCheck {
        val pct = calculateChangePct(signalPrice, currentPrice)
        val outcome = decideOutcome(signalType, pct)
        return copy(
            checkPrice = currentPrice,
            priceChangePct = pct,
            isAccurate = outcome.toIsAccurate(),
            outcome = outcome,
            checkedAt = Instant.now(),
        )
    }

    /**
     * 미평가 상태인지 (재시도 대상 포함)
     */
    fun isPending(): Boolean = outcome == null || outcome == OutcomeType.INSUFFICIENT_DATA

    /**
     * 평가 완료 여부 (HIT/MISS/NEUTRAL 중 하나)
     */
    fun isEvaluated(): Boolean = outcome != null && outcome != OutcomeType.INSUFFICIENT_DATA

    companion object {
        /** BUY/SELL 시그널 적중 판정 임계값 — priceChangePct 단위로 1.0 (= 1%) */
        val HIT_THRESHOLD_PCT: BigDecimal = BigDecimal("1.0")

        fun createPending(
            signalId: Long,
            checkType: CheckType,
            signalPrice: Long,
        ): SignalAccuracyCheck =
            SignalAccuracyCheck(
                signalId = signalId,
                checkType = checkType,
                signalPrice = signalPrice,
            )

        /**
         * 적중률 평가 팩토리 — P0/P1 주가와 시그널 타입으로 결과를 계산해 완성된 엔티티 반환
         */
        fun evaluate(
            signalId: Long,
            horizon: CheckType,
            signalType: SignalType,
            signalPrice: Long,
            currentPrice: Long,
            evaluatedOn: LocalDate,
        ): SignalAccuracyCheck {
            val pct = calculateChangePct(signalPrice, currentPrice)
            val outcome = decideOutcome(signalType, pct)
            return SignalAccuracyCheck(
                signalId = signalId,
                checkType = horizon,
                signalPrice = signalPrice,
                checkPrice = currentPrice,
                priceChangePct = pct,
                isAccurate = outcome.toIsAccurate(),
                outcome = outcome,
                evaluatedOn = evaluatedOn,
                checkedAt = Instant.now(),
            )
        }

        /**
         * 주가 데이터 누락 시 사용 — 재시도 대상으로 기록
         */
        fun insufficientData(
            signalId: Long,
            horizon: CheckType,
            signalPrice: Long,
            evaluatedOn: LocalDate,
        ): SignalAccuracyCheck =
            SignalAccuracyCheck(
                signalId = signalId,
                checkType = horizon,
                signalPrice = signalPrice,
                outcome = OutcomeType.INSUFFICIENT_DATA,
                evaluatedOn = evaluatedOn,
                checkedAt = Instant.now(),
            )

        /**
         * 등락률 계산 — priceChangePct 단위 (1.0 = 1%)
         */
        internal fun calculateChangePct(
            signalPrice: Long,
            currentPrice: Long,
        ): BigDecimal {
            if (signalPrice <= 0) return BigDecimal.ZERO
            return BigDecimal(currentPrice - signalPrice)
                .divide(BigDecimal(signalPrice), 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal(100))
                .setScale(2, RoundingMode.HALF_UP)
        }

        /**
         * 시그널 타입 + 등락률로 적중 결과 결정
         */
        internal fun decideOutcome(
            signalType: SignalType,
            changePct: BigDecimal,
        ): OutcomeType {
            val threshold = HIT_THRESHOLD_PCT
            return when {
                signalType.isBuySignal() ->
                    when {
                        changePct >= threshold -> OutcomeType.HIT
                        changePct <= threshold.negate() -> OutcomeType.MISS
                        else -> OutcomeType.NEUTRAL
                    }

                signalType.isSellSignal() ->
                    when {
                        changePct <= threshold.negate() -> OutcomeType.HIT
                        changePct >= threshold -> OutcomeType.MISS
                        else -> OutcomeType.NEUTRAL
                    }

                else -> if (changePct.abs() < threshold) OutcomeType.HIT else OutcomeType.MISS
            }
        }

        private fun OutcomeType.toIsAccurate(): Boolean? =
            when (this) {
                OutcomeType.HIT -> true
                OutcomeType.MISS -> false
                OutcomeType.NEUTRAL -> false
                OutcomeType.INSUFFICIENT_DATA -> null
            }
    }
}

/**
 * 적중률 확인 시점 (= SignalHorizon)
 * - D1=1일, D3=3일, D7=7일, D30=30일 후 평가
 */
enum class CheckType(
    val days: Int,
) {
    DAY_1(1),
    DAY_3(3),
    DAY_7(7),
    DAY_30(30),
    ;

    companion object {
        fun fromString(value: String): CheckType = entries.find { it.name == value.uppercase() } ?: DAY_1
    }
}

/**
 * 적중 판정 결과 유형
 * - HIT: 시그널 방향과 실제 주가 변동이 일치 (BUY 류 +1% 이상, SELL 류 -1% 이하, HOLD 등락 1% 미만)
 * - MISS: 시그널 방향과 반대 또는 HOLD 가 큰 폭으로 움직임
 * - NEUTRAL: BUY/SELL 시그널이지만 등락폭이 임계치 미만 (HOLD 와 사실상 동일)
 * - INSUFFICIENT_DATA: P0 또는 P1 주가 데이터가 누락되어 평가 불가 (재시도 대상)
 */
enum class OutcomeType {
    HIT,
    MISS,
    NEUTRAL,
    INSUFFICIENT_DATA,
    ;

    fun isHit(): Boolean = this == HIT

    fun isMiss(): Boolean = this == MISS

    fun isRetryable(): Boolean = this == INSUFFICIENT_DATA
}
