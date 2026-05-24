package com.telenews.application.cluster.dto

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.cluster.ClusterStatus

/**
 * 분석 대시보드용 DTO
 */
data class ClusterAnalyticsSummary(
    val windowHours: Long,
    val totalClusters: Long,
    val activeClusters: Long,
    val pendingReview: Long,
    val autoPublished: Long,
    val published: Long,
    val rejected: Long,
    val archived: Long,
    val avgMembers: Double,
    val avgSources: Double,
    val avgTrendingScore: Double,
    val trustedSourceRatio: Double, // 0.0~1.0
    val statusDistribution: List<StatusCount>,
    val memberDistribution: List<BucketCount>,
)

data class StatusCount(
    val status: ClusterStatus,
    val statusDisplayName: String,
    val count: Long,
)

data class BucketCount(
    val bucket: String,
    val count: Long,
)

data class CategoryBreakdown(
    val category: ArticleCategory,
    val categoryDisplayName: String,
    val total: Long,
    val published: Long, // PUBLISHED + AUTO_PUBLISHED
    val pendingReview: Long,
    val rejected: Long,
    val archived: Long,
    val publishRate: Double, // published / total
)

data class TimelinePoint(
    /** ISO date or hour key — 예: "2026-05-19" 또는 "2026-05-19 14:00:00" */
    val bucket: String,
    val createdCount: Long,
    val publishedCount: Long,
)

data class ClusterTimelineResponse(
    val interval: String, // "HOUR" / "DAY"
    val windowHours: Long,
    val points: List<TimelinePoint>,
)
