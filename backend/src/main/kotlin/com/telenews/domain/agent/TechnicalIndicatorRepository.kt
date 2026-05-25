package com.telenews.domain.agent

import java.time.LocalDate

/**
 * TechnicalIndicator Repository 포트 (인터페이스)
 */
interface TechnicalIndicatorRepository {
    fun findByStockCodeAndDate(
        stockCode: String,
        tradeDate: LocalDate,
    ): TechnicalIndicator?

    fun findByStockCodeAndDateRange(
        stockCode: String,
        from: LocalDate,
        to: LocalDate,
    ): List<TechnicalIndicator>

    fun findLatestByStockCode(stockCode: String): TechnicalIndicator?

    fun save(indicator: TechnicalIndicator): TechnicalIndicator

    fun saveAll(indicators: List<TechnicalIndicator>): List<TechnicalIndicator>

    fun existsByStockCodeAndDate(
        stockCode: String,
        tradeDate: LocalDate,
    ): Boolean
}
