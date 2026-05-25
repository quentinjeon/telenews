package com.telenews.application.user.usecase.portfolio

import com.telenews.application.user.dto.AddPositionRequest
import com.telenews.application.user.dto.PortfolioItemDto
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.user.UserPortfolio
import com.telenews.domain.user.UserPortfolioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class AddPositionUseCase(
    private val portfolioRepository: UserPortfolioRepository,
    private val stockPriceRepository: StockPriceRepository,
) {
    fun execute(
        userId: Long,
        request: AddPositionRequest,
    ): PortfolioItemDto {
        require(request.quantity > 0) { "수량은 1 이상이어야 합니다." }
        require(request.buyPrice > 0) { "매수가는 0보다 커야 합니다." }
        require(request.stockCode.isNotBlank()) { "종목 코드는 비어있을 수 없습니다." }

        val stockCode = request.stockCode.uppercase()
        val existing = portfolioRepository.findByUserIdAndStockCode(userId, stockCode)
        val updated =
            if (existing != null) {
                existing
                    .addPosition(request.quantity, request.buyPrice)
                    .copy(memo = request.memo ?: existing.memo)
            } else {
                UserPortfolio(
                    userId = userId,
                    stockCode = stockCode,
                    quantity = request.quantity,
                    avgBuyPrice = request.buyPrice,
                    memo = request.memo,
                )
            }
        val saved = portfolioRepository.save(updated)
        val latestPrice = stockPriceRepository.findLatestByCode(stockCode)?.closePrice
        return PortfolioItemDto.from(saved, latestPrice)
    }
}
