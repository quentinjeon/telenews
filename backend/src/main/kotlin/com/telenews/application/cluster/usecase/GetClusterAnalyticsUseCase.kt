package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.dto.BucketCount
import com.telenews.application.cluster.dto.CategoryBreakdown
import com.telenews.application.cluster.dto.ClusterAnalyticsSummary
import com.telenews.application.cluster.dto.ClusterTimelineResponse
import com.telenews.application.cluster.dto.StatusCount
import com.telenews.application.cluster.dto.TimelinePoint
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.cluster.ClusterStatus
import com.telenews.infrastructure.persistence.cluster.ArticleClusterJpaRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * 클러스터링 분석 대시보드 — 지나간 클러스터의 메트릭/시계열/분포 조회.
 *
 * 모든 메서드는 readOnly. 캐시는 미적용 (DEV-OPS-002 Redis 도입 시 보강).
 */
@Service
@Transactional(readOnly = true)
class GetClusterAnalyticsUseCase(
    private val clusterJpaRepository: ArticleClusterJpaRepository,
) {
    /**
     * 핵심 KPI + 상태 분포 + 멤버 분포 한 번에 반환.
     *
     * @param windowHours 평균/활성 계산에 사용할 윈도우 (기본 24h)
     */
    fun getSummary(windowHours: Long = 24L): ClusterAnalyticsSummary {
        val since = Instant.now().minus(windowHours, ChronoUnit.HOURS)

        val statusRows = clusterJpaRepository.countGroupByStatus()
        val statusMap: Map<ClusterStatus, Long> = statusRows.associate { it.getStatus() to it.getCnt() }
        val totalAll = statusMap.values.sum()

        val activeStatuses =
            setOf(
                ClusterStatus.PENDING_REVIEW,
                ClusterStatus.AUTO_PUBLISHED,
                ClusterStatus.PUBLISHED,
            )
        val activeCount = activeStatuses.sumOf { statusMap[it] ?: 0L }

        val aggr = clusterJpaRepository.aggregateSince(since)
        val totalInWindow = aggr.getTotalCount() ?: 0L
        val trustedInWindow = aggr.getTrustedCount() ?: 0L
        val trustedRatio = if (totalInWindow > 0) trustedInWindow.toDouble() / totalInWindow else 0.0

        val memberRows = clusterJpaRepository.countMemberDistribution()
        val memberDistribution =
            memberRows
                .map { BucketCount(it.getBucket(), it.getCnt()) }
                .sortedBy { bucketOrder(it.bucket) }

        return ClusterAnalyticsSummary(
            windowHours = windowHours,
            totalClusters = totalAll,
            activeClusters = activeCount,
            pendingReview = statusMap[ClusterStatus.PENDING_REVIEW] ?: 0L,
            autoPublished = statusMap[ClusterStatus.AUTO_PUBLISHED] ?: 0L,
            published = statusMap[ClusterStatus.PUBLISHED] ?: 0L,
            rejected = statusMap[ClusterStatus.REJECTED] ?: 0L,
            archived = statusMap[ClusterStatus.ARCHIVED] ?: 0L,
            avgMembers = aggr.getAvgMembers() ?: 0.0,
            avgSources = aggr.getAvgSources() ?: 0.0,
            avgTrendingScore = aggr.getAvgTrending() ?: 0.0,
            trustedSourceRatio = trustedRatio,
            statusDistribution =
                ClusterStatus.entries.map { status ->
                    StatusCount(status, status.displayName, statusMap[status] ?: 0L)
                },
            memberDistribution = memberDistribution,
        )
    }

    /**
     * 카테고리별 분포 + 발행율
     */
    fun getCategoryBreakdown(): List<CategoryBreakdown> {
        val rows = clusterJpaRepository.countGroupByCategoryAndStatus()
        val grouped: Map<ArticleCategory, Map<ClusterStatus, Long>> =
            rows
                .groupBy { it.getCategory() }
                .mapValues { (_, list) -> list.associate { it.getStatus() to it.getCnt() } }

        return ArticleCategory.entries
            .mapNotNull { category ->
                val byStatus = grouped[category] ?: return@mapNotNull null
                val total = byStatus.values.sum()
                if (total == 0L) return@mapNotNull null
                val published =
                    (byStatus[ClusterStatus.PUBLISHED] ?: 0L) +
                        (byStatus[ClusterStatus.AUTO_PUBLISHED] ?: 0L)
                CategoryBreakdown(
                    category = category,
                    categoryDisplayName = category.displayName,
                    total = total,
                    published = published,
                    pendingReview = byStatus[ClusterStatus.PENDING_REVIEW] ?: 0L,
                    rejected = byStatus[ClusterStatus.REJECTED] ?: 0L,
                    archived = byStatus[ClusterStatus.ARCHIVED] ?: 0L,
                    publishRate = if (total > 0) published.toDouble() / total else 0.0,
                )
            }.sortedByDescending { it.total }
    }

    /**
     * 신규 클러스터 시계열 + 발행 시계열 — 같은 버킷 키로 병합.
     *
     * @param windowHours 조회 윈도우
     * @param interval "HOUR" (창 ≤ 48h 권장) 또는 "DAY"
     */
    fun getTimeline(
        windowHours: Long = 168L,
        interval: String = "DAY",
    ): ClusterTimelineResponse {
        val since = Instant.now().minus(windowHours, ChronoUnit.HOURS)
        val useHour = interval.equals("HOUR", ignoreCase = true)

        val createdRows =
            if (useHour) {
                clusterJpaRepository.countCreatedHourly(since)
            } else {
                clusterJpaRepository.countCreatedDaily(since)
            }
        val publishedRows = clusterJpaRepository.countPublishedDaily(since)
        val publishedMap: Map<String, Long> = publishedRows.associate { it.getBucket() to it.getCnt() }

        val points =
            createdRows.map { row ->
                val key = row.getBucket()
                // 시간 버킷일 경우 발행 시계열은 일별이므로 prefix 매칭 (yyyy-MM-dd)
                val publishedKey = if (useHour) key.substring(0, 10) else key
                TimelinePoint(
                    bucket = key,
                    createdCount = row.getCnt(),
                    publishedCount = publishedMap[publishedKey] ?: 0L,
                )
            }
        return ClusterTimelineResponse(
            interval = if (useHour) "HOUR" else "DAY",
            windowHours = windowHours,
            points = points,
        )
    }

    private fun bucketOrder(bucket: String): Int =
        when (bucket) {
            "1" -> 0
            "2-5" -> 1
            "6-10" -> 2
            "11+" -> 3
            else -> 99
        }
}
