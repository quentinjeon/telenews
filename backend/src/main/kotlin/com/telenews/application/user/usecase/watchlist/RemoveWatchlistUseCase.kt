package com.telenews.application.user.usecase.watchlist

import com.telenews.domain.user.UserWatchlistRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class RemoveWatchlistUseCase(
    private val watchlistRepository: UserWatchlistRepository,
) {
    fun execute(
        userId: Long,
        stockCode: String,
    ) {
        require(watchlistRepository.existsByUserIdAndStockCode(userId, stockCode)) {
            "관심종목에 없는 종목입니다: $stockCode"
        }
        watchlistRepository.deleteByUserIdAndStockCode(userId, stockCode.uppercase())
    }
}
