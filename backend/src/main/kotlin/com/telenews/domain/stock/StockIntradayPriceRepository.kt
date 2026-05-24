package com.telenews.domain.stock

import java.time.LocalDateTime

/**
 * 분봉 가격 Repository 포트.
 */
interface StockIntradayPriceRepository {

    fun findByCodeAndIntervalAndTimeRange(
        stockCode: String,
        interval: IntradayInterval,
        from: LocalDateTime,
        to: LocalDateTime,
    ): List<StockIntradayPrice>

    fun save(price: StockIntradayPrice): StockIntradayPrice

    fun saveAll(prices: List<StockIntradayPrice>): List<StockIntradayPrice>

    /** 동일 (stockCode, interval, time) 행 존재 여부 — Upsert 결정용 */
    fun existsByKey(
        stockCode: String,
        interval: IntradayInterval,
        tradeTime: LocalDateTime,
    ): Boolean

    /** 윈도우 내 가장 최근 분봉 (캐시 freshness 판정용) */
    fun findLatestByCodeAndInterval(
        stockCode: String,
        interval: IntradayInterval,
    ): StockIntradayPrice?
}
