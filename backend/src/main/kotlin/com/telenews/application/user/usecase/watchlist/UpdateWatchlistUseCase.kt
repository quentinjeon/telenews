package com.telenews.application.user.usecase.watchlist

import com.telenews.application.user.dto.UpdateWatchlistRequest
import com.telenews.application.user.dto.WatchlistItemDto
import com.telenews.domain.user.UserWatchlistRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class UpdateWatchlistUseCase(
    private val watchlistRepository: UserWatchlistRepository,
) {
    fun execute(
        userId: Long,
        stockCode: String,
        request: UpdateWatchlistRequest,
    ): WatchlistItemDto {
        val current =
            watchlistRepository.findByUserIdAndStockCode(userId, stockCode.uppercase())
                ?: throw IllegalArgumentException("관심종목에 없는 종목입니다: $stockCode")

        var updated = current
        if (request.alertEnabled != null && request.alertEnabled != current.alertEnabled) {
            updated = updated.toggleAlert()
        }
        if (request.memo != null) {
            updated = updated.updateMemo(request.memo)
        }
        if (request.sortOrder != null) {
            updated = updated.updateSortOrder(request.sortOrder)
        }
        return WatchlistItemDto.from(watchlistRepository.save(updated))
    }
}
