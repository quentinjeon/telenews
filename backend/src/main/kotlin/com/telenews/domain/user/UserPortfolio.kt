package com.telenews.domain.user

import java.time.Instant

/**
 * 사용자 포트폴리오 도메인 엔티티
 * - 보유 종목, 수량, 평균 매수 단가
 */
data class UserPortfolio(
    val id: Long? = null,
    val userId: Long,
    val stockCode: String,
    val quantity: Int = 0,
    val avgBuyPrice: Long = 0,
    val memo: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    /**
     * 매수 시 수량/평균가 업데이트
     */
    fun addPosition(
        addQuantity: Int,
        buyPrice: Long,
    ): UserPortfolio {
        val totalCost = (quantity.toLong() * avgBuyPrice) + (addQuantity.toLong() * buyPrice)
        val newQuantity = quantity + addQuantity
        val newAvgPrice = if (newQuantity > 0) totalCost / newQuantity else 0
        return copy(
            quantity = newQuantity,
            avgBuyPrice = newAvgPrice,
            updatedAt = Instant.now(),
        )
    }

    /**
     * 매도 시 수량 감소 (평균가는 유지)
     */
    fun reducePosition(sellQuantity: Int): UserPortfolio {
        require(sellQuantity <= quantity) { "매도 수량이 보유 수량을 초과합니다" }
        return copy(
            quantity = quantity - sellQuantity,
            updatedAt = Instant.now(),
        )
    }

    /**
     * 평가 손익률 계산
     */
    fun calcPnlPct(currentPrice: Long): Double {
        if (avgBuyPrice <= 0) return 0.0
        return ((currentPrice - avgBuyPrice).toDouble() / avgBuyPrice) * 100
    }
}
