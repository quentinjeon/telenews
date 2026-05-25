package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.StockIntradayPrice
import com.telenews.domain.stock.StockIntradayPriceRepository
import org.springframework.stereotype.Component
import java.time.LocalDateTime

@Component
class StockIntradayPriceRepositoryImpl(
    private val jpa: StockIntradayPriceJpaRepository,
) : StockIntradayPriceRepository {
    override fun findByCodeAndIntervalAndTimeRange(
        stockCode: String,
        interval: IntradayInterval,
        from: LocalDateTime,
        to: LocalDateTime,
    ): List<StockIntradayPrice> =
        jpa
            .findByCodeAndIntervalAndTimeRange(stockCode, interval, from, to)
            .map { it.toDomain() }

    override fun save(price: StockIntradayPrice): StockIntradayPrice = jpa.save(StockIntradayPriceEntity.fromDomain(price)).toDomain()

    override fun saveAll(prices: List<StockIntradayPrice>): List<StockIntradayPrice> =
        jpa
            .saveAll(prices.map { StockIntradayPriceEntity.fromDomain(it) })
            .map { it.toDomain() }

    override fun existsByKey(
        stockCode: String,
        interval: IntradayInterval,
        tradeTime: LocalDateTime,
    ): Boolean = jpa.existsByStockCodeAndIntervalTypeAndTradeTime(stockCode, interval, tradeTime)

    override fun findLatestByCodeAndInterval(
        stockCode: String,
        interval: IntradayInterval,
    ): StockIntradayPrice? =
        jpa
            .findFirstByStockCodeAndIntervalTypeOrderByTradeTimeDesc(stockCode, interval)
            ?.toDomain()
}
