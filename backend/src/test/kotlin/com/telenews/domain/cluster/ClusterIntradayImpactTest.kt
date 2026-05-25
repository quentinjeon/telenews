package com.telenews.domain.cluster

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.shouldBe

class ClusterIntradayImpactTest :
    DescribeSpec({

        describe("ClusterIntradayImpact.directionOf") {
            it("가격 변화 ≥1% AND 양수 → UP") {
                ClusterIntradayImpact.directionOf(priceChangePct = 2.5, volumeAmplification = 1.0) shouldBe ImpactDirection.UP
            }

            it("가격 변화 ≤-1% → DOWN") {
                ClusterIntradayImpact.directionOf(priceChangePct = -3.0, volumeAmplification = 5.0) shouldBe ImpactDirection.DOWN
            }

            it("가격 |0.5%| + 거래량 1.5배 → NEUTRAL (둘 다 flat)") {
                ClusterIntradayImpact.directionOf(priceChangePct = 0.5, volumeAmplification = 1.5) shouldBe ImpactDirection.NEUTRAL
            }

            it("가격은 flat 하지만 거래량 5배 → 가격 부호 우선 (양수 → UP)") {
                ClusterIntradayImpact.directionOf(priceChangePct = 0.3, volumeAmplification = 5.0) shouldBe ImpactDirection.UP
            }

            it("정확히 0% 가격 + 거래량 폭증 → UP (priceChange >= 0 fallback)") {
                ClusterIntradayImpact.directionOf(priceChangePct = 0.0, volumeAmplification = 10.0) shouldBe ImpactDirection.UP
            }
        }

        describe("ImpactDirection.fromString") {
            it("대소문자 무시 매칭") {
                ImpactDirection.fromString("up") shouldBe ImpactDirection.UP
                ImpactDirection.fromString("DOWN") shouldBe ImpactDirection.DOWN
                ImpactDirection.fromString("Neutral") shouldBe ImpactDirection.NEUTRAL
            }
            it("미매칭/null → null") {
                ImpactDirection.fromString("FOO") shouldBe null
                ImpactDirection.fromString(null) shouldBe null
            }
        }
    })
