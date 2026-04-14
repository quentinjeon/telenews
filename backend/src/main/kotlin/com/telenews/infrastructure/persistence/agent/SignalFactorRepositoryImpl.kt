package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.SignalFactor
import com.telenews.domain.agent.SignalFactorRepository
import org.springframework.stereotype.Component

@Component
class SignalFactorRepositoryImpl(
    private val jpaRepository: SignalFactorJpaRepository,
) : SignalFactorRepository {

    override fun findBySignalId(signalId: Long): List<SignalFactor> =
        jpaRepository.findBySignalId(signalId).map { it.toDomain() }

    override fun save(factor: SignalFactor): SignalFactor {
        val signalId = factor.signalId ?: throw IllegalArgumentException("signalId is required")
        return jpaRepository.save(SignalFactorEntity.fromDomain(factor, signalId)).toDomain()
    }

    override fun saveAll(factors: List<SignalFactor>): List<SignalFactor> =
        factors.map { save(it) }

    override fun deleteBySignalId(signalId: Long) =
        jpaRepository.deleteBySignalId(signalId)
}
