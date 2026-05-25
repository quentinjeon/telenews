package com.telenews.application.instrument

import com.telenews.application.instrument.service.PersistArticleInstrumentsService
import com.telenews.application.instrument.service.ValidatedStockTag
import com.telenews.domain.instrument.MatchMethod
import com.telenews.domain.stock.StockTag
import com.telenews.domain.stock.StockTagRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder

class PersistArticleInstrumentsServiceTest :
    DescribeSpec({

        fun tag(
            stockId: Long,
            relevance: Double,
        ) = ValidatedStockTag(
            stockId = stockId,
            relevance = relevance,
            confidence = 0.7,
            matchMethod = MatchMethod.AI_EXTRACT,
        )

        describe("PersistArticleInstrumentsService.saveAll") {

            it("빈 입력 → 빈 결과, repository 호출 없음") {
                val repo = mockk<StockTagRepository>(relaxed = true)
                val service = PersistArticleInstrumentsService(repo)

                val result = service.saveAll(articleId = 100, emptyList())

                result shouldBe emptyList()
                verify(exactly = 0) { repo.saveAll(any()) }
            }

            it("top-N=5: 7개 입력 → relevance 상위 5개만 저장") {
                val repo = mockk<StockTagRepository>(relaxed = true)
                every { repo.existsByArticleIdAndStockId(any(), any()) } returns false
                val captured = slot<List<StockTag>>()
                every { repo.saveAll(capture(captured)) } answers { captured.captured }

                val service = PersistArticleInstrumentsService(repo)
                val inputs =
                    listOf(
                        tag(1, 0.1),
                        tag(2, 0.9),
                        tag(3, 0.5),
                        tag(4, 0.7),
                        tag(5, 0.6),
                        tag(6, 0.8),
                        tag(7, 0.2),
                    )

                service.saveAll(articleId = 100, inputs)

                captured.captured.size shouldBe 5
                captured.captured.map { it.stockId } shouldContainExactly listOf(2L, 6L, 4L, 5L, 3L)
            }

            it("dedup: 같은 stockId 2회 → 1건만 (max relevance 유지)") {
                val repo = mockk<StockTagRepository>(relaxed = true)
                every { repo.existsByArticleIdAndStockId(any(), any()) } returns false
                val captured = slot<List<StockTag>>()
                every { repo.saveAll(capture(captured)) } answers { captured.captured }

                val service = PersistArticleInstrumentsService(repo)
                service.saveAll(
                    articleId = 200,
                    listOf(tag(1, 0.3), tag(1, 0.8), tag(2, 0.5)),
                )

                captured.captured.size shouldBe 2
                captured.captured.first { it.stockId == 1L }.relevance shouldBe 0.8
            }

            it("멱등 UPSERT: 기존 (articleId, stockId) 존재 시 delete 호출 후 save") {
                val repo = mockk<StockTagRepository>(relaxed = true)
                every { repo.existsByArticleIdAndStockId(300, 5) } returns true
                every { repo.existsByArticleIdAndStockId(300, 6) } returns false
                every { repo.saveAll(any<List<StockTag>>()) } answers { firstArg() }

                val service = PersistArticleInstrumentsService(repo)
                service.saveAll(
                    articleId = 300,
                    listOf(tag(5, 0.9), tag(6, 0.4)),
                )

                verifyOrder {
                    repo.existsByArticleIdAndStockId(300, 5)
                    repo.deleteByArticleIdAndStockId(300, 5)
                    repo.existsByArticleIdAndStockId(300, 6)
                    repo.saveAll(any<List<StockTag>>())
                }
                verify(exactly = 0) { repo.deleteByArticleIdAndStockId(300, 6) }
            }
        }
    })
