package com.telenews.domain.agent

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.math.BigDecimal
import java.time.LocalDate

/**
 * SignalAccuracyCheck 도메인 엔티티 단위 테스트
 * - 적중 판정 규칙(decideOutcome) 검증 (BUY/SELL/HOLD × HIT/MISS/NEUTRAL)
 * - 등락률 계산 검증
 * - INSUFFICIENT_DATA 팩토리 검증
 */
class SignalAccuracyCheckTest :
    DescribeSpec({

        val evalDate = LocalDate.of(2026, 5, 17)

        describe("SignalAccuracyCheck.evaluate (factory)") {

            context("BUY 시그널") {
                it("1% 이상 상승하면 HIT 으로 기록된다") {
                    val check =
                        SignalAccuracyCheck.evaluate(
                            signalId = 1L,
                            horizon = CheckType.DAY_3,
                            signalType = SignalType.BUY,
                            signalPrice = 10_000L,
                            currentPrice = 10_150L,
                            evaluatedOn = evalDate,
                        )

                    check.outcome shouldBe OutcomeType.HIT
                    check.isAccurate shouldBe true
                    check.priceChangePct shouldBe BigDecimal("1.50")
                    check.checkPrice shouldBe 10_150L
                    check.evaluatedOn shouldBe evalDate
                    check.checkType shouldBe CheckType.DAY_3
                }

                it("1% 이상 하락하면 MISS 으로 기록된다") {
                    val check =
                        SignalAccuracyCheck.evaluate(
                            signalId = 2L,
                            horizon = CheckType.DAY_7,
                            signalType = SignalType.STRONG_BUY,
                            signalPrice = 10_000L,
                            currentPrice = 9_800L,
                            evaluatedOn = evalDate,
                        )

                    check.outcome shouldBe OutcomeType.MISS
                    check.isAccurate shouldBe false
                    check.priceChangePct shouldBe BigDecimal("-2.00")
                }

                it("등락이 ±1% 미만이면 NEUTRAL 로 기록된다") {
                    val check =
                        SignalAccuracyCheck.evaluate(
                            signalId = 3L,
                            horizon = CheckType.DAY_1,
                            signalType = SignalType.BUY,
                            signalPrice = 10_000L,
                            currentPrice = 10_050L,
                            evaluatedOn = evalDate,
                        )

                    check.outcome shouldBe OutcomeType.NEUTRAL
                    check.isAccurate shouldBe false
                    check.priceChangePct shouldBe BigDecimal("0.50")
                }
            }

            context("SELL 시그널") {
                it("1% 이상 하락하면 HIT 으로 기록된다 (방향 반대)") {
                    val check =
                        SignalAccuracyCheck.evaluate(
                            signalId = 10L,
                            horizon = CheckType.DAY_30,
                            signalType = SignalType.STRONG_SELL,
                            signalPrice = 20_000L,
                            currentPrice = 19_500L,
                            evaluatedOn = evalDate,
                        )

                    check.outcome shouldBe OutcomeType.HIT
                    check.priceChangePct shouldBe BigDecimal("-2.50")
                }

                it("1% 이상 상승하면 MISS 으로 기록된다") {
                    val check =
                        SignalAccuracyCheck.evaluate(
                            signalId = 11L,
                            horizon = CheckType.DAY_7,
                            signalType = SignalType.SELL,
                            signalPrice = 20_000L,
                            currentPrice = 20_400L,
                            evaluatedOn = evalDate,
                        )

                    check.outcome shouldBe OutcomeType.MISS
                    check.priceChangePct shouldBe BigDecimal("2.00")
                }
            }

            context("HOLD 시그널") {
                it("등락이 1% 미만이면 HIT 으로 기록된다") {
                    val check =
                        SignalAccuracyCheck.evaluate(
                            signalId = 20L,
                            horizon = CheckType.DAY_3,
                            signalType = SignalType.HOLD,
                            signalPrice = 50_000L,
                            currentPrice = 50_300L,
                            evaluatedOn = evalDate,
                        )

                    check.outcome shouldBe OutcomeType.HIT
                    check.priceChangePct shouldBe BigDecimal("0.60")
                }

                it("등락이 1% 이상이면 MISS 으로 기록된다") {
                    val check =
                        SignalAccuracyCheck.evaluate(
                            signalId = 21L,
                            horizon = CheckType.DAY_7,
                            signalType = SignalType.HOLD,
                            signalPrice = 50_000L,
                            currentPrice = 51_000L,
                            evaluatedOn = evalDate,
                        )

                    check.outcome shouldBe OutcomeType.MISS
                    check.priceChangePct shouldBe BigDecimal("2.00")
                }
            }
        }

        describe("SignalAccuracyCheck.insufficientData") {
            it("재시도 대상으로 표시되며 isAccurate=null 로 저장된다") {
                val check =
                    SignalAccuracyCheck.insufficientData(
                        signalId = 99L,
                        horizon = CheckType.DAY_1,
                        signalPrice = 0L,
                        evaluatedOn = evalDate,
                    )

                check.outcome shouldBe OutcomeType.INSUFFICIENT_DATA
                check.isAccurate shouldBe null
                check.checkPrice shouldBe null
                check.priceChangePct shouldBe null
                check.isPending() shouldBe true
                check.isEvaluated() shouldBe false
            }
        }

        describe("계산 보조") {
            it("signalPrice 가 0 이하이면 등락률은 0 으로 계산된다") {
                val pct = SignalAccuracyCheck.calculateChangePct(0L, 1000L)
                pct shouldBe BigDecimal.ZERO
            }

            it("등락률은 소수점 둘째 자리에서 반올림된다") {
                val pct = SignalAccuracyCheck.calculateChangePct(3000L, 3127L)
                pct shouldBe BigDecimal("4.23")
            }
        }

        describe("OutcomeType helper") {
            it("isHit / isMiss / isRetryable 가 올바르게 동작한다") {
                OutcomeType.HIT.isHit() shouldBe true
                OutcomeType.MISS.isMiss() shouldBe true
                OutcomeType.INSUFFICIENT_DATA.isRetryable() shouldBe true
                OutcomeType.NEUTRAL.isRetryable() shouldBe false
            }
        }

        describe("기존 evaluate(currentPrice, signalType) 하위 호환") {
            it("동일한 결과를 산출하며 outcome 도 함께 채워진다") {
                val pending =
                    SignalAccuracyCheck.createPending(
                        signalId = 1L,
                        checkType = CheckType.DAY_1,
                        signalPrice = 10_000L,
                    )

                val evaluated = pending.evaluate(currentPrice = 10_200L, signalType = SignalType.BUY)

                evaluated.outcome shouldBe OutcomeType.HIT
                evaluated.checkedAt shouldNotBe null
                evaluated.checkPrice shouldBe 10_200L
            }
        }
    })
