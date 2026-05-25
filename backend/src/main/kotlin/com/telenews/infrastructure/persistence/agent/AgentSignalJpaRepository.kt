package com.telenews.infrastructure.persistence.agent

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface AgentSignalJpaRepository : JpaRepository<AgentSignalEntity, Long> {
    fun findByStockCodeOrderByGeneratedAtDesc(stockCode: String): List<AgentSignalEntity>

    fun findFirstByStockCodeAndAgentTypeOrderByGeneratedAtDesc(
        stockCode: String,
        agentType: String,
    ): AgentSignalEntity?

    fun findByStockCodeAndAgentTypeOrderByGeneratedAtDesc(
        stockCode: String,
        agentType: String,
    ): List<AgentSignalEntity>

    fun findByIsAccuracyCheckedFalseAndGeneratedAtBeforeOrderByGeneratedAtAsc(before: Instant): List<AgentSignalEntity>

    fun findByUserIdAndStockCodeOrderByGeneratedAtDesc(
        userId: Long,
        stockCode: String,
    ): List<AgentSignalEntity>

    /**
     * 적중률 평가 대상 시그널 조회 — DEV-BE-INF-005
     * - generatedAt 가 [startInclusive, endExclusive) 범위에 속하는 시그널만
     * - 동일 (signalId, checkType) 으로 이미 평가된 행이 있으면 제외
     * - generatedAt ASC 정렬
     *
     * 호출부 [AgentSignalRepositoryImpl.findSignalsForAccuracyCheck] 가
     * KST 기준 LocalDate → start/end Instant 로 변환하여 전달한다.
     */
    @Query(
        """
        SELECT s FROM AgentSignalEntity s
        WHERE s.generatedAt >= :startInclusive
          AND s.generatedAt < :endExclusive
          AND s.id NOT IN (
            SELECT c.signalId FROM SignalAccuracyCheckEntity c
            WHERE c.checkType = :checkType
          )
        ORDER BY s.generatedAt ASC
        """,
    )
    fun findUnevaluatedByGeneratedRange(
        @Param("startInclusive") startInclusive: Instant,
        @Param("endExclusive") endExclusive: Instant,
        @Param("checkType") checkType: String,
        pageable: Pageable,
    ): List<AgentSignalEntity>
}

interface SignalFactorJpaRepository : JpaRepository<SignalFactorEntity, Long> {
    fun findBySignalId(signalId: Long): List<SignalFactorEntity>

    fun deleteBySignalId(signalId: Long)
}

interface SignalAccuracyCheckJpaRepository : JpaRepository<SignalAccuracyCheckEntity, Long> {
    fun findBySignalId(signalId: Long): List<SignalAccuracyCheckEntity>

    fun findByIsAccurateIsNullAndCheckType(checkType: String): List<SignalAccuracyCheckEntity>

    fun existsBySignalIdAndCheckType(
        signalId: Long,
        checkType: String,
    ): Boolean
}

interface TechnicalIndicatorJpaRepository : JpaRepository<TechnicalIndicatorEntity, Long> {
    fun findByStockCodeAndTradeDate(
        stockCode: String,
        tradeDate: java.time.LocalDate,
    ): TechnicalIndicatorEntity?

    fun findByStockCodeAndTradeDateBetweenOrderByTradeDateAsc(
        stockCode: String,
        from: java.time.LocalDate,
        to: java.time.LocalDate,
    ): List<TechnicalIndicatorEntity>

    fun findFirstByStockCodeOrderByTradeDateDesc(stockCode: String): TechnicalIndicatorEntity?

    fun existsByStockCodeAndTradeDate(
        stockCode: String,
        tradeDate: java.time.LocalDate,
    ): Boolean
}
