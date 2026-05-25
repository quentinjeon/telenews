package com.telenews.infrastructure.persistence.stock

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.time.LocalDate

@Repository
interface StockPriceJpaRepository : JpaRepository<StockPriceEntity, Long> {
    fun findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(
        stockCode: String,
        dateFrom: LocalDate,
        dateTo: LocalDate,
    ): List<StockPriceEntity>

    fun findByStockCodeAndTradeDate(
        stockCode: String,
        tradeDate: LocalDate,
    ): StockPriceEntity?

    fun findFirstByStockCodeOrderByTradeDateDesc(stockCode: String): StockPriceEntity?

    fun existsByStockCodeAndTradeDate(
        stockCode: String,
        tradeDate: LocalDate,
    ): Boolean
}
