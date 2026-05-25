package com.telenews.infrastructure.persistence.user

import com.telenews.domain.user.UserWatchlist
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "user_watchlists")
class UserWatchlistEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    @Column(name = "stock_code", nullable = false, length = 20)
    val stockCode: String,
    @Column(name = "alert_enabled", nullable = false)
    var alertEnabled: Boolean = true,
    @Column(name = "sort_order", nullable = false)
    var sortOrder: Int = 0,
    @Column(columnDefinition = "TEXT")
    var memo: String? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): UserWatchlist =
        UserWatchlist(
            id = id,
            userId = userId,
            stockCode = stockCode,
            alertEnabled = alertEnabled,
            sortOrder = sortOrder,
            memo = memo,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(domain: UserWatchlist): UserWatchlistEntity =
            UserWatchlistEntity(
                id = domain.id,
                userId = domain.userId,
                stockCode = domain.stockCode,
                alertEnabled = domain.alertEnabled,
                sortOrder = domain.sortOrder,
                memo = domain.memo,
                createdAt = domain.createdAt,
            )
    }
}
