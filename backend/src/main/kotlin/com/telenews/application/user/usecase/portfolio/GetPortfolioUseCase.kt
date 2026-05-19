package com.telenews.application.user.usecase.portfolio

import com.telenews.application.user.dto.PortfolioItemDto
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.user.UserPortfolioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class GetPortfolioUseCase(
    private val portfolioRepository: UserPortfolioRepository,
    private val stockPriceRepository: StockPriceRepository,
) {
    fun getByUserId(userId: Long): List<PortfolioItemDto> {
        val positions = portfolioRepository.findByUserId(userId)
        return positions.map { position ->
            val latestPrice = stockPriceRepository.findLatestByCode(position.stockCode)?.closePrice
            PortfolioItemDto.from(position, latestPrice)
        }
    }
}
