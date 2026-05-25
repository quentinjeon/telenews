package com.telenews.application.agent.usecase

import com.telenews.application.agent.service.TechnicalIndicatorService
import com.telenews.domain.agent.*
import com.telenews.domain.common.DomainException
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.stock.StockRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

/**
 * 차트 에이전트 UseCase
 * - 기술적 지표(RSI, MACD, 볼린저, 이동평균)를 분석하여 시그널 생성
 * - 입력: stock_prices, technical_indicators
 * - 출력: AgentSignal (CHART_AGENT)
 */
@Service
@Transactional(readOnly = true)
class ChartAgentUseCase(
    private val stockRepository: StockRepository,
    private val stockPriceRepository: StockPriceRepository,
    private val indicatorService: TechnicalIndicatorService,
    private val indicatorRepository: TechnicalIndicatorRepository,
    private val signalRepository: AgentSignalRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 차트 기반 시그널 생성
     */
    @Transactional
    fun generateSignal(stockCode: String): AgentSignal {
        log.info("ChartAgent 시그널 생성: code={}", stockCode)

        val stock =
            stockRepository.findByCode(stockCode)
                ?: throw DomainException.StockNotFound(stockCode)

        // 기술적 지표 계산/캐시 로드
        val tradeDate = LocalDate.now()
        val indicator =
            indicatorRepository.findByStockCodeAndDate(stockCode, tradeDate)
                ?: indicatorService.calculateAndSave(stockCode, tradeDate)
                ?: return createNeutralSignal(stockCode, "기술적 지표 계산 불가 (데이터 부족)")

        // 현재 주가
        val latestPrice =
            stockPriceRepository
                .findByCodeAndDateRange(
                    stockCode,
                    tradeDate.minusDays(5),
                    tradeDate,
                ).lastOrNull()

        if (latestPrice == null) {
            return createNeutralSignal(stockCode, "최근 주가 데이터 없음")
        }

        val factors = mutableListOf<SignalFactor>()
        var totalScore = BigDecimal.ZERO

        // 1. RSI 분석 (가중치 25%)
        indicator.rsi14?.let { rsi ->
            val rsiScore = analyzeRsi(rsi)
            totalScore = totalScore.add(rsiScore.multiply(BigDecimal("0.25")))
            factors.add(
                SignalFactor.createChartFactor(
                    factorName = "RSI(14) = $rsi",
                    factorValue = rsi,
                    factorScore = rsiScore,
                    description = describeRsi(rsi),
                    relatedIndicator = "RSI_14",
                    factorType = FactorType.RSI,
                ),
            )
        }

        // 2. MACD 분석 (가중치 25%)
        if (indicator.macdLine != null && indicator.macdSignal != null) {
            val macdScore = analyzeMacd(indicator)
            totalScore = totalScore.add(macdScore.multiply(BigDecimal("0.25")))
            factors.add(
                SignalFactor.createChartFactor(
                    factorName = "MACD Line=${indicator.macdLine} Signal=${indicator.macdSignal}",
                    factorValue = indicator.macdHistogram ?: BigDecimal.ZERO,
                    factorScore = macdScore,
                    description = describeMacd(indicator),
                    relatedIndicator = "MACD",
                    factorType = FactorType.MACD,
                ),
            )
        }

        // 3. 볼린저 밴드 분석 (가중치 20%)
        if (indicator.bollingerUpper != null && indicator.bollingerLower != null) {
            val bbScore = analyzeBollinger(indicator, latestPrice.closePrice)
            totalScore = totalScore.add(bbScore.multiply(BigDecimal("0.20")))
            factors.add(
                SignalFactor.createChartFactor(
                    factorName = "BB [${indicator.bollingerLower}~${indicator.bollingerUpper}]",
                    factorValue = BigDecimal(latestPrice.closePrice),
                    factorScore = bbScore,
                    description = describeBollinger(indicator, latestPrice.closePrice),
                    relatedIndicator = "BOLLINGER",
                    factorType = FactorType.BOLLINGER,
                ),
            )
        }

        // 4. 이동평균 + 추세 분석 (가중치 20%)
        val maScore = analyzeMovingAverage(indicator, latestPrice.closePrice)
        totalScore = totalScore.add(maScore.multiply(BigDecimal("0.20")))
        factors.add(
            SignalFactor.createChartFactor(
                factorName = "MA 배열: ${indicator.maAlignment?.name ?: "N/A"}",
                factorValue = BigDecimal(latestPrice.closePrice),
                factorScore = maScore,
                description = describeMovingAverage(indicator),
                relatedIndicator = "MA",
                factorType = FactorType.MOVING_AVERAGE,
            ),
        )

        // 5. 거래량 분석 (가중치 10%)
        val volumeScore = analyzeVolume(stockCode, tradeDate)
        totalScore = totalScore.add(volumeScore.multiply(BigDecimal("0.10")))
        factors.add(
            SignalFactor.createChartFactor(
                factorName = "거래량 분석",
                factorValue = volumeScore,
                factorScore = volumeScore,
                description = "거래량 변화 분석",
                relatedIndicator = "VOLUME",
                factorType = FactorType.VOLUME_ANALYSIS,
            ),
        )

        val confidence = calculateChartConfidence(indicator)
        val rationale = buildChartRationale(indicator, latestPrice.closePrice, totalScore)

        val signal =
            AgentSignal.create(
                stockCode = stockCode,
                agentType = AgentType.CHART_AGENT,
                score = totalScore,
                confidence = confidence,
                rationale = rationale,
                dataWindowStart = tradeDate.minusDays(120),
                dataWindowEnd = tradeDate,
                factors = factors,
            )

        return signalRepository.save(signal)
    }

    // === RSI 분석 ===
    private fun analyzeRsi(rsi: BigDecimal): BigDecimal =
        when {
            rsi > BigDecimal("80") -> BigDecimal("-40") // 극심 과매수 → 매도
            rsi > BigDecimal("70") -> BigDecimal("-25") // 과매수
            rsi < BigDecimal("20") -> BigDecimal("40") // 극심 과매도 → 매수
            rsi < BigDecimal("30") -> BigDecimal("25") // 과매도
            rsi in BigDecimal("45")..BigDecimal("55") -> BigDecimal.ZERO // 중립
            rsi > BigDecimal("55") -> BigDecimal("-10") // 약 과매수
            else -> BigDecimal("10") // 약 과매도
        }

    private fun describeRsi(rsi: BigDecimal): String =
        when {
            rsi > BigDecimal("70") -> "RSI $rsi: 과매수 구간, 조정 가능성"
            rsi < BigDecimal("30") -> "RSI $rsi: 과매도 구간, 반등 가능성"
            else -> "RSI $rsi: 중립 구간"
        }

    // === MACD 분석 ===
    private fun analyzeMacd(indicator: TechnicalIndicator): BigDecimal {
        val histogram = indicator.macdHistogram ?: return BigDecimal.ZERO
        return when {
            histogram > BigDecimal("100") -> BigDecimal("35")
            histogram > BigDecimal.ZERO -> BigDecimal("20")
            histogram < BigDecimal("-100") -> BigDecimal("-35")
            histogram < BigDecimal.ZERO -> BigDecimal("-20")
            else -> BigDecimal.ZERO
        }
    }

    private fun describeMacd(indicator: TechnicalIndicator): String {
        val histogram = indicator.macdHistogram ?: return "MACD 데이터 부족"
        return when {
            histogram > BigDecimal.ZERO -> "MACD 골든크로스, 상승 모멘텀 (히스토그램: $histogram)"
            histogram < BigDecimal.ZERO -> "MACD 데드크로스, 하락 모멘텀 (히스토그램: $histogram)"
            else -> "MACD 중립"
        }
    }

    // === 볼린저 밴드 분석 ===
    private fun analyzeBollinger(
        indicator: TechnicalIndicator,
        currentPrice: Long,
    ): BigDecimal {
        val upper = indicator.bollingerUpper ?: return BigDecimal.ZERO
        val lower = indicator.bollingerLower ?: return BigDecimal.ZERO
        val middle = indicator.bollingerMiddle ?: return BigDecimal.ZERO

        return when {
            currentPrice > upper -> BigDecimal("-30") // 상단 돌파 → 매도
            currentPrice < lower -> BigDecimal("30") // 하단 이탈 → 매수
            currentPrice > middle -> BigDecimal("5") // 중간 이상 → 약 매수
            else -> BigDecimal("-5") // 중간 이하 → 약 매도
        }
    }

    private fun describeBollinger(
        indicator: TechnicalIndicator,
        currentPrice: Long,
    ): String {
        val upper = indicator.bollingerUpper ?: return "볼린저 데이터 부족"
        val lower = indicator.bollingerLower ?: return "볼린저 데이터 부족"
        return "현재가 $currentPrice (볼린저 [$lower ~ $upper])"
    }

    // === 이동평균 분석 ===
    private fun analyzeMovingAverage(
        indicator: TechnicalIndicator,
        currentPrice: Long,
    ): BigDecimal {
        val alignment = indicator.maAlignment ?: return BigDecimal.ZERO
        val trend = indicator.trendDirection ?: return BigDecimal.ZERO

        return when {
            alignment == MaAlignment.GOLDEN && trend == TrendDirection.UP -> BigDecimal("35")
            alignment == MaAlignment.DEATH && trend == TrendDirection.DOWN -> BigDecimal("-35")
            alignment == MaAlignment.GOLDEN -> BigDecimal("15")
            alignment == MaAlignment.DEATH -> BigDecimal("-15")
            else -> BigDecimal.ZERO
        }
    }

    private fun describeMovingAverage(indicator: TechnicalIndicator): String {
        val trend = indicator.trendDirection?.name ?: "N/A"
        val alignment = indicator.maAlignment?.name ?: "N/A"
        return "추세: $trend, MA 배열: $alignment"
    }

    // === 거래량 분석 ===
    private fun analyzeVolume(
        stockCode: String,
        tradeDate: LocalDate,
    ): BigDecimal {
        val recentPrices =
            stockPriceRepository.findByCodeAndDateRange(
                stockCode,
                tradeDate.minusDays(20),
                tradeDate,
            )
        if (recentPrices.size < 5) return BigDecimal.ZERO

        val avgVolume = recentPrices.dropLast(1).map { it.volume }.average()
        val latestVolume = recentPrices.last().volume

        if (avgVolume == 0.0) return BigDecimal.ZERO

        val volumeRatio = latestVolume / avgVolume
        return when {
            volumeRatio > 3.0 -> BigDecimal("20") // 급등 거래량
            volumeRatio > 1.5 -> BigDecimal("10") // 높은 거래량
            volumeRatio < 0.5 -> BigDecimal("-10") // 저조한 거래량
            else -> BigDecimal.ZERO
        }
    }

    // === 신뢰도 계산 ===
    private fun calculateChartConfidence(indicator: TechnicalIndicator): BigDecimal {
        var conf = 0.3 // 기본
        if (indicator.rsi14 != null) conf += 0.15
        if (indicator.macdLine != null) conf += 0.15
        if (indicator.bollingerUpper != null) conf += 0.1
        if (indicator.ma60 != null) conf += 0.1
        if (indicator.ma120 != null) conf += 0.1
        return BigDecimal(minOf(conf, 1.0)).setScale(2, RoundingMode.HALF_UP)
    }

    // === 종합 근거 ===
    private fun buildChartRationale(
        indicator: TechnicalIndicator,
        currentPrice: Long,
        score: BigDecimal,
    ): String {
        val signalLabel = SignalType.fromScore(score.toDouble()).displayName
        return buildString {
            append("[$signalLabel] ")
            indicator.rsi14?.let { append("RSI=$it ") }
            indicator.macdHistogram?.let {
                if (it > BigDecimal.ZERO) append("MACD↑ ") else append("MACD↓ ")
            }
            indicator.trendDirection?.let { append("추세=${it.name} ") }
            indicator.maAlignment?.let { append("MA=${it.name} ") }
            append("현재가=$currentPrice")
        }
    }

    private fun createNeutralSignal(
        stockCode: String,
        reason: String,
    ): AgentSignal =
        AgentSignal
            .create(
                stockCode = stockCode,
                agentType = AgentType.CHART_AGENT,
                score = BigDecimal.ZERO,
                confidence = BigDecimal("0.10"),
                rationale = "[관망] $reason",
            ).let { signalRepository.save(it) }
}
