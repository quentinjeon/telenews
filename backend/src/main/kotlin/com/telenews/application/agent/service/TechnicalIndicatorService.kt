package com.telenews.application.agent.service

import com.telenews.domain.agent.*
import com.telenews.domain.stock.StockPriceRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * 기술적 지표 계산 서비스
 * - openclaw-trade의 MarketAnalyzer 로직을 Kotlin으로 포팅
 * - RSI, MACD, 볼린저 밴드, 이동평균선 계산
 */
@Service
class TechnicalIndicatorService(
    private val stockPriceRepository: StockPriceRepository,
    private val indicatorRepository: TechnicalIndicatorRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 특정 종목의 기술적 지표 계산 및 캐싱
     */
    fun calculateAndSave(
        stockCode: String,
        tradeDate: LocalDate,
    ): TechnicalIndicator? {
        // 계산에 필요한 기간 데이터 로드 (최소 120+20=140일)
        val startDate = tradeDate.minusDays(200)
        val prices = stockPriceRepository.findByCodeAndDateRange(stockCode, startDate, tradeDate)

        if (prices.size < 20) {
            log.warn("지표 계산 불가: {} 주가 데이터 부족 ({}건)", stockCode, prices.size)
            return null
        }

        val closePrices = prices.map { it.closePrice }
        val targetIdx = closePrices.size - 1

        val indicator =
            TechnicalIndicator(
                stockCode = stockCode,
                tradeDate = tradeDate,
                rsi14 = calculateRsi(closePrices, 14),
                macdLine = calculateMacdLine(closePrices),
                macdSignal = calculateMacdSignal(closePrices),
                macdHistogram = calculateMacdHistogram(closePrices),
                bollingerUpper = calculateBollingerUpper(closePrices, 20),
                bollingerMiddle = calculateSma(closePrices, 20),
                bollingerLower = calculateBollingerLower(closePrices, 20),
                ma5 = calculateSma(closePrices, 5),
                ma20 = calculateSma(closePrices, 20),
                ma60 = if (closePrices.size >= 60) calculateSma(closePrices, 60) else null,
                ma120 = if (closePrices.size >= 120) calculateSma(closePrices, 120) else null,
                trendDirection = determineTrend(closePrices),
                maAlignment = determineMaAlignment(closePrices),
            )

        return indicatorRepository.save(indicator)
    }

    /**
     * RSI 계산 (Relative Strength Index)
     */
    fun calculateRsi(
        prices: List<Long>,
        period: Int = 14,
    ): BigDecimal? {
        if (prices.size < period + 1) return null

        val changes = (1 until prices.size).map { (prices[it] - prices[it - 1]).toDouble() }
        val recentChanges = changes.takeLast(period)

        val avgGain = recentChanges.filter { it > 0 }.average().let { if (it.isNaN()) 0.0 else it }
        val avgLoss =
            recentChanges
                .filter { it < 0 }
                .map { -it }
                .average()
                .let { if (it.isNaN()) 0.0 else it }

        if (avgLoss == 0.0) return BigDecimal("100.00")

        val rs = avgGain / avgLoss
        val rsi = 100.0 - (100.0 / (1.0 + rs))

        return BigDecimal(rsi).setScale(2, RoundingMode.HALF_UP)
    }

    /**
     * SMA 계산 (Simple Moving Average)
     */
    fun calculateSma(
        prices: List<Long>,
        period: Int,
    ): Long? {
        if (prices.size < period) return null
        return prices.takeLast(period).average().toLong()
    }

    /**
     * EMA 계산 (Exponential Moving Average)
     */
    private fun calculateEma(
        prices: List<Long>,
        period: Int,
    ): Double? {
        if (prices.size < period) return null
        val multiplier = 2.0 / (period + 1)
        var ema = prices.take(period).average()
        for (i in period until prices.size) {
            ema = (prices[i] - ema) * multiplier + ema
        }
        return ema
    }

    /**
     * MACD Line = EMA(12) - EMA(26)
     */
    fun calculateMacdLine(prices: List<Long>): BigDecimal? {
        val ema12 = calculateEma(prices, 12) ?: return null
        val ema26 = calculateEma(prices, 26) ?: return null
        return BigDecimal(ema12 - ema26).setScale(2, RoundingMode.HALF_UP)
    }

    /**
     * MACD Signal = EMA(9) of MACD Line
     */
    fun calculateMacdSignal(prices: List<Long>): BigDecimal? {
        if (prices.size < 35) return null // 26 + 9
        val macdValues = mutableListOf<Double>()
        for (i in 26..prices.size) {
            val subPrices = prices.subList(0, i)
            val ema12 = calculateEma(subPrices, 12) ?: continue
            val ema26 = calculateEma(subPrices, 26) ?: continue
            macdValues.add(ema12 - ema26)
        }
        if (macdValues.size < 9) return null
        val multiplier = 2.0 / 10.0
        var ema = macdValues.take(9).average()
        for (i in 9 until macdValues.size) {
            ema = (macdValues[i] - ema) * multiplier + ema
        }
        return BigDecimal(ema).setScale(2, RoundingMode.HALF_UP)
    }

    /**
     * MACD Histogram = MACD Line - MACD Signal
     */
    fun calculateMacdHistogram(prices: List<Long>): BigDecimal? {
        val macdLine = calculateMacdLine(prices) ?: return null
        val macdSignal = calculateMacdSignal(prices) ?: return null
        return (macdLine - macdSignal).setScale(2, RoundingMode.HALF_UP)
    }

    /**
     * 볼린저 밴드 상단
     */
    fun calculateBollingerUpper(
        prices: List<Long>,
        period: Int = 20,
    ): Long? {
        val sma = calculateSma(prices, period) ?: return null
        val stdDev = calculateStdDev(prices.takeLast(period))
        return sma + (stdDev * 2).toLong()
    }

    /**
     * 볼린저 밴드 하단
     */
    fun calculateBollingerLower(
        prices: List<Long>,
        period: Int = 20,
    ): Long? {
        val sma = calculateSma(prices, period) ?: return null
        val stdDev = calculateStdDev(prices.takeLast(period))
        return sma - (stdDev * 2).toLong()
    }

    private fun calculateStdDev(values: List<Long>): Double {
        val mean = values.average()
        val variance = values.map { (it - mean) * (it - mean) }.average()
        return kotlin.math.sqrt(variance)
    }

    /**
     * 추세 방향 판단
     */
    fun determineTrend(prices: List<Long>): TrendDirection? {
        if (prices.size < 20) return null
        val ma5 = calculateSma(prices, 5) ?: return null
        val ma20 = calculateSma(prices, 20) ?: return null
        val latest = prices.last()

        return when {
            latest > ma5 && ma5 > ma20 -> TrendDirection.UP
            latest < ma5 && ma5 < ma20 -> TrendDirection.DOWN
            else -> TrendDirection.SIDEWAYS
        }
    }

    /**
     * 이동평균 배열 판단
     */
    fun determineMaAlignment(prices: List<Long>): MaAlignment? {
        val ma5 = calculateSma(prices, 5) ?: return null
        val ma20 = calculateSma(prices, 20) ?: return null
        val ma60 = calculateSma(prices, 60)

        return when {
            ma60 != null && ma5 > ma20 && ma20 > ma60 -> MaAlignment.GOLDEN
            ma60 != null && ma5 < ma20 && ma20 < ma60 -> MaAlignment.DEATH
            else -> MaAlignment.MIXED
        }
    }
}
