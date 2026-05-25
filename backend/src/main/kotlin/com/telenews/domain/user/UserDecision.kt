package com.telenews.domain.user

import java.math.BigDecimal
import java.time.Instant

/**
 * 사용자 매매 의사결정 기록 도메인 엔티티
 * - 불변 이벤트 로그 (signal_snapshot은 생성 시점 기록, 이후 변경 불가)
 */
data class UserDecision(
    val id: Long? = null,
    val userId: Long,
    val stockCode: String,
    // 의사결정
    val decisionType: DecisionType,
    val quantity: Int? = null,
    val price: Long? = null,
    // 시그널 참조
    val signalId: Long? = null,
    val signalSnapshot: String? = null, // JSON 불변 저장
    // 메모
    val memo: String? = null,
    // 결과 추적
    val resultPrice: Long? = null,
    val resultPnlPct: BigDecimal? = null,
    val resultCheckedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
) {
    /**
     * 결과 기록 (주가 대비 손익률 계산)
     */
    fun recordResult(currentPrice: Long): UserDecision {
        val pnl =
            if (price != null && price > 0) {
                BigDecimal(currentPrice - price)
                    .divide(BigDecimal(price), 4, java.math.RoundingMode.HALF_UP)
                    .multiply(BigDecimal(100))
            } else {
                null
            }

        return copy(
            resultPrice = currentPrice,
            resultPnlPct = pnl,
            resultCheckedAt = Instant.now(),
        )
    }
}

enum class DecisionType {
    BUY,
    SELL,
    HOLD,
    ;

    companion object {
        fun fromString(value: String): DecisionType = entries.find { it.name == value.uppercase() } ?: HOLD
    }
}
