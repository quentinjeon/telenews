package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.dto.TrendingClusterResponse
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMemberRepository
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
        val clusters = if (category != null) {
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
        return whitelist.associateWith { cat ->
            clusterRepository.findTrendingByCategory(cat, since, minMembers, limitPerCategory)
                .map { toResponse(it) }
        }.filterValues { it.isNotEmpty() }
    }

    private fun toResponse(cluster: ArticleCluster): TrendingClusterResponse {
        val members = memberRepository.findByClusterId(cluster.id!!)
        val representative = articleRepository.findById(cluster.representativeArticleId)
        val topSourceNames = members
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
            intradayImpact = com.telenews.application.cluster.dto.ClusterIntradayImpactResponse.from(cluster.intradayImpact),
        )
    }

    companion object {
        const val DEFAULT_WINDOW_HOURS = 12L
        const val DEFAULT_MIN_MEMBERS = 2
        const val DEFAULT_LIMIT = 10
    }
}
