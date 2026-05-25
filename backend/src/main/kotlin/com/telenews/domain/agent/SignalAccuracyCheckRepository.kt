package com.telenews.domain.agent

/**
 * SignalAccuracyCheck Repository 포트 (인터페이스)
 */
interface SignalAccuracyCheckRepository {
    fun findBySignalId(signalId: Long): List<SignalAccuracyCheck>

    fun findPendingChecks(
        checkType: CheckType,
        limit: Int = 100,
    ): List<SignalAccuracyCheck>

    fun save(check: SignalAccuracyCheck): SignalAccuracyCheck

    fun saveAll(checks: List<SignalAccuracyCheck>): List<SignalAccuracyCheck>

    fun existsBySignalIdAndCheckType(
        signalId: Long,
        checkType: CheckType,
    ): Boolean

    /**
     * 의미상 [existsBySignalIdAndCheckType] 와 동일 — DEV-BE-DOM-001 작업 명세상 별칭 메서드 추가.
     * 호출부에서 horizon 어휘로 일관되게 사용할 수 있도록 기본 구현으로 위임한다.
     */
    fun existsBySignalIdAndHorizon(
        signalId: Long,
        horizon: CheckType,
    ): Boolean = existsBySignalIdAndCheckType(signalId, horizon)
}
