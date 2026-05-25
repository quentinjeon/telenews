package com.telenews.application.insight

import com.telenews.application.insight.usecase.TrackSignalAccuracyUseCase
import com.telenews.domain.agent.AgentSignal
import com.telenews.domain.agent.AgentSignalRepository
import com.telenews.domain.agent.AgentType
import com.telenews.domain.agent.CheckType
import com.telenews.domain.agent.OutcomeType
import com.telenews.domain.agent.SignalAccuracyCheck
import com.telenews.domain.agent.SignalAccuracyCheckRepository
import com.telenews.domain.agent.SignalType
import com.telenews.domain.stock.StockPrice
import com.telenews.domain.stock.StockPriceRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.math.BigDecimal
import java.time.LocalDate

/**
 * TrackSignalAccuracyUseCase 단위 테스트 (MockK)
 */
class TrackSignalAccuracyUseCaseTest :
    DescribeSpec({

        val today = LocalDate.of(2026, 5, 17)

        describe("trackOn") {

            it("주가 데이터가 정상이면 HIT/MISS 결과를 horizon 별로 집계한다") {
                val agentSignalRepository = mockk<AgentSignalRepository>(relaxed = true)
                val accuracyCheckRepository = mockk<SignalAccuracyCheckRepository>(relaxed = true)
                val stockPriceRepository = mockk<StockPriceRepository>()

                val buySignalGeneratedD3Ago = signal(id = 10, code = "005930", type = SignalType.BUY)

                // D1 / D7 / D30 은 평가 대상 없음
                every {
                    agentSignalRepository.findSignalsForAccuracyCheck(any(), any(), any())
                } returns emptyList()

                // D3 만 평가 대상 1건
                every {
                    agentSignalRepository.findSignalsForAccuracyCheck(today.minusDays(3), CheckType.DAY_3, any())
                } returns listOf(buySignalGeneratedD3Ago)

                every { accuracyCheckRepository.existsBySignalIdAndHorizon(any(), any()) } returns false

                // P0 = 10000, P1 = 10200 → +2% → BUY HIT
                every {
                    stockPriceRepository.findByCodeAndDate("005930", today.minusDays(3))
                } returns price("005930", today.minusDays(3), 10_000L)
                every {
                    stockPriceRepository.findByCodeAndDate("005930", today)
                } returns price("005930", today, 10_200L)

                val savedCheck = slot<SignalAccuracyCheck>()
                every { accuracyCheckRepository.save(capture(savedCheck)) } answers { firstArg() }

                val useCase =
                    TrackSignalAccuracyUseCase(
                        agentSignalRepository = agentSignalRepository,
                        accuracyCheckRepository = accuracyCheckRepository,
                        stockPriceRepository = stockPriceRepository,
                    )

                val result = useCase.trackOn(today)

                result.totalSignals shouldBe 1
                result.totalHits shouldBe 1
                result.totalMisses shouldBe 0
                result.totalNeutrals shouldBe 0
                result.totalInsufficient shouldBe 0

                savedCheck.captured.outcome shouldBe OutcomeType.HIT
                savedCheck.captured.checkType shouldBe CheckType.DAY_3
                savedCheck.captured.signalPrice shouldBe 10_000L
                savedCheck.captured.checkPrice shouldBe 10_200L

                verify(exactly = 1) { accuracyCheckRepository.save(any()) }
            }

            it("주가 데이터가 누락되면 INSUFFICIENT_DATA 로 기록한다") {
                val agentSignalRepository = mockk<AgentSignalRepository>(relaxed = true)
                val accuracyCheckRepository = mockk<SignalAccuracyCheckRepository>(relaxed = true)
                val stockPriceRepository = mockk<StockPriceRepository>()

                val signal = signal(id = 20, code = "000660", type = SignalType.STRONG_SELL)

                every { agentSignalRepository.findSignalsForAccuracyCheck(any(), any(), any()) } returns emptyList()
                every {
                    agentSignalRepository.findSignalsForAccuracyCheck(today.minusDays(1), CheckType.DAY_1, any())
                } returns listOf(signal)

                every { accuracyCheckRepository.existsBySignalIdAndHorizon(any(), any()) } returns false

                every {
                    stockPriceRepository.findByCodeAndDate("000660", today.minusDays(1))
                } returns price("000660", today.minusDays(1), 50_000L)
                // P1 누락
                every { stockPriceRepository.findByCodeAndDate("000660", today) } returns null

                val savedCheck = slot<SignalAccuracyCheck>()
                every { accuracyCheckRepository.save(capture(savedCheck)) } answers { firstArg() }

                val useCase =
                    TrackSignalAccuracyUseCase(
                        agentSignalRepository,
                        accuracyCheckRepository,
                        stockPriceRepository,
                    )

                val result = useCase.trackOn(today)

                result.totalInsufficient shouldBe 1
                result.totalHits shouldBe 0
                savedCheck.captured.outcome shouldBe OutcomeType.INSUFFICIENT_DATA
                savedCheck.captured.isAccurate shouldBe null
            }

            it("이미 동일 horizon 으로 평가된 시그널은 스킵한다") {
                val agentSignalRepository = mockk<AgentSignalRepository>(relaxed = true)
                val accuracyCheckRepository = mockk<SignalAccuracyCheckRepository>(relaxed = true)
                val stockPriceRepository = mockk<StockPriceRepository>(relaxed = true)

                val signal = signal(id = 30, code = "035420", type = SignalType.BUY)

                every { agentSignalRepository.findSignalsForAccuracyCheck(any(), any(), any()) } returns emptyList()
                every {
                    agentSignalRepository.findSignalsForAccuracyCheck(today.minusDays(3), CheckType.DAY_3, any())
                } returns listOf(signal)

                every { accuracyCheckRepository.existsBySignalIdAndHorizon(30L, CheckType.DAY_3) } returns true

                val useCase =
                    TrackSignalAccuracyUseCase(
                        agentSignalRepository,
                        accuracyCheckRepository,
                        stockPriceRepository,
                    )

                val result = useCase.trackOn(today)

                result.totalSignals shouldBe 0
                verify(exactly = 0) { accuracyCheckRepository.save(any()) }
                verify(exactly = 0) { stockPriceRepository.findByCodeAndDate(any(), any()) }
            }

            it("D30 평가가 완료되면 시그널을 markAccuracyChecked 한다") {
                val agentSignalRepository = mockk<AgentSignalRepository>(relaxed = true)
                val accuracyCheckRepository = mockk<SignalAccuracyCheckRepository>(relaxed = true)
                val stockPriceRepository = mockk<StockPriceRepository>()

                val signal = signal(id = 40, code = "005380", type = SignalType.HOLD)

                every { agentSignalRepository.findSignalsForAccuracyCheck(any(), any(), any()) } returns emptyList()
                every {
                    agentSignalRepository.findSignalsForAccuracyCheck(today.minusDays(30), CheckType.DAY_30, any())
                } returns listOf(signal)
                every { accuracyCheckRepository.existsBySignalIdAndHorizon(any(), any()) } returns false

                every {
                    stockPriceRepository.findByCodeAndDate("005380", today.minusDays(30))
                } returns price("005380", today.minusDays(30), 100_000L)
                every {
                    stockPriceRepository.findByCodeAndDate("005380", today)
                } returns price("005380", today, 100_500L) // HOLD 등락 0.5% → HIT

                every { accuracyCheckRepository.save(any()) } answers { firstArg() }

                val savedSignal = slot<AgentSignal>()
                every { agentSignalRepository.save(capture(savedSignal)) } answers { firstArg() }

                val useCase =
                    TrackSignalAccuracyUseCase(
                        agentSignalRepository,
                        accuracyCheckRepository,
                        stockPriceRepository,
                    )

                useCase.trackOn(today)

                verify(exactly = 1) { agentSignalRepository.save(any()) }
                savedSignal.captured.isAccuracyChecked shouldBe true
            }
        }
    })

private fun signal(
    id: Long,
    code: String,
    type: SignalType,
): AgentSignal =
    AgentSignal(
        id = id,
        stockCode = code,
        agentType = AgentType.AGGREGATED,
        signalType = type,
        score = BigDecimal("30.00"),
        confidence = BigDecimal("0.70"),
        rationale = "test",
    )

private fun price(
    code: String,
    date: LocalDate,
    close: Long,
): StockPrice =
    StockPrice(
        id = null,
        stockCode = code,
        tradeDate = date,
        openPrice = close,
        highPrice = close,
        lowPrice = close,
        closePrice = close,
        volume = 1_000_000L,
        changePct = null,
        marketCap = null,
        market = "KOSPI",
        source = "TEST",
    )
