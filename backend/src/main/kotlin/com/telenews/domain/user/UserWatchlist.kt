package com.telenews.domain.user

import java.time.Instant

/**
 * 관심종목 도메인 엔티티
 * - Phase 3.5 localStorage → Phase 5 서버 동기화
 */
data class UserWatchlist(
    val id: Long? = null,
    val userId: Long,
    val stockCode: String,
    val alertEnabled: Boolean = true,
    val sortOrder: Int = 0,
    val memo: String? = null,
    val createdAt: Instant = Instant.now(),
) {
    fun toggleAlert(): UserWatchlist = copy(alertEnabled = !alertEnabled)

    fun updateMemo(newMemo: String?): UserWatchlist = copy(memo = newMemo)

    fun updateSortOrder(order: Int): UserWatchlist = copy(sortOrder = order)

    companion object {
        const val MAX_WATCHLIST_SIZE = 50
    }
}
