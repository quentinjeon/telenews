package com.telenews.domain.cluster

import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.cluster.DisclosureClusterSentimentAggregator.Direction
import com.telenews.domain.cluster.DisclosureClusterSentimentAggregator.Level
import com.telenews.domain.cluster.DisclosureClusterSentimentAggregator.MemberSignal
import io.kotest.core.spec.style.DescribeSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

class DisclosureClusterSentimentAggregatorTest :
    DescribeSpec({

        fun detail(
            level: String?,
            direction: String?,
            articleId: Long = 1L,
        ): DisclosureDetail =
            DisclosureDetail.create(
                articleId = articleId,
                dartRceptNo = "RCEPT_$articleId",
                impactLevel = level,
                impactDirection = direction,
            )

        fun signal(
            level: String?,
            direction: String?,
            weight: Double = 1.0,
            articleId: Long = 1L,
        ): MemberSignal = MemberSignal(detail = detail(level, direction, articleId), weight = weight)

        describe("aggregate") {

            it("멤버가 없으면 null 반환") {
                DisclosureClusterSentimentAggregator.aggregate(emptyList()).shouldBeNull()
            }

            it("UP 우세 — direction = UP, level = HIGH 한 건 있으면 HIGH") {
                val signals =
                    listOf(
                        signal(level = "HIGH", direction = "UP", weight = 2.0, articleId = 1),
                        signal(level = "MEDIUM", direction = "UP", weight = 1.0, articleId = 2),
                        signal(level = "LOW", direction = "NEUTRAL", weight = 0.5, articleId = 3),
                    )
                val result = DisclosureClusterSentimentAggregator.aggregate(signals)!!
                result.direction shouldBe Direction.UP
                result.level shouldBe Level.HIGH
                result.sampleSize shouldBe 3
            }

            it("DOWN 우세 — direction = DOWN") {
                val signals =
                    listOf(
                        signal(level = "MEDIUM", direction = "DOWN", weight = 2.0, articleId = 1),
                        signal(level = "MEDIUM", direction = "DOWN", weight = 1.5, articleId = 2),
                        signal(level = "LOW", direction = "UP", weight = 0.5, articleId = 3),
                    )
                val result = DisclosureClusterSentimentAggregator.aggregate(signals)!!
                result.direction shouldBe Direction.DOWN
                result.level shouldBe Level.MEDIUM
            }

            it("순신호가 NEUTRAL_BAND 미만이면 NEUTRAL") {
                val signals =
                    listOf(
                        signal(level = "LOW", direction = "UP", weight = 0.6, articleId = 1),
                        signal(level = "LOW", direction = "DOWN", weight = 0.5, articleId = 2),
                    )
                val result = DisclosureClusterSentimentAggregator.aggregate(signals)!!
                result.direction shouldBe Direction.NEUTRAL
                result.level shouldBe Level.LOW
            }

            it("direction 정보가 모두 null이면 NEUTRAL") {
                val signals =
                    listOf(
                        signal(level = "MEDIUM", direction = null, weight = 1.0, articleId = 1),
                        signal(level = "LOW", direction = null, weight = 1.0, articleId = 2),
                    )
                val result = DisclosureClusterSentimentAggregator.aggregate(signals)!!
                result.direction shouldBe Direction.NEUTRAL
                result.level shouldBe Level.MEDIUM
            }

            it("level 정보가 모두 null이면 fallback LOW") {
                val signals =
                    listOf(
                        signal(level = null, direction = "UP", weight = 1.0, articleId = 1),
                    )
                val result = DisclosureClusterSentimentAggregator.aggregate(signals)!!
                result.level shouldBe Level.LOW
                result.direction shouldBe Direction.UP
            }
        }
    })
