package com.telenews.application.instrument

import com.telenews.application.instrument.service.InstrumentValidator
import com.telenews.application.instrument.service.PersistArticleInstrumentsService
import com.telenews.application.instrument.service.ValidatedStockTag
import com.telenews.application.instrument.service.ValidationResult
import com.telenews.application.scraper.port.StockTagResult
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.channel.SourceType
import com.telenews.domain.instrument.InstrumentResolutionLog
import com.telenews.domain.instrument.InstrumentResolutionLogRepository
import com.telenews.domain.instrument.MatchMethod
import com.telenews.domain.stock.Market
import com.telenews.domain.stock.Stock
import com.telenews.domain.stock.StockTag
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify

private fun rssArticle(
    id: Long = 1,
    sourceType: SourceType = SourceType.NEWS_OUTLET,
) = Article(
    id = id,
    channelId = 10,
    title = "테스트 기사",
    summary = "",
    originalContent = "본문",
    sourceType = sourceType,
)

private fun stock(
    id: Long,
    code: String,
    name: String,
    market: Market = Market.KOSPI,
) = Stock(id = id, code = code, name = name, market = market)

class ResolveArticleInstrumentsUseCaseTest :
    DescribeSpec({

        fun setUp(): Quadruple {
            val articleRepo = mockk<ArticleRepository>()
            val validator = mockk<InstrumentValidator>()
            val persist = mockk<PersistArticleInstrumentsService>(relaxed = true)
            val logs = mockk<InstrumentResolutionLogRepository>(relaxed = true)
            val aggregate = mockk<AggregateClusterInstrumentsUseCase>(relaxed = true)
            val useCase = ResolveArticleInstrumentsUseCase(articleRepo, validator, persist, logs, aggregate)
            return Quadruple(useCase, articleRepo, validator, persist, logs)
        }

        describe("ResolveArticleInstrumentsUseCase.execute") {

            context("기사 라우팅") {
                it("NotFound: 기사 없으면 NotFound 반환") {
                    val (uc, articleRepo, _, persist, _) = setUp()
                    every { articleRepo.findById(999) } returns null

                    val r = uc.execute(999, emptyList())
                    r shouldBe ResolutionResult.NotFound
                    verify(exactly = 0) { persist.saveAll(any(), any()) }
                }

                it("DART source는 Unsupported로 Skipped (Lane A는 별도 슬라이스)") {
                    val (uc, articleRepo, _, persist, _) = setUp()
                    every { articleRepo.findById(1) } returns rssArticle(sourceType = SourceType.DART)

                    val dart = uc.execute(1, listOf(StockTagResult("005930", "삼성전자")))

                    dart.shouldBeInstanceOf<ResolutionResult.Skipped>()
                    verify(exactly = 0) { persist.saveAll(any(), any()) }
                }

                it("TELEGRAM source는 Lane C로 처리되며 sourcePenalty=0.75") {
                    val (uc, articleRepo, validator, persist, _) = setUp()
                    every { articleRepo.findById(2) } returns rssArticle(id = 2, sourceType = SourceType.TELEGRAM)
                    every { validator.validate("005930", "삼성전자") } returns
                        ValidationResult.Resolved(
                            stock = stock(1, "005930", "삼성전자"),
                            validationMultiplier = 1.0,
                            autoCreated = false,
                        )
                    val captured = slot<List<ValidatedStockTag>>()
                    every { persist.saveAll(eq(2L), capture(captured)) } returns emptyList()

                    val tg = uc.execute(2, listOf(StockTagResult("005930", "삼성전자", 0.8)))

                    tg.shouldBeInstanceOf<ResolutionResult.Success>()
                    captured.captured.size shouldBe 1
                    // confidence = 0.85 (AI_EXTRACT) × 1.0 (validation) × 0.75 (TELEGRAM penalty) = 0.6375
                    captured.captured[0].confidence shouldBe (0.6375 plusOrMinus 0.0001)
                }
            }

            context("Lane B - NEWS_OUTLET 경로") {
                it("AI stockTags 빈 배열 → Skipped, DB 접근 없음") {
                    val (uc, articleRepo, validator, persist, logs) = setUp()
                    every { articleRepo.findById(1) } returns rssArticle()

                    val r = uc.execute(1, emptyList())
                    r.shouldBeInstanceOf<ResolutionResult.Skipped>()
                    verify(exactly = 0) { validator.validate(any(), any()) }
                    verify(exactly = 0) { persist.saveAll(any(), any()) }
                    verify(exactly = 0) { logs.save(any()) }
                }

                it("confidence 계산: 0.85 × 0.75 × 1.0 = 0.6375") {
                    val (uc, articleRepo, validator, persist, _) = setUp()
                    every { articleRepo.findById(1) } returns rssArticle()
                    every { validator.validate("999999", "신규기업") } returns
                        ValidationResult.Resolved(
                            stock = stock(50, "999999", "신규기업"),
                            validationMultiplier = 0.75,
                            autoCreated = true,
                        )
                    val captured = slot<List<ValidatedStockTag>>()
                    every { persist.saveAll(eq(1L), capture(captured)) } returns emptyList()

                    uc.execute(1, listOf(StockTagResult("999999", "신규기업", 0.8)))

                    captured.captured.size shouldBe 1
                    captured.captured[0].confidence shouldBe (0.6375 plusOrMinus 0.0001)
                    captured.captured[0].relevance shouldBe 0.8
                    captured.captured[0].matchMethod shouldBe MatchMethod.AI_EXTRACT
                }

                it("relevance clamp: 음수 → 0.0, 1.5 → 1.0") {
                    val (uc, articleRepo, validator, persist, _) = setUp()
                    every { articleRepo.findById(1) } returns rssArticle()
                    every { validator.validate(any(), any()) } returns
                        ValidationResult.Resolved(
                            stock = stock(1, "005930", "삼성전자"),
                            validationMultiplier = 1.0,
                            autoCreated = false,
                        )
                    val captured = slot<List<ValidatedStockTag>>()
                    every { persist.saveAll(any(), capture(captured)) } returns emptyList()

                    uc.execute(
                        1,
                        listOf(
                            StockTagResult("005930", "삼성전자", -0.1),
                            StockTagResult("005930", "삼성전자", 1.5),
                        ),
                    )

                    captured.captured.map { it.relevance } shouldBe listOf(0.0, 1.0)
                }

                it("validator 예외 → 다른 종목은 진행, FAILED 로그 1건") {
                    val (uc, articleRepo, validator, persist, logs) = setUp()
                    every { articleRepo.findById(1) } returns rssArticle()
                    every { validator.validate("BAD", "??") } throws RuntimeException("boom")
                    every { validator.validate("005930", "삼성전자") } returns
                        ValidationResult.Resolved(
                            stock = stock(1, "005930", "삼성전자"),
                            validationMultiplier = 1.0,
                            autoCreated = false,
                        )
                    val captured = slot<List<ValidatedStockTag>>()
                    every { persist.saveAll(any(), capture(captured)) } returns
                        listOf(StockTag.create(1, 1, 0.5, 0.85, MatchMethod.AI_EXTRACT))
                    val logSlot = slot<InstrumentResolutionLog>()
                    every { logs.save(capture(logSlot)) } answers { logSlot.captured }

                    val r =
                        uc.execute(
                            1,
                            listOf(
                                StockTagResult("BAD", "??"),
                                StockTagResult("005930", "삼성전자", 0.5),
                            ),
                        )

                    r.shouldBeInstanceOf<ResolutionResult.Success>()
                    captured.captured.size shouldBe 1
                    captured.captured[0].stockId shouldBe 1
                    verify(exactly = 1) { logs.save(match { it.outcome == "FAILED" }) }
                }

                it("Skipped 종목 → SKIPPED 로그 + saved=0") {
                    val (uc, articleRepo, validator, persist, logs) = setUp()
                    every { articleRepo.findById(1) } returns rssArticle()
                    every { validator.validate("XXX", "??") } returns
                        ValidationResult.Skipped("invalid code format")
                    every { persist.saveAll(any(), any()) } returns emptyList()

                    val r =
                        uc.execute(1, listOf(StockTagResult("XXX", "??", 0.5)))
                            as ResolutionResult.Success
                    r.saved shouldBe 0
                    r.skipped shouldBe 1
                    verify(exactly = 1) { logs.save(match { it.outcome == "SKIPPED" }) }
                }
            }
        }
    })

private data class Quadruple(
    val useCase: ResolveArticleInstrumentsUseCase,
    val articleRepo: ArticleRepository,
    val validator: InstrumentValidator,
    val persist: PersistArticleInstrumentsService,
    val logs: InstrumentResolutionLogRepository,
)
