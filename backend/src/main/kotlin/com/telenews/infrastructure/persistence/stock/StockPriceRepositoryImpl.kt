package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.StockPrice
import com.telenews.domain.stock.StockPriceRepository
import org.springframework.stereotype.Component
import java.time.LocalDate

@Component
class StockPriceRepositoryImpl(
    private val jpaRepository: StockPriceJpaRepository,
) : StockPriceRepository {
    override fun findByCodeAndDateRange(
        stockCode: String,
        dateFrom: LocalDate,
        dateTo: LocalDate,
    ): List<StockPrice> =
        jpaRepository
            .findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(stockCode, dateFrom, dateTo)
            .map { it.toDomain() }

    override fun findByCodeAndDate(
        stockCode: String,
        date: LocalDate,
    ): StockPrice? = jpaRepository.findByStockCodeAndTradeDate(stockCode, date)?.toDomain()

    override fun findLatestByCode(stockCode: String): StockPrice? =
        jpaRepository.findFirstByStockCodeOrderByTradeDateDesc(stockCode)?.toDomain()

    override fun save(stockPrice: StockPrice): StockPrice = jpaRepository.save(StockPriceEntity.fromDomain(stockPrice)).toDomain()

    override fun saveAll(stockPrices: List<StockPrice>): List<StockPrice> =
        jpaRepository.saveAll(stockPrices.map { StockPriceEntity.fromDomain(it) }).map { it.toDomain() }

    override fun existsByCodeAndDate(
        stockCode: String,
        date: LocalDate,
    ): Boolean = jpaRepository.existsByStockCodeAndTradeDate(stockCode, date)
}
