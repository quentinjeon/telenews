package com.telenews.application.user.usecase.watchlist

import com.telenews.application.user.dto.AddWatchlistRequest
import com.telenews.application.user.dto.WatchlistItemDto
import com.telenews.domain.user.UserWatchlist
import com.telenews.domain.user.UserWatchlistRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class AddWatchlistUseCase(
    private val watchlistRepository: UserWatchlistRepository,
) {
    fun execute(
        userId: Long,
        request: AddWatchlistRequest,
    ): WatchlistItemDto {
        require(request.stockCode.isNotBlank()) { "종목 코드는 비어있을 수 없습니다." }
        require(!watchlistRepository.existsByUserIdAndStockCode(userId, request.stockCode)) {
            "이미 관심종목에 등록된 종목입니다: ${request.stockCode}"
        }
        val count = watchlistRepository.countByUserId(userId)
        require(count < UserWatchlist.MAX_WATCHLIST_SIZE) {
            "관심종목은 최대 ${UserWatchlist.MAX_WATCHLIST_SIZE}개까지 등록 가능합니다."
        }

        val watchlist =
            UserWatchlist(
                userId = userId,
                stockCode = request.stockCode.uppercase(),
                alertEnabled = request.alertEnabled ?: true,
                sortOrder = count.toInt(),
                memo = request.memo,
            )
        return WatchlistItemDto.from(watchlistRepository.save(watchlist))
    }
}
