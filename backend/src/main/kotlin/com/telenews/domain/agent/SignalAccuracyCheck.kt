package com.telenews.domain.agent

import java.math.BigDecimal
import java.time.Instant

/**
 * 시그널 적중률 추적 도메인 엔티티
 * - 시그널 생성 후 1/3/7/30일 뒤 주가 변동과 비교하여 적중 여부 판정
 */
data class SignalAccuracyCheck(
    val id: Long? = null,
    val signalId: Long,
    val checkType: CheckType,

    // 시그널 시점 주가
    val signalPrice: Long,

    // 확인 시점 주가
    val checkPrice: Long? = null,
    val priceChangePct: BigDecimal? = null,

    // 적중 판정
    val isAccurate: Boolean? = null,
    val checkedAt: Instant? = null,

    val createdAt: Instant = Instant.now(),
) {
    /**
     * 적중 여부 판정 — 시그널 방향과 주가 방향 일치 여부
     */
    fun evaluate(currentPrice: Long, signalType: SignalType): SignalAccuracyCheck {
        val changePct = if (signalPrice > 0) {
            BigDecimal(currentPrice - signalPrice)
                .divide(BigDecimal(signalPrice), 4, java.math.RoundingMode.HALF_UP)
                .multiply(BigDecimal(100))
        } else {
            BigDecimal.ZERO
        }

        val accurate = when (signalType) {
            SignalType.STRONG_BUY, SignalType.BUY -> changePct > BigDecimal.ZERO
            SignalType.STRONG_SELL, SignalType.SELL -> changePct < BigDecimal.ZERO
            SignalType.HOLD -> changePct.abs() < BigDecimal("3.0") // 3% 이내 변동
        }

        return copy(
            checkPrice = currentPrice,
            priceChangePct = changePct,
            isAccurate = accurate,
            checkedAt = Instant.now(),
        )
    }

    companion object {
        fun createPending(signalId: Long, checkType: CheckType, signalPrice: Long): SignalAccuracyCheck =
            SignalAccuracyCheck(
                signalId = signalId,
                checkType = checkType,
                signalPrice = signalPrice,
            )
    }
}

/**
 * 적중률 확인 시점
 */
enum class CheckType(val days: Int) {
    DAY_1(1),
    DAY_3(3),
    DAY_7(7),
    DAY_30(30),
    ;

    companion object {
        fun fromString(value: String): CheckType =
            entries.find { it.name == value.uppercase() } ?: DAY_1
    }
}
