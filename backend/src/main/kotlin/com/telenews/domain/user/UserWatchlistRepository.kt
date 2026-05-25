package com.telenews.domain.user

/**
 * UserWatchlist Repository 포트 (인터페이스)
 */
interface UserWatchlistRepository {
    fun findByUserId(userId: Long): List<UserWatchlist>

    fun findByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): UserWatchlist?

    fun save(watchlist: UserWatchlist): UserWatchlist

    fun deleteByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    )

    fun countByUserId(userId: Long): Long

    fun existsByUserIdAndStockCode(
        userId: Long,
        stockCode: String,
    ): Boolean

    /**
     * Trigger Engine 용 — alert_enabled=true 인 모든 watchlist 가 담고 있는
     * 고유 종목코드 set. 전체 워치리스트를 매분 순회하는 대신, "지금 살펴봐야
     * 할 종목 set" 을 먼저 꺼내고 fan-out 한다.
     */
    fun findDistinctActiveStockCodes(): List<String>

    /**
     * 한 종목을 alert 켜 놓은 활성 사용자 ID 들. 트리거 1건 발동 시 이 user
     * 들에게 fan-out 한다.
     */
    fun findActiveUserIdsByStockCode(stockCode: String): List<Long>
}
