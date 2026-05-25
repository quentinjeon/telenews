package com.telenews.application.instrument

import com.telenews.application.instrument.service.InstrumentValidator
import com.telenews.application.instrument.service.ValidationResult
import com.telenews.domain.stock.Market
import com.telenews.domain.stock.Stock
import com.telenews.domain.stock.StockRepository
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.doubles.plusOrMinus
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify

class InstrumentValidatorTest :
    DescribeSpec({

        fun newValidator(repo: StockRepository = mockk(relaxed = true)) = InstrumentValidator(repo) to repo

        describe("InstrumentValidator.validate") {

            context("코드 정규화") {
                it("한국 6자리 숫자는 통과한다") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("005930") } returns
                        Stock(id = 1, code = "005930", name = "삼성전자", market = Market.KOSPI)

                    val result = validator.validate("005930", "삼성전자")
                    result.shouldBeInstanceOf<ValidationResult.Resolved>()
                    result.stock.code shouldBe "005930"
                }

                it("5자리 또는 7자리 숫자는 Skipped") {
                    val (validator, _) = newValidator()
                    validator.validate("12345", "X").shouldBeInstanceOf<ValidationResult.Skipped>()
                    validator.validate("1234567", "X").shouldBeInstanceOf<ValidationResult.Skipped>()
                }

                it("미국 1~5자 대문자는 통과한다") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("TSLA") } returns
                        Stock(id = 2, code = "TSLA", name = "Tesla", market = Market.NASDAQ)
                    val result = validator.validate("TSLA", "Tesla")
                    result.shouldBeInstanceOf<ValidationResult.Resolved>()
                }

                it("소문자도 trim 후 대문자로 정규화된다") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("AAPL") } returns
                        Stock(id = 3, code = "AAPL", name = "Apple", market = Market.NASDAQ)
                    val result = validator.validate("  aapl ", "Apple")
                    result.shouldBeInstanceOf<ValidationResult.Resolved>()
                    result.stock.code shouldBe "AAPL"
                }

                it("6자 알파벳은 KR로 오인되지 않고 US 정규식에도 안 맞아 Skipped") {
                    val (validator, _) = newValidator()
                    validator.validate("ABCDEF", "어떤이름").shouldBeInstanceOf<ValidationResult.Skipped>()
                }

                it("빈 문자열은 Skipped") {
                    val (validator, _) = newValidator()
                    validator.validate("   ", "X").shouldBeInstanceOf<ValidationResult.Skipped>()
                }
            }

            context("기존 종목 - 이름 매치") {
                it("이름 유사도 >= 0.9 → multiplier 1.0") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("005930") } returns
                        Stock(id = 1, code = "005930", name = "삼성전자", market = Market.KOSPI)
                    val result =
                        validator.validate("005930", "삼성전자")
                            as ValidationResult.Resolved
                    result.validationMultiplier shouldBe 1.0
                    result.autoCreated shouldBe false
                }

                it("aiName이 null이어도 기존 종목이면 multiplier 1.0") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("005930") } returns
                        Stock(id = 1, code = "005930", name = "삼성전자", market = Market.KOSPI)
                    val result =
                        validator.validate("005930", null)
                            as ValidationResult.Resolved
                    result.validationMultiplier shouldBe 1.0
                }
            }

            context("기존 종목 - 이름 mismatch") {
                it("이름 유사도 < 0.9 → multiplier 0.85") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("005930") } returns
                        Stock(id = 1, code = "005930", name = "삼성전자", market = Market.KOSPI)
                    val result =
                        validator.validate("005930", "완전히다른회사이름")
                            as ValidationResult.Resolved
                    result.validationMultiplier shouldBe 0.85
                }
            }

            context("auto-create 허용") {
                it("KR 6자리 + aiName + 미존재 → multiplier 0.75, KOSPI 디폴트, save 호출") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("999999") } returns null
                    val saved = slot<Stock>()
                    every { repo.save(capture(saved)) } answers {
                        saved.captured.copy(id = 99)
                    }

                    val result =
                        validator.validate("999999", "신규기업")
                            as ValidationResult.Resolved

                    result.autoCreated shouldBe true
                    result.validationMultiplier shouldBe 0.75
                    result.stock.id shouldBe 99
                    saved.captured.code shouldBe "999999"
                    saved.captured.name shouldBe "신규기업"
                    saved.captured.market shouldBe Market.KOSPI
                    verify(exactly = 1) { repo.save(any()) }
                }

                it("US 심볼 + aiName + 미존재 → NASDAQ 디폴트로 auto-create") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("NVDA") } returns null
                    val saved = slot<Stock>()
                    every { repo.save(capture(saved)) } answers {
                        saved.captured.copy(id = 42)
                    }

                    val result =
                        validator.validate("NVDA", "NVIDIA Corporation")
                            as ValidationResult.Resolved

                    result.autoCreated shouldBe true
                    saved.captured.market shouldBe Market.NASDAQ
                }
            }

            context("auto-create 거부") {
                it("aiName 비공백 부재 → Skipped") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("999999") } returns null
                    val result = validator.validate("999999", "  ")
                    result.shouldBeInstanceOf<ValidationResult.Skipped>()
                    verify(exactly = 0) { repo.save(any()) }
                }

                it("aiName null → Skipped") {
                    val (validator, repo) = newValidator()
                    every { repo.findByCode("999999") } returns null
                    val result = validator.validate("999999", null)
                    result.shouldBeInstanceOf<ValidationResult.Skipped>()
                }
            }

            context("Levenshtein 유사도") {
                it("동일 문자열 → 1.0") {
                    val (validator, _) = newValidator()
                    validator.levenshteinSimilarity("삼성전자", "삼성전자") shouldBe 1.0
                }
                it("완전 다른 문자열 → 낮은 값") {
                    val (validator, _) = newValidator()
                    validator.levenshteinSimilarity("ABC", "XYZ") shouldBe (0.0 plusOrMinus 0.01)
                }
                it("한 글자 차이 → 0.75") {
                    val (validator, _) = newValidator()
                    validator.levenshteinSimilarity("ABCD", "ABCE") shouldBe (0.75 plusOrMinus 0.01)
                }
            }
        }
    })
