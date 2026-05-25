package com.telenews.application.user.dto

import com.telenews.domain.user.UserWatchlist
import java.time.Instant

data class WatchlistItemDto(
    val id: Long,
    val stockCode: String,
    val alertEnabled: Boolean,
    val sortOrder: Int,
    val memo: String?,
    val createdAt: Instant,
) {
    companion object {
        fun from(w: UserWatchlist): WatchlistItemDto =
            WatchlistItemDto(
                id = w.id!!,
                stockCode = w.stockCode,
                alertEnabled = w.alertEnabled,
                sortOrder = w.sortOrder,
                memo = w.memo,
                createdAt = w.createdAt,
            )
    }
}

data class AddWatchlistRequest(
    val stockCode: String,
    val alertEnabled: Boolean? = null,
    val memo: String? = null,
)

data class UpdateWatchlistRequest(
    val alertEnabled: Boolean? = null,
    val memo: String? = null,
    val sortOrder: Int? = null,
)
