package com.telenews.domain.article

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class DisclosureTypeWeightsTest :
    DescribeSpec({

        describe("DisclosureTypeWeights.weightFor") {
            it("합병/분할은 가장 높은 가중치") {
                DisclosureTypeWeights.weightFor("합병/분할") shouldBe 1.8
            }

            it("정기보고서는 낮은 가중치") {
                DisclosureTypeWeights.weightFor("정기보고서") shouldBe 0.7
            }

            it("미매칭 유형은 default 1.0") {
                DisclosureTypeWeights.weightFor("듣보잡공시") shouldBe DisclosureTypeWeights.DEFAULT_WEIGHT
            }

            it("null/blank 는 default") {
                DisclosureTypeWeights.weightFor(null) shouldBe DisclosureTypeWeights.DEFAULT_WEIGHT
                DisclosureTypeWeights.weightFor("") shouldBe DisclosureTypeWeights.DEFAULT_WEIGHT
                DisclosureTypeWeights.weightFor("   ") shouldBe DisclosureTypeWeights.DEFAULT_WEIGHT
            }
        }

        describe("DisclosureTypeWeights.directionHintFor") {
            it("자사주는 UP") {
                DisclosureTypeWeights.directionHintFor("자사주") shouldBe "UP"
            }
            it("전환증권은 DOWN (dilutive)") {
                DisclosureTypeWeights.directionHintFor("전환증권") shouldBe "DOWN"
            }
            it("정기보고서는 NEUTRAL") {
                DisclosureTypeWeights.directionHintFor("정기보고서") shouldBe "NEUTRAL"
            }
            it("증자는 방향 불명 (null)") {
                DisclosureTypeWeights.directionHintFor("증자") shouldBe null
            }
            it("null 입력은 null") {
                DisclosureTypeWeights.directionHintFor(null) shouldBe null
            }
        }

        describe("DisclosureTypeWeights.impactLevelFor") {
            it("합병/분할/공개매수/최대주주변경/증자는 HIGH") {
                DisclosureTypeWeights.impactLevelFor("합병/분할") shouldBe "HIGH"
                DisclosureTypeWeights.impactLevelFor("공개매수") shouldBe "HIGH"
                DisclosureTypeWeights.impactLevelFor("최대주주변경") shouldBe "HIGH"
                DisclosureTypeWeights.impactLevelFor("증자") shouldBe "HIGH"
            }
            it("실적공시/주요사항/배당은 MEDIUM") {
                DisclosureTypeWeights.impactLevelFor("실적공시") shouldBe "MEDIUM"
                DisclosureTypeWeights.impactLevelFor("주요사항") shouldBe "MEDIUM"
                DisclosureTypeWeights.impactLevelFor("배당") shouldBe "MEDIUM"
            }
            it("정기보고서/감사보고서/기타는 LOW") {
                DisclosureTypeWeights.impactLevelFor("정기보고서") shouldBe "LOW"
                DisclosureTypeWeights.impactLevelFor("감사보고서") shouldBe "LOW"
                DisclosureTypeWeights.impactLevelFor("기타") shouldBe "LOW"
            }
            it("미매칭/null 은 null") {
                DisclosureTypeWeights.impactLevelFor("듣보잡공시") shouldBe null
                DisclosureTypeWeights.impactLevelFor(null) shouldBe null
            }
        }
    })
