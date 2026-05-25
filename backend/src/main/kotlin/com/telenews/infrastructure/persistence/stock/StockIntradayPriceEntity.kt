package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.StockIntradayPrice
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDateTime

@Entity
@Table(name = "stock_intraday_prices")
class StockIntradayPriceEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "stock_code", nullable = false, length = 20)
    val stockCode: String,
    @Enumerated(EnumType.STRING)
    @Column(name = "interval_type", nullable = false, length = 10)
    val intervalType: IntradayInterval,
    @Column(name = "trade_time", nullable = false)
    val tradeTime: LocalDateTime,
    @Column(name = "open_price", nullable = false)
    val openPrice: Long,
    @Column(name = "high_price", nullable = false)
    val highPrice: Long,
    @Column(name = "low_price", nullable = false)
    val lowPrice: Long,
    @Column(name = "close_price", nullable = false)
    val closePrice: Long,
    @Column(nullable = false)
    val volume: Long = 0,
    @Column(nullable = false, length = 20)
    val market: String = "KOSPI",
    @Column(nullable = false, length = 50)
    val source: String = "YAHOO",
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    val updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): StockIntradayPrice =
        StockIntradayPrice(
            id = id,
            stockCode = stockCode,
            intervalType = intervalType,
            tradeTime = tradeTime,
            openPrice = openPrice,
            highPrice = highPrice,
            lowPrice = lowPrice,
            closePrice = closePrice,
            volume = volume,
            market = market,
            source = source,
        )

    companion object {
        fun fromDomain(domain: StockIntradayPrice): StockIntradayPriceEntity =
            StockIntradayPriceEntity(
                id = domain.id,
                stockCode = domain.stockCode,
                intervalType = domain.intervalType,
                tradeTime = domain.tradeTime,
                openPrice = domain.openPrice,
                highPrice = domain.highPrice,
                lowPrice = domain.lowPrice,
                closePrice = domain.closePrice,
                volume = domain.volume,
                market = domain.market,
                source = domain.source,
            )
    }
}
