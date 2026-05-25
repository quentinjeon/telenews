package com.telenews.domain.stock

import java.time.LocalDate

/**
 * StockPrice Repository 포트 (인터페이스)
 */
interface StockPriceRepository {
    fun findByCodeAndDateRange(
        stockCode: String,
        dateFrom: LocalDate,
        dateTo: LocalDate,
    ): List<StockPrice>

    fun findByCodeAndDate(
        stockCode: String,
        date: LocalDate,
    ): StockPrice?

    fun findLatestByCode(stockCode: String): StockPrice?

    fun save(stockPrice: StockPrice): StockPrice

    fun saveAll(stockPrices: List<StockPrice>): List<StockPrice>

    fun existsByCodeAndDate(
        stockCode: String,
        date: LocalDate,
    ): Boolean
}
