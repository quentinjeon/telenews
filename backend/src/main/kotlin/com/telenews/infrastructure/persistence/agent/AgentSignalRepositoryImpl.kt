package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.AgentSignal
import com.telenews.domain.agent.AgentSignalRepository
import com.telenews.domain.agent.AgentType
import com.telenews.domain.agent.CheckType
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Component
class AgentSignalRepositoryImpl(
    private val jpaRepository: AgentSignalJpaRepository,
    private val factorJpaRepository: SignalFactorJpaRepository,
) : AgentSignalRepository {
    override fun findById(id: Long): AgentSignal? = jpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findByIdWithFactors(id: Long): AgentSignal? {
        val entity = jpaRepository.findById(id).orElse(null) ?: return null
        val factors = factorJpaRepository.findBySignalId(id).map { it.toDomain() }
        return entity.toDomain().copy(factors = factors)
    }

    override fun findLatestByStockCode(
        stockCode: String,
        limit: Int,
    ): List<AgentSignal> =
        jpaRepository
            .findByStockCodeOrderByGeneratedAtDesc(stockCode)
            .take(limit)
            .map { it.toDomain() }

    override fun findLatestByStockCodeAndAgent(
        stockCode: String,
        agentType: AgentType,
    ): AgentSignal? =
        jpaRepository
            .findFirstByStockCodeAndAgentTypeOrderByGeneratedAtDesc(stockCode, agentType.name)
            ?.toDomain()

    override fun findByStockCodeAndAgentType(
        stockCode: String,
        agentType: AgentType,
        limit: Int,
    ): List<AgentSignal> =
        jpaRepository
            .findByStockCodeAndAgentTypeOrderByGeneratedAtDesc(stockCode, agentType.name)
            .take(limit)
            .map { it.toDomain() }

    override fun findUncheckedForAccuracy(limit: Int): List<AgentSignal> =
        jpaRepository
            .findByIsAccuracyCheckedFalseAndGeneratedAtBeforeOrderByGeneratedAtAsc(
                Instant.now().minus(1, ChronoUnit.DAYS),
            ).take(limit)
            .map { it.toDomain() }

    /**
     * 적중률 평가 대상 시그널 조회 (DEV-BE-INF-005)
     * - generatedDate 는 KST(Asia/Seoul) 기준 — 해당 일자의 00:00 ~ 익일 00:00 범위로 변환
     * - 동일 horizon 으로 이미 평가된 시그널 제외
     * - generatedAt ASC 정렬 + limit 적용
     */
    override fun findSignalsForAccuracyCheck(
        generatedDate: LocalDate,
        horizon: CheckType,
        limit: Int,
    ): List<AgentSignal> {
        val startInclusive = generatedDate.atStartOfDay(KOREA_ZONE).toInstant()
        val endExclusive = generatedDate.plusDays(1).atStartOfDay(KOREA_ZONE).toInstant()
        val safeLimit = limit.coerceIn(1, MAX_LIMIT)
        return jpaRepository
            .findUnevaluatedByGeneratedRange(
                startInclusive = startInclusive,
                endExclusive = endExclusive,
                checkType = horizon.name,
                pageable = PageRequest.of(0, safeLimit),
            ).map { it.toDomain() }
    }

    override fun save(signal: AgentSignal): AgentSignal {
        val saved = jpaRepository.save(AgentSignalEntity.fromDomain(signal))
        val savedId = saved.id
        if (signal.factors.isNotEmpty() && savedId != null) {
            val factorEntities = signal.factors.map { SignalFactorEntity.fromDomain(it, savedId) }
            factorJpaRepository.saveAll(factorEntities)
        }
        return saved.toDomain()
    }

    override fun saveAll(signals: List<AgentSignal>): List<AgentSignal> = signals.map { save(it) }

    companion object {
        private val KOREA_ZONE: ZoneId = ZoneId.of("Asia/Seoul")
        private const val MAX_LIMIT = 1000
    }
}
