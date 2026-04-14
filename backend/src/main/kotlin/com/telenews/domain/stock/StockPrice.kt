package com.telenews.domain.stock

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/**
 * 종목 주가 도메인 엔티티 (일봉 OHLCV)
 * - 캔들 차트 렌더링용 데이터
 */
data class StockPrice(
    val id: Long? = null,
    val stockCode: String,
    val tradeDate: LocalDate,
    val openPrice: Long,
    val highPrice: Long,
    val lowPrice: Long,
    val closePrice: Long,
    val volume: Long,
    val changePct: BigDecimal?,
    val marketCap: Long?,
    val market: String,
    val source: String,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)
