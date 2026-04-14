package com.telenews.domain.agent

/**
 * AgentSignal Repository 포트 (인터페이스)
 */
interface AgentSignalRepository {
    fun findById(id: Long): AgentSignal?
    fun findByIdWithFactors(id: Long): AgentSignal?
    fun findLatestByStockCode(stockCode: String, limit: Int = 10): List<AgentSignal>
    fun findLatestByStockCodeAndAgent(stockCode: String, agentType: AgentType): AgentSignal?
    fun findByStockCodeAndAgentType(stockCode: String, agentType: AgentType, limit: Int = 20): List<AgentSignal>
    fun findUncheckedForAccuracy(limit: Int = 100): List<AgentSignal>
    fun save(signal: AgentSignal): AgentSignal
    fun saveAll(signals: List<AgentSignal>): List<AgentSignal>
}
