package com.telenews.domain.agent

import java.time.LocalDate

/**
 * AgentSignal Repository 포트 (인터페이스)
 */
interface AgentSignalRepository {
    fun findById(id: Long): AgentSignal?

    fun findByIdWithFactors(id: Long): AgentSignal?

    fun findLatestByStockCode(
        stockCode: String,
        limit: Int = 10,
    ): List<AgentSignal>

    fun findLatestByStockCodeAndAgent(
        stockCode: String,
        agentType: AgentType,
    ): AgentSignal?

    fun findByStockCodeAndAgentType(
        stockCode: String,
        agentType: AgentType,
        limit: Int = 20,
    ): List<AgentSignal>

    fun findUncheckedForAccuracy(limit: Int = 100): List<AgentSignal>

    /**
     * 특정 날짜(generatedDate)에 발급된 시그널 중, 해당 horizon 으로 적중 평가가 되지 않은 시그널을 조회한다.
     * - DEV-BE-DOM-001: TrackSignalAccuracyUseCase 가 사용
     * - 기본 구현은 빈 리스트를 반환하며, 구체 SQL 쿼리는 DEV-BE-INF 슬롯에서 보강한다.
     */
    fun findSignalsForAccuracyCheck(
        generatedDate: LocalDate,
        horizon: CheckType,
        limit: Int = 200,
    ): List<AgentSignal> = emptyList()

    fun save(signal: AgentSignal): AgentSignal

    fun saveAll(signals: List<AgentSignal>): List<AgentSignal>
}
