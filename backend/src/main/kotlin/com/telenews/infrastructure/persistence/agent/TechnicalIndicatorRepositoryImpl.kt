package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.TechnicalIndicator
import com.telenews.domain.agent.TechnicalIndicatorRepository
import org.springframework.stereotype.Component
import java.time.LocalDate

@Component
class TechnicalIndicatorRepositoryImpl(
    private val jpaRepository: TechnicalIndicatorJpaRepository,
) : TechnicalIndicatorRepository {
    override fun findByStockCodeAndDate(
        stockCode: String,
        tradeDate: LocalDate,
    ): TechnicalIndicator? = jpaRepository.findByStockCodeAndTradeDate(stockCode, tradeDate)?.toDomain()

    override fun findByStockCodeAndDateRange(
        stockCode: String,
        from: LocalDate,
        to: LocalDate,
    ): List<TechnicalIndicator> =
        jpaRepository
            .findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(stockCode, from, to)
            .map { it.toDomain() }

    override fun findLatestByStockCode(stockCode: String): TechnicalIndicator? =
        jpaRepository.findFirstByStockCodeOrderByTradeDateDesc(stockCode)?.toDomain()

    override fun save(indicator: TechnicalIndicator): TechnicalIndicator =
        jpaRepository.save(TechnicalIndicatorEntity.fromDomain(indicator)).toDomain()

    override fun saveAll(indicators: List<TechnicalIndicator>): List<TechnicalIndicator> =
        jpaRepository
            .saveAll(indicators.map { TechnicalIndicatorEntity.fromDomain(it) })
            .map { it.toDomain() }

    override fun existsByStockCodeAndDate(
        stockCode: String,
        tradeDate: LocalDate,
    ): Boolean = jpaRepository.existsByStockCodeAndTradeDate(stockCode, tradeDate)
}
