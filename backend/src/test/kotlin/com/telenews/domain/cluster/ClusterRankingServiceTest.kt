package com.telenews.domain.cluster

import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.doubles.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class ClusterRankingServiceTest :
    DescribeSpec({

        val baseSignals =
            ClusterSignals(
                memberCount = 5,
                velocity1h = 2,
                velocity30m = 1,
                avgMemberView24h = 100.0,
                stockImpact = 30.0,
                hasTrustedSource = true,
                sourceCount = 3,
                hoursSinceUpdate = 1.0,
            )

        describe("computeAdvancedScore — 분봉 임팩트 통합 (Area 2)") {
            it("intradayImpactScore null → 기본 점수 (영향 없음)") {
                val withoutImpact = baseSignals.copy(intradayImpactScore = null)
                val score = ClusterRankingService.computeAdvancedScore(withoutImpact, ClusterRankingWeights.DEFAULT)
                score shouldBeGreaterThan 0.0
            }

            it("intradayImpactScore 양수 → 점수 증가") {
                val baseScore =
                    ClusterRankingService.computeAdvancedScore(
                        baseSignals.copy(intradayImpactScore = null),
                        ClusterRankingWeights.DEFAULT,
                    )
                val boostedScore =
                    ClusterRankingService.computeAdvancedScore(
                        baseSignals.copy(intradayImpactScore = 1.0),
                        ClusterRankingWeights.DEFAULT,
                    )
                boostedScore shouldBeGreaterThan baseScore
            }

            it("intradayEnabled=false → impact 무시 (점수 변화 없음)") {
                val weightsOff = ClusterRankingWeights.DEFAULT.copy(intradayEnabled = false)
                val noImpact =
                    ClusterRankingService.computeAdvancedScore(
                        baseSignals.copy(intradayImpactScore = null),
                        weightsOff,
                    )
                val withImpactOff =
                    ClusterRankingService.computeAdvancedScore(
                        baseSignals.copy(intradayImpactScore = 1.0),
                        weightsOff,
                    )
                withImpactOff shouldBe noImpact
            }

            it("impactScore 가 큰 클러스터가 작은 것보다 상위") {
                val low =
                    ClusterRankingService.computeAdvancedScore(
                        baseSignals.copy(intradayImpactScore = 0.1),
                        ClusterRankingWeights.DEFAULT,
                    )
                val high =
                    ClusterRankingService.computeAdvancedScore(
                        baseSignals.copy(intradayImpactScore = 0.9),
                        ClusterRankingWeights.DEFAULT,
                    )
                high shouldBeGreaterThan low
            }

            it("recencyDecay 가 오래된 클러스터 패널티") {
                val recent =
                    ClusterRankingService.computeAdvancedScore(
                        baseSignals.copy(hoursSinceUpdate = 0.0, intradayImpactScore = 0.5),
                        ClusterRankingWeights.DEFAULT,
                    )
                val stale =
                    ClusterRankingService.computeAdvancedScore(
                        baseSignals.copy(hoursSinceUpdate = 24.0, intradayImpactScore = 0.5),
                        ClusterRankingWeights.DEFAULT,
                    )
                recent shouldBeGreaterThan stale
            }
        }
    })
