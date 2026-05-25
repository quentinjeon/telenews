package com.telenews.application.user.dto

import com.telenews.domain.user.UserPortfolio
import java.time.Instant

data class PortfolioItemDto(
    val id: Long,
    val stockCode: String,
    val quantity: Int,
    val avgBuyPrice: Long,
    val currentPrice: Long?,
    val pnlPct: Double?,
    val marketValue: Long?,
    val memo: String?,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        fun from(
            p: UserPortfolio,
            currentPrice: Long?,
        ): PortfolioItemDto =
            PortfolioItemDto(
                id = p.id!!,
                stockCode = p.stockCode,
                quantity = p.quantity,
                avgBuyPrice = p.avgBuyPrice,
                currentPrice = currentPrice,
                pnlPct = currentPrice?.let { p.calcPnlPct(it) },
                marketValue = currentPrice?.let { it * p.quantity },
                memo = p.memo,
                createdAt = p.createdAt,
                updatedAt = p.updatedAt,
            )
    }
}

data class AddPositionRequest(
    val stockCode: String,
    val quantity: Int,
    val buyPrice: Long,
    val memo: String? = null,
)

data class ReducePositionRequest(
    val quantity: Int,
)
