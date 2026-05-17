package com.telenews.application.cluster.dto

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ClusterMember
import com.telenews.domain.cluster.ClusterStatus
import java.time.Instant

/**
 * 클러스터 응답 DTO (목록용)
 */
data class ClusterSummaryResponse(
    val id: Long,
    val representativeArticleId: Long,
    val label: String?,
    val contentType: ContentType,
    val category: ArticleCategory,
    val categoryDisplayName: String,
    val memberCount: Int,
    val sourceCount: Int,
    val avgImportance: Double,
    val hasTrustedSource: Boolean,
    val status: ClusterStatus,
    val statusDisplayName: String,
    val firstSeenAt: Instant,
    val lastUpdatedAt: Instant,
    val publishedAt: Instant?,
    val isAutoPublishEligible: Boolean,
    val trendingScore: Double,
) {
    companion object {
        fun from(cluster: ArticleCluster): ClusterSummaryResponse = ClusterSummaryResponse(
            id = cluster.id ?: 0,
            representativeArticleId = cluster.representativeArticleId,
            label = cluster.label,
            contentType = cluster.contentType,
            category = cluster.category,
            categoryDisplayName = cluster.category.displayName,
            memberCount = cluster.memberCount,
            sourceCount = cluster.sourceCount,
            avgImportance = cluster.avgImportance,
            hasTrustedSource = cluster.hasTrustedSource,
            status = cluster.status,
            statusDisplayName = cluster.status.displayName,
            firstSeenAt = cluster.firstSeenAt,
            lastUpdatedAt = cluster.lastUpdatedAt,
            publishedAt = cluster.publishedAt,
            isAutoPublishEligible = cluster.isEligibleForAutoPublish(),
            trendingScore = cluster.trendingScore,
        )
    }
}

/**
 * 트렌딩 클러스터 응답 — 메인 피드 "지금 뜨는 이슈" 카드용
 */
data class TrendingClusterResponse(
    val id: Long,
    val label: String?,
    val representativeArticleId: Long,
    val representativeTitle: String,
    val representativeSummary: String?,
    val category: ArticleCategory,
    val categoryDisplayName: String,
    val contentType: ContentType,
    val memberCount: Int,
    val sourceCount: Int,
    val avgImportance: Double,
    val hasTrustedSource: Boolean,
    val firstSeenAt: Instant,
    val lastUpdatedAt: Instant,
    val trendingScore: Double,
    val topSourceNames: List<String>,
)

/**
 * 클러스터 멤버 응답 DTO
 */
data class ClusterMemberResponse(
    val articleId: Long,
    val title: String,
    val sourceName: String,
    val publishedAt: Instant?,
    val importanceScore: Double,
    val similarity: Double,
    val isRepresentative: Boolean,
    val articleStatus: String,
)

/**
 * 클러스터 상세 응답 DTO
 */
data class ClusterDetailResponse(
    val cluster: ClusterSummaryResponse,
    val members: List<ClusterMemberResponse>,
)

/**
 * 클러스터 통계 응답 DTO
 */
data class ClusterStatsResponse(
    val pendingReview: Long,
    val autoPublishedToday: Long,
    val publishedToday: Long,
    val rejected: Long,
    val archived: Long,
    val totalActive: Long,
    val avgMembersPerCluster: Double,
)

/**
 * 클러스터 발행 요청 DTO
 */
data class PublishClusterRequest(
    val reviewer: String,
    val note: String? = null,
)

/**
 * 클러스터 반려 요청 DTO
 */
data class RejectClusterRequest(
    val reviewer: String,
    val reason: String,
)
