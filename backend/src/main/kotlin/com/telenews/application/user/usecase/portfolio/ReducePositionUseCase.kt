package com.telenews.application.user.usecase.portfolio

import com.telenews.application.user.dto.PortfolioItemDto
import com.telenews.application.user.dto.ReducePositionRequest
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.user.UserPortfolioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class ReducePositionUseCase(
    private val portfolioRepository: UserPortfolioRepository,
    private val stockPriceRepository: StockPriceRepository,
) {
    fun execute(
        userId: Long,
        stockCode: String,
        request: ReducePositionRequest,
    ): PortfolioItemDto? {
        require(request.quantity > 0) { "수량은 1 이상이어야 합니다." }
        val code = stockCode.uppercase()
        val current =
            portfolioRepository.findByUserIdAndStockCode(userId, code)
                ?: throw IllegalArgumentException("포트폴리오에 없는 종목입니다: $stockCode")

        val updated = current.reducePosition(request.quantity)
        if (updated.quantity == 0) {
            portfolioRepository.deleteByUserIdAndStockCode(userId, code)
            return null
        }
        val saved = portfolioRepository.save(updated)
        val latestPrice = stockPriceRepository.findLatestByCode(code)?.closePrice
        return PortfolioItemDto.from(saved, latestPrice)
    }
}
