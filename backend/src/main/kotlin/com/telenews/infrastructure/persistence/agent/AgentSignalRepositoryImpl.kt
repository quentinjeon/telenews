package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.AgentSignal
import com.telenews.domain.agent.AgentSignalRepository
import com.telenews.domain.agent.AgentType
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.temporal.ChronoUnit

@Component
class AgentSignalRepositoryImpl(
    private val jpaRepository: AgentSignalJpaRepository,
    private val factorJpaRepository: SignalFactorJpaRepository,
) : AgentSignalRepository {

    override fun findById(id: Long): AgentSignal? =
        jpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findByIdWithFactors(id: Long): AgentSignal? {
        val entity = jpaRepository.findById(id).orElse(null) ?: return null
        val factors = factorJpaRepository.findBySignalId(id).map { it.toDomain() }
        return entity.toDomain().copy(factors = factors)
    }

    override fun findLatestByStockCode(stockCode: String, limit: Int): List<AgentSignal> =
        jpaRepository.findByStockCodeOrderByGeneratedAtDesc(stockCode)
            .take(limit)
            .map { it.toDomain() }

    override fun findLatestByStockCodeAndAgent(stockCode: String, agentType: AgentType): AgentSignal? =
        jpaRepository.findFirstByStockCodeAndAgentTypeOrderByGeneratedAtDesc(stockCode, agentType.name)
            ?.toDomain()

    override fun findByStockCodeAndAgentType(stockCode: String, agentType: AgentType, limit: Int): List<AgentSignal> =
        jpaRepository.findByStockCodeAndAgentTypeOrderByGeneratedAtDesc(stockCode, agentType.name)
            .take(limit)
            .map { it.toDomain() }

    override fun findUncheckedForAccuracy(limit: Int): List<AgentSignal> =
        jpaRepository.findByIsAccuracyCheckedFalseAndGeneratedAtBeforeOrderByGeneratedAtAsc(
            Instant.now().minus(1, ChronoUnit.DAYS)
        ).take(limit).map { it.toDomain() }

    override fun save(signal: AgentSignal): AgentSignal {
        val saved = jpaRepository.save(AgentSignalEntity.fromDomain(signal))
        // factors 저장
        val savedId = saved.id
        if (signal.factors.isNotEmpty() && savedId != null) {
            val factorEntities = signal.factors.map { SignalFactorEntity.fromDomain(it, savedId) }
            factorJpaRepository.saveAll(factorEntities)
        }
        return saved.toDomain()
    }

    override fun saveAll(signals: List<AgentSignal>): List<AgentSignal> =
        signals.map { save(it) }
}
