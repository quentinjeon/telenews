package com.telenews.application.user.usecase.watchlist

import com.telenews.application.user.dto.WatchlistItemDto
import com.telenews.domain.user.UserWatchlistRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class GetWatchlistUseCase(
    private val watchlistRepository: UserWatchlistRepository,
) {
    fun getByUserId(userId: Long): List<WatchlistItemDto> =
        watchlistRepository.findByUserId(userId).map { WatchlistItemDto.from(it) }
}
