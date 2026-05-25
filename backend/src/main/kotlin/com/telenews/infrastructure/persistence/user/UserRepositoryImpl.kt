package com.telenews.infrastructure.persistence.user

import com.telenews.domain.user.*
import org.springframework.stereotype.Component

@Component
class UserRepositoryImpl(
    private val jpaRepository: UserJpaRepository,
) : UserRepository {
    override fun findById(id: Long): User? = jpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findByUsername(username: String): User? = jpaRepository.findByUsername(username)?.toDomain()

    override fun findByEmail(email: String): User? = jpaRepository.findByEmail(email)?.toDomain()

    override fun save(user: User): User = jpaRepository.save(UserEntity.fromDomain(user)).toDomain()

    override fun existsByUsername(username: String): Boolean = jpaRepository.existsByUsername(username)

    override fun existsByEmail(email: String): Boolean = jpaRepository.existsByEmail(email)
}

@Component
class UserPortfolioRepositoryImpl(
    private val jpaRepository: UserPortfolioJpaRepository,
) : UserPortfolioRepository {
    override fun findById(id: Long): UserPortfolio? = jpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findByUserId(userId: Long): List<UserPortfolio> = jpaRepository.findByUserId(userId).map { it.toDomain() }

    override fun findByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): UserPortfolio? = jpaRepository.findByUserIdAndStockCode(userId, stockCode)?.toDomain()

    override fun save(portfolio: UserPortfolio): UserPortfolio = jpaRepository.save(UserPortfolioEntity.fromDomain(portfolio)).toDomain()

    override fun deleteById(id: Long) = jpaRepository.deleteById(id)

    override fun deleteByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ) = jpaRepository.deleteByUserIdAndStockCode(userId, stockCode)

    override fun existsByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): Boolean = jpaRepository.existsByUserIdAndStockCode(userId, stockCode)
}

@Component
class UserDecisionRepositoryImpl(
    private val jpaRepository: UserDecisionJpaRepository,
) : UserDecisionRepository {
    override fun findById(id: Long): UserDecision? = jpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findByUserId(
        userId: Long,
        limit: Int,
    ): List<UserDecision> = jpaRepository.findByUserIdOrderByCreatedAtDesc(userId).take(limit).map { it.toDomain() }

    override fun findByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): List<UserDecision> = jpaRepository.findByUserIdAndStockCodeOrderByCreatedAtDesc(userId, stockCode).map { it.toDomain() }

    override fun save(decision: UserDecision): UserDecision = jpaRepository.save(UserDecisionEntity.fromDomain(decision)).toDomain()

    override fun findPendingResultChecks(limit: Int): List<UserDecision> =
        jpaRepository.findByResultCheckedAtIsNull().take(limit).map { it.toDomain() }
}

@Component
class UserWatchlistRepositoryImpl(
    private val jpaRepository: UserWatchlistJpaRepository,
) : UserWatchlistRepository {
    override fun findByUserId(userId: Long): List<UserWatchlist> =
        jpaRepository.findByUserIdOrderBySortOrderAsc(userId).map { it.toDomain() }

    override fun findByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): UserWatchlist? = jpaRepository.findByUserIdAndStockCode(userId, stockCode)?.toDomain()

    override fun save(watchlist: UserWatchlist): UserWatchlist = jpaRepository.save(UserWatchlistEntity.fromDomain(watchlist)).toDomain()

    override fun deleteByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ) = jpaRepository.deleteByUserIdAndStockCode(userId, stockCode)

    override fun countByUserId(userId: Long): Long = jpaRepository.countByUserId(userId)

    override fun existsByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): Boolean = jpaRepository.existsByUserIdAndStockCode(userId, stockCode)

    override fun findDistinctActiveStockCodes(): List<String> = jpaRepository.findDistinctActiveStockCodes()

    override fun findActiveUserIdsByStockCode(stockCode: String): List<Long> = jpaRepository.findActiveUserIdsByStockCode(stockCode)
}

@Component
class UserTelegramLinkRepositoryImpl(
    private val jpaRepository: UserTelegramLinkJpaRepository,
) : UserTelegramLinkRepository {
    override fun findByLinkToken(token: String): UserTelegramLink? = jpaRepository.findByLinkToken(token)?.toDomain()

    override fun findActiveByUserId(userId: Long): UserTelegramLink? =
        jpaRepository
            .findFirstByUserIdAndLinkedAtIsNotNullOrderByLinkedAtDesc(userId)
            ?.toDomain()

    override fun findActiveChatIdByUserId(userId: Long): Long? =
        jpaRepository
            .findFirstByUserIdAndLinkedAtIsNotNullOrderByLinkedAtDesc(userId)
            ?.telegramChatId

    override fun save(link: UserTelegramLink): UserTelegramLink = jpaRepository.save(UserTelegramLinkEntity.fromDomain(link)).toDomain()
}
