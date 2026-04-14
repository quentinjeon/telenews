package com.telenews.infrastructure.persistence.agent

import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant

interface AgentSignalJpaRepository : JpaRepository<AgentSignalEntity, Long> {
    fun findByStockCodeOrderByGeneratedAtDesc(stockCode: String): List<AgentSignalEntity>
    fun findFirstByStockCodeAndAgentTypeOrderByGeneratedAtDesc(stockCode: String, agentType: String): AgentSignalEntity?
    fun findByStockCodeAndAgentTypeOrderByGeneratedAtDesc(stockCode: String, agentType: String): List<AgentSignalEntity>
    fun findByIsAccuracyCheckedFalseAndGeneratedAtBeforeOrderByGeneratedAtAsc(before: Instant): List<AgentSignalEntity>
    fun findByUserIdAndStockCodeOrderByGeneratedAtDesc(userId: Long, stockCode: String): List<AgentSignalEntity>
}

interface SignalFactorJpaRepository : JpaRepository<SignalFactorEntity, Long> {
    fun findBySignalId(signalId: Long): List<SignalFactorEntity>
    fun deleteBySignalId(signalId: Long)
}

interface SignalAccuracyCheckJpaRepository : JpaRepository<SignalAccuracyCheckEntity, Long> {
    fun findBySignalId(signalId: Long): List<SignalAccuracyCheckEntity>
    fun findByIsAccurateIsNullAndCheckType(checkType: String): List<SignalAccuracyCheckEntity>
    fun existsBySignalIdAndCheckType(signalId: Long, checkType: String): Boolean
}

interface TechnicalIndicatorJpaRepository : JpaRepository<TechnicalIndicatorEntity, Long> {
    fun findByStockCodeAndTradeDate(stockCode: String, tradeDate: java.time.LocalDate): TechnicalIndicatorEntity?
    fun findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(stockCode: String, from: java.time.LocalDate, to: java.time.LocalDate): List<TechnicalIndicatorEntity>
    fun findFirstByStockCodeOrderByTradeDateDesc(stockCode: String): TechnicalIndicatorEntity?
    fun existsByStockCodeAndTradeDate(stockCode: String, tradeDate: java.time.LocalDate): Boolean
}
