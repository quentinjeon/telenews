package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.StockNewsDailySummary
import com.telenews.domain.stock.StockNewsSummaryRepository
import org.springframework.stereotype.Component
import java.time.LocalDate

@Component
class StockNewsSummaryRepositoryImpl(
    private val jpaRepository: StockNewsDailySummaryJpaRepository,
) : StockNewsSummaryRepository {
    override fun findByCodeAndDateRange(
        stockCode: String,
        dateFrom: LocalDate,
        dateTo: LocalDate,
    ): List<StockNewsDailySummary> =
        jpaRepository
            .findByStockCodeAndSummaryDateBetweenOrderBySummaryDateAsc(stockCode, dateFrom, dateTo)
            .map { it.toDomain() }

    override fun findByCodeAndDate(
        stockCode: String,
        date: LocalDate,
    ): StockNewsDailySummary? = jpaRepository.findByStockCodeAndSummaryDate(stockCode, date)?.toDomain()

    override fun save(summary: StockNewsDailySummary): StockNewsDailySummary =
        jpaRepository.save(StockNewsDailySummaryEntity.fromDomain(summary)).toDomain()

    override fun saveAll(summaries: List<StockNewsDailySummary>): List<StockNewsDailySummary> =
        jpaRepository.saveAll(summaries.map { StockNewsDailySummaryEntity.fromDomain(it) }).map { it.toDomain() }
}
