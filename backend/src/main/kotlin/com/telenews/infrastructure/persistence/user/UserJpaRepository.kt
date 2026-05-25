package com.telenews.infrastructure.persistence.user

import org.springframework.data.jpa.repository.JpaRepository

interface UserJpaRepository : JpaRepository<UserEntity, Long> {
    fun findByUsername(username: String): UserEntity?

    fun findByEmail(email: String): UserEntity?

    fun existsByUsername(username: String): Boolean

    fun existsByEmail(email: String): Boolean
}

interface UserPortfolioJpaRepository : JpaRepository<UserPortfolioEntity, Long> {
    fun findByUserId(userId: Long): List<UserPortfolioEntity>

    fun findByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): UserPortfolioEntity?

    fun deleteByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    )

    fun existsByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): Boolean
}

interface UserDecisionJpaRepository : JpaRepository<UserDecisionEntity, Long> {
    fun findByUserIdOrderByCreatedAtDesc(userId: Long): List<UserDecisionEntity>

    fun findByUserIdAndStockCodeOrderByCreatedAtDesc(
        userId: Long,
        stockCode: String,
    ): List<UserDecisionEntity>

    fun findByResultCheckedAtIsNull(): List<UserDecisionEntity>
}

interface UserWatchlistJpaRepository : JpaRepository<UserWatchlistEntity, Long> {
    fun findByUserIdOrderBySortOrderAsc(userId: Long): List<UserWatchlistEntity>

    fun findByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): UserWatchlistEntity?

    fun deleteByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    )

    fun countByUserId(userId: Long): Long

    fun existsByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): Boolean

    // Trigger Engine fan-out — JPQL 로 distinct projection.
    @org.springframework.data.jpa.repository.Query(
        "SELECT DISTINCT w.stockCode FROM UserWatchlistEntity w WHERE w.alertEnabled = true",
    )
    fun findDistinctActiveStockCodes(): List<String>

    @org.springframework.data.jpa.repository.Query(
        "SELECT w.userId FROM UserWatchlistEntity w WHERE w.stockCode = :stockCode AND w.alertEnabled = true",
    )
    fun findActiveUserIdsByStockCode(
        @org.springframework.data.repository.query.Param("stockCode") stockCode: String,
    ): List<Long>
}

interface UserTelegramLinkJpaRepository : JpaRepository<UserTelegramLinkEntity, Long> {
    fun findByLinkToken(token: String): UserTelegramLinkEntity?

    fun findFirstByUserIdAndLinkedAtIsNotNullOrderByLinkedAtDesc(userId: Long): UserTelegramLinkEntity?
}
