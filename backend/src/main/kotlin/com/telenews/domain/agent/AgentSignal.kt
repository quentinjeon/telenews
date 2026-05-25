package com.telenews.domain.agent

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/**
 * 에이전트 시그널 도메인 엔티티 (핵심 테이블)
 * - 순수 Kotlin data class (JPA 의존 없음)
 * - 각 에이전트(NEWS/CHART/PORTFOLIO)의 개별 시그널 또는 AGGREGATED 합의 시그널
 */
data class AgentSignal(
    val id: Long? = null,
    val stockCode: String,
    val agentType: AgentType,
    // 시그널 결과
    val signalType: SignalType,
    val score: BigDecimal, // -100.0 ~ +100.0
    val confidence: BigDecimal, // 0.00 ~ 1.00
    // 근거 요약
    val rationale: String,
    // 메타데이터
    val sessionId: String? = null, // 멀티에이전트 토론 세션 UUID (Phase 8+)
    val userId: Long? = null, // PortfolioAgent 전용 사용자 ID
    val dataWindowStart: LocalDate? = null,
    val dataWindowEnd: LocalDate? = null,
    // 적중률 추적
    val isAccuracyChecked: Boolean = false,
    val generatedAt: Instant = Instant.now(),
    val expiresAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    // 연관 근거 요소 (조회 시 채워짐)
    val factors: List<SignalFactor> = emptyList(),
) {
    /**
     * 적중률 검증 완료 처리
     */
    fun markAccuracyChecked(): AgentSignal =
        copy(
            isAccuracyChecked = true,
            updatedAt = Instant.now(),
        )

    /**
     * 시그널 만료 여부
     */
    fun isExpired(): Boolean = expiresAt?.let { Instant.now().isAfter(it) } ?: false

    /**
     * 강력 매수/매도 여부
     */
    fun isStrongSignal(): Boolean = signalType == SignalType.STRONG_BUY || signalType == SignalType.STRONG_SELL

    /**
     * 확신도 기반 신뢰 수준
     */
    fun isHighConfidence(): Boolean = confidence >= BigDecimal("0.70")

    companion object {
        /**
         * 에이전트 시그널 생성 팩토리
         */
        fun create(
            stockCode: String,
            agentType: AgentType,
            score: BigDecimal,
            confidence: BigDecimal,
            rationale: String,
            userId: Long? = null,
            sessionId: String? = null,
            dataWindowStart: LocalDate? = null,
            dataWindowEnd: LocalDate? = null,
            factors: List<SignalFactor> = emptyList(),
        ): AgentSignal {
            val clampedScore = score.coerceIn(BigDecimal("-100"), BigDecimal("100"))
            val clampedConfidence = confidence.coerceIn(BigDecimal.ZERO, BigDecimal.ONE)
            return AgentSignal(
                stockCode = stockCode,
                agentType = agentType,
                signalType = SignalType.fromScore(clampedScore.toDouble()),
                score = clampedScore,
                confidence = clampedConfidence,
                rationale = rationale,
                userId = userId,
                sessionId = sessionId,
                dataWindowStart = dataWindowStart,
                dataWindowEnd = dataWindowEnd,
                factors = factors,
            )
        }

        /**
         * 합의 시그널 (Aggregated) 생성 팩토리
         */
        fun createAggregated(
            stockCode: String,
            score: BigDecimal,
            confidence: BigDecimal,
            rationale: String,
            userId: Long? = null,
            sessionId: String? = null,
            factors: List<SignalFactor> = emptyList(),
        ): AgentSignal =
            create(
                stockCode = stockCode,
                agentType = AgentType.AGGREGATED,
                score = score,
                confidence = confidence,
                rationale = rationale,
                userId = userId,
                sessionId = sessionId,
                factors = factors,
            )
    }
}
