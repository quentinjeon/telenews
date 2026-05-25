package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.dto.DisclosureSentimentResponse
import com.telenews.application.cluster.dto.TrendingClusterResponse
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.article.DisclosureTypeWeights
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.cluster.DisclosureClusterSentimentAggregator
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * 카테고리별 트렌딩 클러스터 조회 + 메인 피드 "지금 뜨는 이슈" 데이터 제공
 *
 * 트렌딩 정의:
 * - 활성 클러스터(PENDING_REVIEW / AUTO_PUBLISHED / PUBLISHED)
 * - 최근 windowHours 이내 갱신
 * - 멤버 minMembers 이상
 * - trendingScore DESC 정렬
 */
@Service
class GetTrendingClustersUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
    private val channelRepository: ChannelRepository,
    private val disclosureDetailRepository: DisclosureDetailRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional(readOnly = true)
    fun getTrending(
        category: ArticleCategory? = null,
        windowHours: Long = DEFAULT_WINDOW_HOURS,
        minMembers: Int = DEFAULT_MIN_MEMBERS,
        limit: Int = DEFAULT_LIMIT,
    ): List<TrendingClusterResponse> {
        val since = Instant.now().minus(windowHours, ChronoUnit.HOURS)
        val clusters =
            if (category != null) {
                clusterRepository.findTrendingByCategory(category, since, minMembers, limit)
            } else {
                clusterRepository.findTrendingGlobal(since, minMembers, limit)
            }
        if (clusters.isEmpty()) return emptyList()

        return clusters.map { toResponse(it) }
    }

    /**
     * 카테고리별 트렌딩 묶음 — 메인 피드 다중 섹션
     * 반환: Map<카테고리, List<TrendingClusterResponse>>
     */
    @Transactional(readOnly = true)
    fun getTrendingByAllCategories(
        windowHours: Long = DEFAULT_WINDOW_HOURS,
        minMembers: Int = DEFAULT_MIN_MEMBERS,
        limitPerCategory: Int = 5,
    ): Map<ArticleCategory, List<TrendingClusterResponse>> {
        val since = Instant.now().minus(windowHours, ChronoUnit.HOURS)
        val whitelist = ArticleCategory.entries.filter { it.isAutoPublishWhitelist() }
        return whitelist
            .associateWith { cat ->
                clusterRepository
                    .findTrendingByCategory(cat, since, minMembers, limitPerCategory)
                    .map { toResponse(it) }
            }.filterValues { it.isNotEmpty() }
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
            trendingScore = cluster.trendingScore,
            topSourceNames = topSourceNames,
            aiHook = cluster.aiHook,
            intradayImpact =
                com.telenews.application.cluster.dto.ClusterIntradayImpactResponse
                    .from(cluster.intradayImpact),
            disclosureSentiment = aggregateDisclosureSentiment(cluster, members),
        )
    }

    /**
     * 공시 클러스터 감성 집계 (B2/B3).
     * NEWS 클러스터는 null 반환. DISCLOSURE 도 detail 데이터 없으면 null.
     */
    private fun aggregateDisclosureSentiment(
        cluster: ArticleCluster,
        members: List<com.telenews.domain.cluster.ClusterMember>,
    ): DisclosureSentimentResponse? {
        if (cluster.contentType != ContentType.DISCLOSURE) return null
        if (members.isEmpty()) return null

        val articleIds = members.map { it.articleId }
        val articlesById = articleRepository.findByIds(articleIds).associateBy { it.id }
        val detailsById = disclosureDetailRepository.findByArticleIds(articleIds).associateBy { it.articleId }
        if (detailsById.isEmpty()) return null

        val signals =
            articleIds.mapNotNull { aid ->
                val article = articlesById[aid] ?: return@mapNotNull null
                val detail = detailsById[aid] ?: return@mapNotNull null
                val typeWeight = DisclosureTypeWeights.weightFor(detail.disclosureType)
                // 가중치 = 기사 중요도 × 공시유형 multiplier
                val weight = (article.importanceScore.coerceAtLeast(0.1)) * typeWeight
                DisclosureClusterSentimentAggregator.MemberSignal(detail = detail, weight = weight)
            }

        val agg = DisclosureClusterSentimentAggregator.aggregate(signals) ?: return null
        return DisclosureSentimentResponse(
            level = agg.level.name,
            direction = agg.direction.name,
            sampleSize = agg.sampleSize,
            netSignal = agg.netSignal,
        )
    }

    companion object {
        const val DEFAULT_WINDOW_HOURS = 12L
        const val DEFAULT_MIN_MEMBERS = 2
        const val DEFAULT_LIMIT = 10
    }
}
