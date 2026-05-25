package com.telenews.domain.user

/**
 * UserDecision Repository 포트 (인터페이스)
 */
interface UserDecisionRepository {
    fun findById(id: Long): UserDecision?

    fun findByUserId(
        userId: Long,
        limit: Int = 50,
    ): List<UserDecision>

    fun findByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): List<UserDecision>

    fun save(decision: UserDecision): UserDecision

    fun findPendingResultChecks(limit: Int = 100): List<UserDecision>
}
