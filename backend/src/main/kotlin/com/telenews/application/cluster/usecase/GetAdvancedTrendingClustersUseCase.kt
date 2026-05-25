package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.dto.TrendingClusterResponse
import com.telenews.application.cluster.service.ClusterRankingWeightsProvider
import com.telenews.application.cluster.service.MmrReranker
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.cluster.ClusterRankingWeights
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * 어드밴스드 트렌딩 클러스터 조회 (Phase 2 — 새 알고리즘)
 *
 * 흐름:
 *   1. weights.enabled = false → 기존 GetTrendingClustersUseCase 위임 (backward compat)
 *   2. 활성화 시:
 *      a. top-N (TOPN_BEFORE_MMR) by advanced_score
 *      b. MMR 재정렬 (lambda) → top (limit - explorationSlot) 개 채택
 *      c. exploration slot — 최근 1h 내 신규 클러스터 explorationSlotCount 개 머지
 *      d. 동일 카테고리 + windowHours + minMembers 필터 유지
 */
@Service
class GetAdvancedTrendingClustersUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
    private val channelRepository: ChannelRepository,
    private val mmrReranker: MmrReranker,
    private val weightsProvider: ClusterRankingWeightsProvider,
    private val legacyUseCase: GetTrendingClustersUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional(readOnly = true)
    fun getTrending(
        category: ArticleCategory? = null,
        windowHours: Long = DEFAULT_WINDOW_HOURS,
        minMembers: Int = DEFAULT_MIN_MEMBERS,
        limit: Int = DEFAULT_LIMIT,
        weightsOverride: ClusterRankingWeights? = null,
    ): List<TrendingClusterResponse> {
        val weights = weightsOverride ?: weightsProvider.current()
        if (!weights.enabled) {
            return legacyUseCase.getTrending(category, windowHours, minMembers, limit)
        }

        val since = Instant.now().minus(windowHours, ChronoUnit.HOURS)
        val topN =
            clusterRepository.findTopByAdvancedScore(
                category = category,
                since = since,
                minMembers = minMembers,
                limit = weights.topNBeforeMmr.coerceAtLeast(limit),
            )
        if (topN.isEmpty()) return emptyList()

        val explorationCount = weights.explorationSlotCount.coerceIn(0, limit)
        val rankedCount = (limit - explorationCount).coerceAtLeast(1)

        val mmrRanked = mmrReranker.rerank(topN, lambda = weights.mmrLambda, k = rankedCount)

        val explorationSince = Instant.now().minus(1, ChronoUnit.HOURS)
        val excludeIds = mmrRanked.mapNotNull { it.id }
        val exploration =
            if (explorationCount > 0) {
                clusterRepository.findNewlyCreatedSince(
                    category = category,
                    since = explorationSince,
                    excludeIds = excludeIds,
                    limit = explorationCount,
                )
            } else {
                emptyList()
            }

        val combined = (mmrRanked + exploration).distinctBy { it.id }.take(limit)
        return combined.map { toResponse(it) }
    }

    private fun toResponse(cluster: ArticleCluster): TrendingClusterResponse {
        val members = memberRepository.findByClusterId(cluster.id!!)
        val representative = articleRepository.findById(cluster.representativeArticleId)
        val topSourceNames =
            members
                .asSequence()
                .take(20)
                .mapNotNull { articleRepository.findById(it.articleId)?.channelId }
                .distinct()
                .take(5)
                .mapNotNull { channelRepository.findById(it)?.name }
                .toList()

        return TrendingClusterResponse(
            id = cluster.id,
            label = cluster.label,
            representativeArticleId = cluster.representativeArticleId,
            representativeTitle = representative?.title ?: (cluster.label ?: "(제목 없음)"),
            representativeSummary = representative?.summary,
            category = cluster.category,
            categoryDisplayName = cluster.category.displayName,
            contentType = cluster.contentType,
            memberCount = cluster.memberCount,
            sourceCount = cluster.sourceCount,
            avgImportance = cluster.avgImportance,
            hasTrustedSource = cluster.hasTrustedSource,
            firstSeenAt = cluster.firstSeenAt,
            lastUpdatedAt = cluster.lastUpdatedAt,
            trendingScore = cluster.advancedScore.takeIf { it > 0 } ?: cluster.trendingScore,
            topSourceNames = topSourceNames,
            aiHook = cluster.aiHook,
            intradayImpact =
                com.telenews.application.cluster.dto.ClusterIntradayImpactResponse
                    .from(cluster.intradayImpact),
        )
    }

    companion object {
        const val DEFAULT_WINDOW_HOURS = 12L
        const val DEFAULT_MIN_MEMBERS = 2
        const val DEFAULT_LIMIT = 12
    }
}
