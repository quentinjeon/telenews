package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.CheckType
import com.telenews.domain.agent.SignalAccuracyCheck
import com.telenews.domain.agent.SignalAccuracyCheckRepository
import org.springframework.stereotype.Component

@Component
class SignalAccuracyCheckRepositoryImpl(
    private val jpaRepository: SignalAccuracyCheckJpaRepository,
) : SignalAccuracyCheckRepository {
    override fun findBySignalId(signalId: Long): List<SignalAccuracyCheck> = jpaRepository.findBySignalId(signalId).map { it.toDomain() }

    override fun findPendingChecks(
        checkType: CheckType,
        limit: Int,
    ): List<SignalAccuracyCheck> =
        jpaRepository
            .findByIsAccurateIsNullAndCheckType(checkType.name)
            .take(limit)
            .map { it.toDomain() }

    override fun save(check: SignalAccuracyCheck): SignalAccuracyCheck =
        jpaRepository.save(SignalAccuracyCheckEntity.fromDomain(check)).toDomain()

    override fun saveAll(checks: List<SignalAccuracyCheck>): List<SignalAccuracyCheck> =
        jpaRepository.saveAll(checks.map { SignalAccuracyCheckEntity.fromDomain(it) }).map { it.toDomain() }

    override fun existsBySignalIdAndCheckType(
        signalId: Long,
        checkType: CheckType,
    ): Boolean = jpaRepository.existsBySignalIdAndCheckType(signalId, checkType.name)
}
