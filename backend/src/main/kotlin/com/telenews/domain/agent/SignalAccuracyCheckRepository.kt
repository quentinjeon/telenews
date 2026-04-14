package com.telenews.domain.agent

/**
 * SignalAccuracyCheck Repository 포트 (인터페이스)
 */
interface SignalAccuracyCheckRepository {
    fun findBySignalId(signalId: Long): List<SignalAccuracyCheck>
    fun findPendingChecks(checkType: CheckType, limit: Int = 100): List<SignalAccuracyCheck>
    fun save(check: SignalAccuracyCheck): SignalAccuracyCheck
    fun saveAll(checks: List<SignalAccuracyCheck>): List<SignalAccuracyCheck>
    fun existsBySignalIdAndCheckType(signalId: Long, checkType: CheckType): Boolean
}
