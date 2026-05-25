package com.telenews.domain.agent

import java.math.BigDecimal
import java.time.Instant

/**
 * 시그널 근거 요소 도메인 엔티티
 * - 각 에이전트가 시그널을 산출할 때 사용한 개별 판단 근거
 */
data class SignalFactor(
    val id: Long? = null,
    val signalId: Long? = null,
    // 근거 요소
    val factorType: FactorType,
    val factorName: String,
    val factorValue: BigDecimal? = null, // 정량 값 (예: RSI=72.5)
    val factorScore: BigDecimal, // 해당 요소의 시그널 기여 점수
    val description: String? = null,
    // 참조 리소스
    val relatedArticleId: Long? = null, // 관련 기사 ID (NewsAgent)
    val relatedIndicator: String? = null, // 관련 기술적 지표 (ChartAgent)
    val createdAt: Instant = Instant.now(),
) {
    companion object {
        fun createNewsFactor(
            factorName: String,
            factorScore: BigDecimal,
            description: String? = null,
            relatedArticleId: Long? = null,
            factorType: FactorType = FactorType.NEWS_SENTIMENT,
        ): SignalFactor =
            SignalFactor(
                factorType = factorType,
                factorName = factorName,
                factorScore = factorScore,
                description = description,
                relatedArticleId = relatedArticleId,
            )

        fun createChartFactor(
            factorName: String,
            factorValue: BigDecimal,
            factorScore: BigDecimal,
            description: String? = null,
            relatedIndicator: String? = null,
            factorType: FactorType = FactorType.RSI,
        ): SignalFactor =
            SignalFactor(
                factorType = factorType,
                factorName = factorName,
                factorValue = factorValue,
                factorScore = factorScore,
                description = description,
                relatedIndicator = relatedIndicator,
            )

        fun createPortfolioFactor(
            factorName: String,
            factorScore: BigDecimal,
            description: String? = null,
            factorType: FactorType = FactorType.POSITION_SIZE,
        ): SignalFactor =
            SignalFactor(
                factorType = factorType,
                factorName = factorName,
                factorScore = factorScore,
                description = description,
            )
    }
}
