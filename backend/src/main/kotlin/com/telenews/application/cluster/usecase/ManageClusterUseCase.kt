package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.dto.ClusterDetailResponse
import com.telenews.application.cluster.dto.ClusterMemberResponse
import com.telenews.application.cluster.dto.ClusterStatsResponse
import com.telenews.application.cluster.dto.ClusterSummaryResponse
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.cluster.ClusterStatus
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Service
class ManageClusterUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
    private val channelRepository: ChannelRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 클러스터 목록 조회 (상태/카테고리 필터)
     */
    @Transactional(readOnly = true)
    fun getClusters(
        status: ClusterStatus?,
        contentType: ContentType?,
        pageable: Pageable,
    ): Page<ClusterSummaryResponse> {
        val page = when {
            status != null && contentType != null ->
                clusterRepository.findByContentTypeAndStatus(contentType, status, pageable)
            status != null ->
                clusterRepository.findByStatus(status, pageable)
            else ->
                clusterRepository.findByStatus(ClusterStatus.PENDING_REVIEW, pageable)
        }
        return page.map { ClusterSummaryResponse.from(it) }
    }

    /**
     * 클러스터 상세 (멤버 포함)
     */
    @Transactional(readOnly = true)
    fun getClusterDetail(clusterId: Long): ClusterDetailResponse? {
        val cluster = clusterRepository.findById(clusterId) ?: return null
        val members = memberRepository.findByClusterId(clusterId)
        val memberResponses = members.mapNotNull { member ->
            val article = articleRepository.findById(member.articleId) ?: return@mapNotNull null
            val channelName = channelRepository.findById(article.channelId)?.name ?: "Unknown"
            ClusterMemberResponse(
                articleId = article.id ?: 0,
                title = article.title,
                sourceName = channelName,
                publishedAt = article.publishedAt,
                importanceScore = article.importanceScore,
                similarity = member.similarity,
                isRepresentative = member.isRepresentative,
                articleStatus = article.status.name,
            )
        }.sortedByDescending { it.isRepresentative }

        return ClusterDetailResponse(
            cluster = ClusterSummaryResponse.from(cluster),
            members = memberResponses,
        )
    }

    /**
     * 클러스터 통계
     */
    @Transactional(readOnly = true)
    fun getStats(): ClusterStatsResponse {
        val pendingReview = clusterRepository.countByStatus(ClusterStatus.PENDING_REVIEW)
        val autoPublished = clusterRepository.countByStatus(ClusterStatus.AUTO_PUBLISHED)
        val published = clusterRepository.countByStatus(ClusterStatus.PUBLISHED)
        val rejected = clusterRepository.countByStatus(ClusterStatus.REJECTED)
        val archived = clusterRepository.countByStatus(ClusterStatus.ARCHIVED)

        val totalActive = pendingReview + autoPublished + published
        return ClusterStatsResponse(
            pendingReview = pendingReview,
            autoPublishedToday = autoPublished,
            publishedToday = published,
            rejected = rejected,
            archived = archived,
            totalActive = totalActive,
            avgMembersPerCluster = 0.0,  // 단순화: 추후 별도 쿼리로 계산
        )
    }

    /**
     * 클러스터 수동 발행
     * - 클러스터 + 모든 멤버 기사를 PUBLISHED로 전환
     */
    @Transactional
    fun publishCluster(clusterId: Long, reviewer: String, note: String? = null): ClusterSummaryResponse {
        val cluster = clusterRepository.findById(clusterId)
            ?: throw IllegalArgumentException("Cluster not found: $clusterId")
        val updated = cluster.publish(reviewer, note)
        val saved = clusterRepository.save(updated)

        // 멤버 기사들 발행
        val members = memberRepository.findByClusterId(clusterId)
        var publishedCount = 0
        for (member in members) {
            val article = articleRepository.findById(member.articleId) ?: continue
            if (article.status.isPublished()) continue
            if (!article.status.canPublish()) continue
            try {
                articleRepository.save(article.publish())
                publishedCount++
            } catch (e: Exception) {
                log.warn("멤버 기사 발행 실패: articleId={}, error={}", article.id, e.message)
            }
        }
        log.info("클러스터 수동 발행: clusterId={}, reviewer={}, publishedArticles={}", clusterId, reviewer, publishedCount)
        return ClusterSummaryResponse.from(saved)
    }

    /**
     * 클러스터 반려
     */
    @Transactional
    fun rejectCluster(clusterId: Long, reviewer: String, reason: String): ClusterSummaryResponse {
        val cluster = clusterRepository.findById(clusterId)
            ?: throw IllegalArgumentException("Cluster not found: $clusterId")
        val updated = cluster.reject(reviewer, reason)
        val saved = clusterRepository.save(updated)
        log.info("클러스터 반려: clusterId={}, reviewer={}, reason={}", clusterId, reviewer, reason)
        return ClusterSummaryResponse.from(saved)
    }
}
