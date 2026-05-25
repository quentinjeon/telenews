package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.IntradayInterval
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface StockIntradayPriceJpaRepository : JpaRepository<StockIntradayPriceEntity, Long> {
    @Query(
        """
        SELECT p FROM StockIntradayPriceEntity p
        WHERE p.stockCode = :stockCode
          AND p.intervalType = :interval
          AND p.tradeTime BETWEEN :from AND :to
        ORDER BY p.tradeTime ASC
    """,
    )
    fun findByCodeAndIntervalAndTimeRange(
        @Param("stockCode") stockCode: String,
        @Param("interval") interval: IntradayInterval,
        @Param("from") from: LocalDateTime,
        @Param("to") to: LocalDateTime,
    ): List<StockIntradayPriceEntity>

    fun existsByStockCodeAndIntervalTypeAndTradeTime(
        stockCode: String,
        intervalType: IntradayInterval,
        tradeTime: LocalDateTime,
    ): Boolean

    fun findFirstByStockCodeAndIntervalTypeOrderByTradeTimeDesc(
        stockCode: String,
        intervalType: IntradayInterval,
    ): StockIntradayPriceEntity?
}
