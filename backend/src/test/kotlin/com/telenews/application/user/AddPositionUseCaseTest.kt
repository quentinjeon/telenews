package com.telenews.application.user

import com.telenews.application.user.dto.AddPositionRequest
import com.telenews.application.user.usecase.portfolio.AddPositionUseCase
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.user.UserPortfolio
import com.telenews.domain.user.UserPortfolioRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class AddPositionUseCaseTest :
    DescribeSpec({

        describe("AddPositionUseCase.execute") {

            it("최초 매수 시 신규 포지션이 생성된다") {
                val portfolioRepo = mockk<UserPortfolioRepository>()
                val priceRepo = mockk<StockPriceRepository>()
                every { portfolioRepo.findByUserIdAndStockCode(1L, "005930") } returns null
                every { portfolioRepo.save(any()) } answers { firstArg<UserPortfolio>().copy(id = 100L) }
                every { priceRepo.findLatestByCode("005930") } returns null

                val useCase = AddPositionUseCase(portfolioRepo, priceRepo)
                val dto =
                    useCase.execute(
                        userId = 1L,
                        request = AddPositionRequest(stockCode = "005930", quantity = 10, buyPrice = 70_000L),
                    )

                dto.quantity shouldBe 10
                dto.avgBuyPrice shouldBe 70_000L
                dto.currentPrice shouldBe null
            }

            it("2회차 매수 시 평균 매수가가 재계산된다") {
                val portfolioRepo = mockk<UserPortfolioRepository>()
                val priceRepo = mockk<StockPriceRepository>()

                val existing =
                    UserPortfolio(
                        id = 100L,
                        userId = 1L,
                        stockCode = "005930",
                        quantity = 10,
                        avgBuyPrice = 70_000L,
                    )
                every { portfolioRepo.findByUserIdAndStockCode(1L, "005930") } returns existing
                every { portfolioRepo.save(any()) } answers { firstArg() }
                every { priceRepo.findLatestByCode("005930") } returns null

                val useCase = AddPositionUseCase(portfolioRepo, priceRepo)
                // 10주 @70000 + 10주 @80000 → 20주 @75000
                val dto =
                    useCase.execute(
                        userId = 1L,
                        request = AddPositionRequest(stockCode = "005930", quantity = 10, buyPrice = 80_000L),
                    )

                dto.quantity shouldBe 20
                dto.avgBuyPrice shouldBe 75_000L
            }
        }
    })
