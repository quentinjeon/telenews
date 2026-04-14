package com.telenews.domain.user

/**
 * UserWatchlist Repository 포트 (인터페이스)
 */
interface UserWatchlistRepository {
    fun findByUserId(userId: Long): List<UserWatchlist>
    fun findByUserIdAndStockCode(userId: Long, stockCode: String): UserWatchlist?
    fun save(watchlist: UserWatchlist): UserWatchlist
    fun deleteByUserIdAndStockCode(userId: Long, stockCode: String)
    fun countByUserId(userId: Long): Long
    fun existsByUserIdAndStockCode(userId: Long, stockCode: String): Boolean
}
