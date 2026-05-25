package com.telenews.domain.agent

/**
 * SignalFactor Repository 포트 (인터페이스)
 */
interface SignalFactorRepository {
    fun findBySignalId(signalId: Long): List<SignalFactor>

    fun save(factor: SignalFactor): SignalFactor

    fun saveAll(factors: List<SignalFactor>): List<SignalFactor>

    fun deleteBySignalId(signalId: Long)
}
