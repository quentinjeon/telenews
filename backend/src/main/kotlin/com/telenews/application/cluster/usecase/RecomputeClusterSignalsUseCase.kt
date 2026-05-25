package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.service.ClusterRankingWeightsProvider
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.cluster.ClusterRankingService
import com.telenews.domain.cluster.ClusterSignals
import com.telenews.domain.stock.StockTagRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/**
 * 클러스터 시그널(velocity, CTR, stock_impact, advanced_score) 재계산 UseCase
 *
 * 5분 주기 배치로 실행:
 *   1. 활성 클러스터 (status active, lastUpdatedAt >= lookback) 로드
 *   2. 각 클러스터마다:
 *      - velocity_1h / velocity_30m: 멤버 joined_at 기준 카운트
 *      - avg_member_view_24h: 멤버 기사 view_count 평균 (publishedAt 24h 윈도우)
 *      - stock_impact_score: 멤버 기사의 max(relevance) × |importance| 합산 × 10
 *      - advanced_score: ClusterRankingService 호출
 *   3. cluster.withSignals(...) → save
 */
@Service
class RecomputeClusterSignalsUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
    private val stockTagRepository: StockTagRepository,
    private val weightsProvider: ClusterRankingWeightsProvider,
    private val intradayImpactUseCase: RecomputeClusterIntradayImpactUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun execute(
        lookbackHours: Long = DEFAULT_LOOKBACK_HOURS,
        batchSize: Int = DEFAULT_BATCH_SIZE,
    ): Result {
        val since = Instant.now().minus(lookbackHours, ChronoUnit.HOURS)
        val clusters = clusterRepository.findActiveSince(since, batchSize)
        if (clusters.isEmpty()) return Result(scanned = 0, updated = 0)

        val weights = weightsProvider.current()
        val now = Instant.now()
        val viewWindow = now.minus(24, ChronoUnit.HOURS)
        val vel1hCutoff = now.minus(1, ChronoUnit.HOURS)
        val vel30mCutoff = now.minus(30, ChronoUnit.MINUTES)

        var updated = 0
        for (cluster in clusters) {
            val cid = cluster.id ?: continue
            try {
                val members = memberRepository.findByClusterId(cid)
                if (members.isEmpty()) continue

                val velocity1h = members.count { it.joinedAt.isAfter(vel1hCutoff) }
                val velocity30m = members.count { it.joinedAt.isAfter(vel30mCutoff) }

                val articleIds = members.map { it.articleId }
                val articles = articleRepository.findByIds(articleIds)

                val recentArticles =
                    articles.filter {
                        val ts = it.publishedAt ?: it.createdAt
                        ts.isAfter(viewWindow)
                    }
                val avgView =
                    if (recentArticles.isNotEmpty()) {
                        recentArticles.map { it.viewCount }.average()
                    } else {
                        0.0
                    }

                val tags = stockTagRepository.findByArticleIds(articleIds)
                val tagsByArticle = tags.groupBy { it.articleId }
                val stockImpact =
                    articles.sumOf { a ->
                        val maxRel = tagsByArticle[a.id]?.maxOfOrNull { it.relevance } ?: 0.0
                        maxRel * abs(a.importanceScore)
                    } * STOCK_IMPACT_SCALE

                val hoursSince = Duration.between(cluster.lastUpdatedAt, now).toMinutes() / 60.0

                // 분봉 임팩트 — fresh 재계산 (DB 캐시만 사용, 외부 API 없음)
                val freshIntraday =
                    intradayImpactUseCase.computeForCluster(
                        cluster = cluster,
                        priceWeight = weights.intradayPriceWeight,
                        volumeWeight = weights.intradayVolumeWeight,
                    )
                val effectiveIntraday = freshIntraday ?: cluster.intradayImpact

                val signals =
                    ClusterSignals(
                        memberCount = cluster.memberCount,
                        velocity1h = velocity1h,
                        velocity30m = velocity30m,
                        avgMemberView24h = avgView,
                        stockImpact = stockImpact,
                        hasTrustedSource = cluster.hasTrustedSource,
                        sourceCount = cluster.sourceCount,
                        hoursSinceUpdate = hoursSince,
                        intradayImpactScore = effectiveIntraday?.impactScore,
                    )
                val advanced = ClusterRankingService.computeAdvancedScore(signals, weights)

                val updatedCluster =
                    cluster
                        .withSignals(
                            velocity1h = velocity1h,
                            velocity30m = velocity30m,
                            avgMemberView24h = avgView,
                            stockImpactScore = stockImpact,
                            advancedScore = advanced,
                        ).let { if (freshIntraday != null) it.withIntradayImpact(freshIntraday) else it }

                clusterRepository.save(updatedCluster)
                updated++
            } catch (e: Exception) {
                log.warn("클러스터 시그널 재계산 실패 [clusterId={}]: {}", cid, e.message)
            }
        }

        if (updated > 0) {
            log.info("클러스터 시그널 재계산: scanned={}, updated={}", clusters.size, updated)
        }
        return Result(scanned = clusters.size, updated = updated)
    }

    data class Result(
        val scanned: Int,
        val updated: Int,
    )

    companion object {
        const val DEFAULT_LOOKBACK_HOURS = 48L
        const val DEFAULT_BATCH_SIZE = 1000
        const val STOCK_IMPACT_SCALE = 10.0
    }
}
