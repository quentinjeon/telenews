package com.telenews.infrastructure.persistence.stock

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.time.LocalDate

@Repository
interface StockNewsDailySummaryJpaRepository : JpaRepository<StockNewsDailySummaryEntity, Long> {
    fun findByStockCodeAndSummaryDateBetweenOrderBySummaryDateAsc(
        stockCode: String,
        dateFrom: LocalDate,
        dateTo: LocalDate,
    ): List<StockNewsDailySummaryEntity>

    fun findByStockCodeAndSummaryDate(
        stockCode: String,
        summaryDate: LocalDate,
    ): StockNewsDailySummaryEntity?
}
