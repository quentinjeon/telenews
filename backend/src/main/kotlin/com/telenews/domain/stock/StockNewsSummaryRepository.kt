package com.telenews.domain.stock

import java.time.LocalDate

/**
 * StockNewsDailySummary Repository 포트 (인터페이스)
 */
interface StockNewsSummaryRepository {
    fun findByCodeAndDateRange(
        stockCode: String,
        dateFrom: LocalDate,
        dateTo: LocalDate,
    ): List<StockNewsDailySummary>

    fun findByCodeAndDate(
        stockCode: String,
        date: LocalDate,
    ): StockNewsDailySummary?

    fun save(summary: StockNewsDailySummary): StockNewsDailySummary

    fun saveAll(summaries: List<StockNewsDailySummary>): List<StockNewsDailySummary>
}
