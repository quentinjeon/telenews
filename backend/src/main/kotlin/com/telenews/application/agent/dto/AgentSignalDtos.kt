package com.telenews.application.agent.dto

import com.telenews.application.agent.usecase.AggregatedResult
import com.telenews.application.agent.usecase.ConsensusInfo
import com.telenews.application.agent.usecase.ConsensusLevel
import com.telenews.domain.agent.*
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

// === 요청 DTO ===

data class GenerateSignalRequest(
    val stockCode: String,
    val userId: Long? = null,
)

// === 응답 DTO ===

data class AgentSignalResponse(
    val id: Long,
    val stockCode: String,
    val agentType: String,
    val signalType: String,
    val signalDisplayName: String,
    val score: BigDecimal,
    val confidence: BigDecimal,
    val rationale: String,
    val dataWindowStart: LocalDate?,
    val dataWindowEnd: LocalDate?,
    val isExpired: Boolean,
    val factors: List<SignalFactorResponse>,
    val createdAt: Instant,
) {
    companion object {
        fun from(signal: AgentSignal, factors: List<SignalFactor> = emptyList()): AgentSignalResponse =
            AgentSignalResponse(
                id = signal.id!!,
                stockCode = signal.stockCode,
                agentType = signal.agentType.name,
                signalType = signal.signalType.name,
                signalDisplayName = signal.signalType.displayName,
                score = signal.score,
                confidence = signal.confidence,
                rationale = signal.rationale,
                dataWindowStart = signal.dataWindowStart,
                dataWindowEnd = signal.dataWindowEnd,
                isExpired = signal.isExpired(),
                factors = factors.map { SignalFactorResponse.from(it) },
                createdAt = signal.createdAt,
            )
    }
}

data class SignalFactorResponse(
    val id: Long?,
    val factorType: String,
    val factorName: String,
    val factorValue: BigDecimal?,
    val factorScore: BigDecimal,
    val description: String?,
    val relatedArticleId: Long?,
    val relatedIndicator: String?,
) {
    companion object {
        fun from(factor: SignalFactor): SignalFactorResponse =
            SignalFactorResponse(
                id = factor.id,
                factorType = factor.factorType.name,
                factorName = factor.factorName,
                factorValue = factor.factorValue,
                factorScore = factor.factorScore,
                description = factor.description,
                relatedArticleId = factor.relatedArticleId,
                relatedIndicator = factor.relatedIndicator,
            )
    }
}

data class AggregatedSignalResponse(
    val aggregatedSignal: AgentSignalResponse,
    val newsSignal: AgentSignalResponse?,
    val chartSignal: AgentSignalResponse?,
    val portfolioSignal: AgentSignalResponse?,
    val consensus: ConsensusResponse,
) {
    companion object {
        fun from(result: AggregatedResult): AggregatedSignalResponse =
            AggregatedSignalResponse(
                aggregatedSignal = AgentSignalResponse.from(result.aggregatedSignal),
                newsSignal = result.newsSignal?.let { AgentSignalResponse.from(it, it.factors) },
                chartSignal = result.chartSignal?.let { AgentSignalResponse.from(it, it.factors) },
                portfolioSignal = result.portfolioSignal?.let { AgentSignalResponse.from(it, it.factors) },
                consensus = ConsensusResponse.from(result.consensus),
            )
    }
}

data class ConsensusResponse(
    val level: String,
    val confidenceBonus: BigDecimal,
    val description: String,
) {
    companion object {
        fun from(info: ConsensusInfo): ConsensusResponse =
            ConsensusResponse(
                level = info.level.name,
                confidenceBonus = info.confidenceBonus,
                description = info.description,
            )
    }
}

data class TechnicalIndicatorResponse(
    val stockCode: String,
    val tradeDate: LocalDate,
    val rsi14: BigDecimal?,
    val macdLine: BigDecimal?,
    val macdSignal: BigDecimal?,
    val macdHistogram: BigDecimal?,
    val bollingerUpper: Long?,
    val bollingerMiddle: Long?,
    val bollingerLower: Long?,
    val ma5: Long?,
    val ma20: Long?,
    val ma60: Long?,
    val ma120: Long?,
    val trendDirection: String?,
    val maAlignment: String?,
) {
    companion object {
        fun from(indicator: TechnicalIndicator): TechnicalIndicatorResponse =
            TechnicalIndicatorResponse(
                stockCode = indicator.stockCode,
                tradeDate = indicator.tradeDate,
                rsi14 = indicator.rsi14,
                macdLine = indicator.macdLine,
                macdSignal = indicator.macdSignal,
                macdHistogram = indicator.macdHistogram,
                bollingerUpper = indicator.bollingerUpper,
                bollingerMiddle = indicator.bollingerMiddle,
                bollingerLower = indicator.bollingerLower,
                ma5 = indicator.ma5,
                ma20 = indicator.ma20,
                ma60 = indicator.ma60,
                ma120 = indicator.ma120,
                trendDirection = indicator.trendDirection?.name,
                maAlignment = indicator.maAlignment?.name,
            )
    }
}

// === 시그널 정확도 ===

data class SignalAccuracyResponse(
    val signalId: Long,
    val checkType: String,
    val signalPrice: Long,
    val checkPrice: Long?,
    val priceChangePct: BigDecimal?,
    val isAccurate: Boolean?,
    val checkedAt: Instant?,
) {
    companion object {
        fun from(check: SignalAccuracyCheck): SignalAccuracyResponse =
            SignalAccuracyResponse(
                signalId = check.signalId,
                checkType = check.checkType.name,
                signalPrice = check.signalPrice,
                checkPrice = check.checkPrice,
                priceChangePct = check.priceChangePct,
                isAccurate = check.isAccurate,
                checkedAt = check.checkedAt,
            )
    }
}
