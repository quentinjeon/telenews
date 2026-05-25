package com.telenews.domain.user

/**
 * UserPortfolio Repository 포트 (인터페이스)
 */
interface UserPortfolioRepository {
    fun findById(id: Long): UserPortfolio?

    fun findByUserId(userId: Long): List<UserPortfolio>

    fun findByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): UserPortfolio?

    fun save(portfolio: UserPortfolio): UserPortfolio

    fun deleteById(id: Long)

    fun deleteByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    )

    fun existsByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): Boolean
}
