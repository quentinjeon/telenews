package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.Market
import com.telenews.domain.stock.Stock
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "stocks")
class StockEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false, unique = true, length = 20)
    val code: String,
    @Column(nullable = false, length = 100)
    var name: String,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var market: Market = Market.KOSPI,
    @Column(length = 100)
    var sector: String? = null,
    @Column(name = "dart_corp_code", length = 8)
    var dartCorpCode: String? = null,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): Stock =
        Stock(
            id = id,
            code = code,
            name = name,
            market = market,
            sector = sector,
            dartCorpCode = dartCorpCode,
            isActive = isActive,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(stock: Stock): StockEntity =
            StockEntity(
                id = stock.id,
                code = stock.code,
                name = stock.name,
                market = stock.market,
                sector = stock.sector,
                dartCorpCode = stock.dartCorpCode,
                isActive = stock.isActive,
                createdAt = stock.createdAt,
                updatedAt = stock.updatedAt,
            )
    }
}
