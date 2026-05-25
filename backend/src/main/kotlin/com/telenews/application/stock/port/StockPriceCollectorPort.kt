package com.telenews.application.stock.port

import com.telenews.domain.stock.Market
import java.math.BigDecimal
import java.time.LocalDate

/**
 * 주가 수집 포트 (Clean Architecture 의존성 역전)
 * - Application 레이어가 정의, Infrastructure 레이어가 구현
 */
interface StockPriceCollectorPort {
    /**
     * 특정 종목의 일봉 OHLCV 데이터를 수집
     *
     * @param stockCode 종목코드 (예: "005930", "AAPL")
     * @param market    상장 시장
     * @param daysBack  수집 기간 (일 수)
     * @return 일봉 데이터 목록 (날짜 오름차순)
     */
    fun fetchPrices(
        stockCode: String,
        market: Market,
        daysBack: Int = 365,
    ): List<StockPriceData>

    data class StockPriceData(
        val tradeDate: LocalDate,
        val openPrice: Long,
        val highPrice: Long,
        val lowPrice: Long,
        val closePrice: Long,
        val volume: Long,
        val changePct: BigDecimal?,
    )
}
