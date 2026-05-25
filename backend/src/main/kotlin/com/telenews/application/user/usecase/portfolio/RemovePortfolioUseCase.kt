package com.telenews.application.user.usecase.portfolio

import com.telenews.domain.user.UserPortfolioRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class RemovePortfolioUseCase(
    private val portfolioRepository: UserPortfolioRepository,
) {
    fun execute(
        userId: Long,
        stockCode: String,
    ) {
        val code = stockCode.uppercase()
        require(portfolioRepository.existsByUserIdAndStockCode(userId, code)) {
            "포트폴리오에 없는 종목입니다: $stockCode"
        }
        portfolioRepository.deleteByUserIdAndStockCode(userId, code)
    }
}
