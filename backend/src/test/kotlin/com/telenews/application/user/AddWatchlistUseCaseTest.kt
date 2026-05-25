package com.telenews.application.user

import com.telenews.application.user.dto.AddWatchlistRequest
import com.telenews.application.user.usecase.watchlist.AddWatchlistUseCase
import com.telenews.domain.user.UserWatchlist
import com.telenews.domain.user.UserWatchlistRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class AddWatchlistUseCaseTest :
    DescribeSpec({

        describe("AddWatchlistUseCase.execute") {

            it("정상 추가 시 stockCode 가 대문자로 저장되고 sortOrder 가 부여된다") {
                val repo = mockk<UserWatchlistRepository>()
                every { repo.existsByUserIdAndStockCode(1L, "005930") } returns false
                every { repo.countByUserId(1L) } returns 3L
                every { repo.save(any()) } answers {
                    val arg = firstArg<UserWatchlist>()
                    arg.copy(id = 42L)
                }

                val useCase = AddWatchlistUseCase(repo)
                val dto =
                    useCase.execute(
                        userId = 1L,
                        request = AddWatchlistRequest(stockCode = "005930", alertEnabled = false, memo = "kospi"),
                    )

                dto.stockCode shouldBe "005930"
                dto.sortOrder shouldBe 3
                dto.alertEnabled shouldBe false
                dto.memo shouldBe "kospi"
                dto.id shouldBe 42L
            }

            it("중복 종목은 IllegalArgumentException 을 던진다") {
                val repo = mockk<UserWatchlistRepository>()
                every { repo.existsByUserIdAndStockCode(1L, "005930") } returns true

                val useCase = AddWatchlistUseCase(repo)
                shouldThrow<IllegalArgumentException> {
                    useCase.execute(1L, AddWatchlistRequest(stockCode = "005930"))
                }
            }

            it("관심종목 상한(50)을 초과하면 IllegalArgumentException 을 던진다") {
                val repo = mockk<UserWatchlistRepository>()
                every { repo.existsByUserIdAndStockCode(1L, "005930") } returns false
                every { repo.countByUserId(1L) } returns UserWatchlist.MAX_WATCHLIST_SIZE.toLong()

                val useCase = AddWatchlistUseCase(repo)
                shouldThrow<IllegalArgumentException> {
                    useCase.execute(1L, AddWatchlistRequest(stockCode = "005930"))
                }
            }
        }
    })
