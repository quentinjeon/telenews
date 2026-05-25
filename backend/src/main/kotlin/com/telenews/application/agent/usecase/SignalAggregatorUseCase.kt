package com.telenews.application.agent.usecase

import com.telenews.domain.agent.*
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * 시그널 통합기 UseCase
 * - 3개 에이전트(News, Chart, Portfolio)의 시그널을 가중 평균으로 합산
 * - AGGREGATED 시그널 생성
 * - Phase 8+에서 멀티에이전트 토론 기반으로 확장
 *
 * 가중치:
 *   NewsAgent     = 0.35 (뉴스/공시/리서치)
 *   ChartAgent    = 0.40 (기술적 지표)
 *   PortfolioAgent = 0.25 (포트폴리오 리스크)
 */
@Service
@Transactional
class SignalAggregatorUseCase(
    private val newsAgent: NewsAgentUseCase,
    private val chartAgent: ChartAgentUseCase,
    private val portfolioAgent: PortfolioAgentUseCase,
    private val signalRepository: AgentSignalRepository,
    private val factorRepository: SignalFactorRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        val NEWS_WEIGHT = BigDecimal("0.35")
        val CHART_WEIGHT = BigDecimal("0.40")
        val PORTFOLIO_WEIGHT = BigDecimal("0.25")
    }

    /**
     * 종합 시그널 생성
     * 1) 3개 에이전트 시그널 수집
     * 2) 가중 평균 합산
     * 3) AGGREGATED 시그널 저장
     */
    fun generateAggregatedSignal(
        userId: Long,
        stockCode: String,
    ): AggregatedResult {
        log.info("시그널 통합 시작: userId={}, code={}", userId, stockCode)

        // 1. 각 에이전트 시그널 생성
        val newsSignal =
            runCatching { newsAgent.generateSignal(stockCode) }
                .onFailure { log.warn("NewsAgent 실패: {}", it.message) }
                .getOrNull()

        val chartSignal =
            runCatching { chartAgent.generateSignal(stockCode) }
                .onFailure { log.warn("ChartAgent 실패: {}", it.message) }
                .getOrNull()

        val portfolioSignal =
            runCatching { portfolioAgent.generateSignal(userId, stockCode) }
                .onFailure { log.warn("PortfolioAgent 실패: {}", it.message) }
                .getOrNull()

        // 시그널 + 팩터 저장
        val savedSignals = mutableListOf<AgentSignal>()
        listOfNotNull(newsSignal, chartSignal, portfolioSignal).forEach { signal ->
            val saved = signalRepository.save(signal)
            if (signal.factors.isNotEmpty()) {
                val factorsWithId = signal.factors.map { it.copy(signalId = saved.id) }
                factorRepository.saveAll(factorsWithId)
            }
            savedSignals.add(saved)
        }

        // 2. 가중 평균 합산
        var aggregatedScore = BigDecimal.ZERO
        var aggregatedConfidence = BigDecimal.ZERO
        var totalWeight = BigDecimal.ZERO

        newsSignal?.let {
            aggregatedScore = aggregatedScore.add(it.score.multiply(NEWS_WEIGHT))
            aggregatedConfidence = aggregatedConfidence.add(it.confidence.multiply(NEWS_WEIGHT))
            totalWeight = totalWeight.add(NEWS_WEIGHT)
        }
        chartSignal?.let {
            aggregatedScore = aggregatedScore.add(it.score.multiply(CHART_WEIGHT))
            aggregatedConfidence = aggregatedConfidence.add(it.confidence.multiply(CHART_WEIGHT))
            totalWeight = totalWeight.add(CHART_WEIGHT)
        }
        portfolioSignal?.let {
            aggregatedScore = aggregatedScore.add(it.score.multiply(PORTFOLIO_WEIGHT))
            aggregatedConfidence = aggregatedConfidence.add(it.confidence.multiply(PORTFOLIO_WEIGHT))
            totalWeight = totalWeight.add(PORTFOLIO_WEIGHT)
        }

        // 가중치 정규화 — Σ(score_i × weight_i) / Σ(weight_i)
        // 일부 에이전트가 데이터 부족으로 빠지면(Σweight < 1) 부분합 가중 평균이 정확한 정답.
        // (이전 코드는 .multiply(totalWeight) 가 나누고 다시 곱해 nothing-op 였고,
        //  ±100 범위를 보장하지 못했다. DEV-STAB-PHASE4-001 / PRD §4.3 참조)
        if (totalWeight > BigDecimal.ZERO) {
            aggregatedScore = aggregatedScore.divide(totalWeight, 2, RoundingMode.HALF_UP)
            aggregatedConfidence = aggregatedConfidence.divide(totalWeight, 2, RoundingMode.HALF_UP)
        }

        // 에이전트 일치도 보너스/페널티
        val consensus = calculateConsensus(newsSignal, chartSignal, portfolioSignal)
        aggregatedConfidence =
            aggregatedConfidence
                .add(consensus.confidenceBonus)
                .coerceIn(BigDecimal("0.05"), BigDecimal.ONE)

        // 3. AGGREGATED 시그널 생성 + 저장
        val rationale =
            buildAggregatedRationale(
                newsSignal,
                chartSignal,
                portfolioSignal,
                aggregatedScore,
                consensus,
            )

        val aggregatedSignal =
            AgentSignal.createAggregated(
                stockCode = stockCode,
                score = aggregatedScore,
                confidence = aggregatedConfidence,
                rationale = rationale,
                userId = userId,
            )

        val savedAggregated = signalRepository.save(aggregatedSignal)

        log.info(
            "시그널 통합 완료: code={}, signal={}, score={}, confidence={}",
            stockCode,
            savedAggregated.signalType,
            aggregatedScore,
            aggregatedConfidence,
        )

        return AggregatedResult(
            aggregatedSignal = savedAggregated,
            newsSignal = newsSignal,
            chartSignal = chartSignal,
            portfolioSignal = portfolioSignal,
            consensus = consensus,
        )
    }

    /**
     * 에이전트 합의도 계산
     */
    private fun calculateConsensus(
        news: AgentSignal?,
        chart: AgentSignal?,
        portfolio: AgentSignal?,
    ): ConsensusInfo {
        val signals = listOfNotNull(news, chart, portfolio)
        if (signals.size < 2) {
            return ConsensusInfo(
                level = ConsensusLevel.INSUFFICIENT,
                confidenceBonus = BigDecimal("-0.10"),
                description = "에이전트 데이터 부족 (${signals.size}/3 참여)",
            )
        }

        val buySignals = signals.count { it.signalType.isBuySignal() }
        val sellSignals = signals.count { it.signalType.isSellSignal() }

        return when {
            buySignals == signals.size || sellSignals == signals.size ->
                ConsensusInfo(
                    level = ConsensusLevel.FULL,
                    confidenceBonus = BigDecimal("0.15"),
                    description = "전체 에이전트 일치",
                )
            buySignals >= 2 || sellSignals >= 2 ->
                ConsensusInfo(
                    level = ConsensusLevel.MAJORITY,
                    confidenceBonus = BigDecimal("0.05"),
                    description = "다수 에이전트 일치 (${maxOf(buySignals, sellSignals)}/${signals.size})",
                )
            else ->
                ConsensusInfo(
                    level = ConsensusLevel.DIVIDED,
                    confidenceBonus = BigDecimal("-0.05"),
                    description = "에이전트 의견 분산",
                )
        }
    }

    private fun buildAggregatedRationale(
        news: AgentSignal?,
        chart: AgentSignal?,
        portfolio: AgentSignal?,
        score: BigDecimal,
        consensus: ConsensusInfo,
    ): String {
        val signalLabel = SignalType.fromScore(score.toDouble()).displayName
        return buildString {
            append("[$signalLabel] ")
            append("합의: ${consensus.description}. ")
            news?.let { append("뉴스(${it.signalType.displayName}), ") }
            chart?.let { append("차트(${it.signalType.displayName}), ") }
            portfolio?.let { append("포트폴리오(${it.signalType.displayName})") }
        }.trimEnd(',', ' ')
    }
}

// === 결과 DTO ===

data class AggregatedResult(
    val aggregatedSignal: AgentSignal,
    val newsSignal: AgentSignal?,
    val chartSignal: AgentSignal?,
    val portfolioSignal: AgentSignal?,
    val consensus: ConsensusInfo,
)

data class ConsensusInfo(
    val level: ConsensusLevel,
    val confidenceBonus: BigDecimal,
    val description: String,
)

enum class ConsensusLevel {
    FULL, // 전원 일치
    MAJORITY, // 과반 일치
    DIVIDED, // 의견 분산
    INSUFFICIENT, // 데이터 부족
}
