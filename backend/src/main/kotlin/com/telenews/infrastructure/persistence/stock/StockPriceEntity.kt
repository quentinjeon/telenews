package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.StockPrice
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@Entity
@Table(name = "stock_prices")
class StockPriceEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "stock_code", nullable = false, length = 20)
    val stockCode: String,
    @Column(name = "trade_date", nullable = false)
    val tradeDate: LocalDate,
    @Column(name = "open_price", nullable = false)
    var openPrice: Long,
    @Column(name = "high_price", nullable = false)
    var highPrice: Long,
    @Column(name = "low_price", nullable = false)
    var lowPrice: Long,
    @Column(name = "close_price", nullable = false)
    var closePrice: Long,
    @Column(nullable = false)
    var volume: Long,
    @Column(name = "change_pct")
    var changePct: BigDecimal? = null,
    @Column(name = "market_cap")
    var marketCap: Long? = null,
    @Column(nullable = false, length = 20)
    var market: String = "KOSPI",
    @Column(nullable = false, length = 50)
    var source: String = "KRX",
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): StockPrice =
        StockPrice(
            id = id,
            stockCode = stockCode,
            tradeDate = tradeDate,
            openPrice = openPrice,
            highPrice = highPrice,
            lowPrice = lowPrice,
            closePrice = closePrice,
            volume = volume,
            changePct = changePct,
            marketCap = marketCap,
            market = market,
            source = source,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(domain: StockPrice): StockPriceEntity =
            StockPriceEntity(
                id = domain.id,
                stockCode = domain.stockCode,
                tradeDate = domain.tradeDate,
                openPrice = domain.openPrice,
                highPrice = domain.highPrice,
                lowPrice = domain.lowPrice,
                closePrice = domain.closePrice,
                volume = domain.volume,
                changePct = domain.changePct,
                marketCap = domain.marketCap,
                market = domain.market,
                source = domain.source,
                createdAt = domain.createdAt,
                updatedAt = domain.updatedAt,
            )
    }
}
