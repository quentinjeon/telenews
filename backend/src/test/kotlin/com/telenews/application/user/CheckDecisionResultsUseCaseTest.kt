package com.telenews.application.user

import com.telenews.application.user.usecase.decision.CheckDecisionResultsUseCase
import com.telenews.domain.stock.StockPrice
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.user.DecisionType
import com.telenews.domain.user.UserDecision
import com.telenews.domain.user.UserDecisionRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.math.BigDecimal
import java.time.LocalDate

class CheckDecisionResultsUseCaseTest :
    DescribeSpec({

        describe("CheckDecisionResultsUseCase.execute") {

            it("미평가 의사결정에 최신 종가 + 손익률을 기록한다") {
                val decisionRepo = mockk<UserDecisionRepository>()
                val priceRepo = mockk<StockPriceRepository>()

                val pending =
                    UserDecision(
                        id = 1L,
                        userId = 10L,
                        stockCode = "005930",
                        decisionType = DecisionType.BUY,
                        quantity = 10,
                        price = 70_000L,
                    )
                every { decisionRepo.findPendingResultChecks(any()) } returns listOf(pending)
                every { priceRepo.findLatestByCode("005930") } returns price("005930", 77_000L)

                val saved = slot<UserDecision>()
                every { decisionRepo.save(capture(saved)) } answers { firstArg() }

                val useCase = CheckDecisionResultsUseCase(decisionRepo, priceRepo)
                val count = useCase.execute(limit = 100)

                count shouldBe 1
                saved.captured.resultPrice shouldBe 77_000L
                saved.captured.resultPnlPct shouldNotBe null
                // (77000 - 70000) / 70000 * 100 = 10.00 %
                saved.captured.resultPnlPct!!.compareTo(BigDecimal("10.00")) shouldBe 0
                saved.captured.resultCheckedAt shouldNotBe null
            }

            it("최신 종가가 없는 종목은 스킵된다") {
                val decisionRepo = mockk<UserDecisionRepository>(relaxed = true)
                val priceRepo = mockk<StockPriceRepository>()

                val pending =
                    UserDecision(
                        id = 2L,
                        userId = 10L,
                        stockCode = "999999",
                        decisionType = DecisionType.HOLD,
                    )
                every { decisionRepo.findPendingResultChecks(any()) } returns listOf(pending)
                every { priceRepo.findLatestByCode("999999") } returns null

                val useCase = CheckDecisionResultsUseCase(decisionRepo, priceRepo)
                val count = useCase.execute()

                count shouldBe 0
                verify(exactly = 0) { decisionRepo.save(any()) }
            }
        }
    })

private fun price(
    code: String,
    close: Long,
): StockPrice =
    StockPrice(
        id = 1L,
        stockCode = code,
        tradeDate = LocalDate.now(),
        openPrice = close,
        highPrice = close,
        lowPrice = close,
        closePrice = close,
        volume = 0L,
        changePct = null,
        marketCap = null,
        market = "KOSPI",
        source = "test",
    )
