package com.telenews.infrastructure.persistence.user

import com.telenews.domain.user.UserPortfolio
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "user_portfolios")
class UserPortfolioEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    @Column(name = "stock_code", nullable = false, length = 20)
    val stockCode: String,
    @Column(nullable = false)
    var quantity: Int = 0,
    @Column(name = "avg_buy_price", nullable = false)
    var avgBuyPrice: Long = 0,
    @Column(columnDefinition = "TEXT")
    var memo: String? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): UserPortfolio =
        UserPortfolio(
            id = id,
            userId = userId,
            stockCode = stockCode,
            quantity = quantity,
            avgBuyPrice = avgBuyPrice,
            memo = memo,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(domain: UserPortfolio): UserPortfolioEntity =
            UserPortfolioEntity(
                id = domain.id,
                userId = domain.userId,
                stockCode = domain.stockCode,
                quantity = domain.quantity,
                avgBuyPrice = domain.avgBuyPrice,
                memo = domain.memo,
                createdAt = domain.createdAt,
                updatedAt = domain.updatedAt,
            )
    }
}
