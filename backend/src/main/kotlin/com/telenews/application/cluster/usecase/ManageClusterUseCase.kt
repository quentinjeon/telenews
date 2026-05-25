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
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate

@Service
class ManageClusterUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
    private val channelRepository: ChannelRepository,
    transactionManager: PlatformTransactionManager,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 대량 발행용 트랜잭션 템플릿 (페이지마다 별도 commit)
     */
    private val pageTxTemplate =
        TransactionTemplate(transactionManager).apply {
            propagationBehavior = org.springframework.transaction.TransactionDefinition.PROPAGATION_REQUIRES_NEW
            timeout = 120 // 페이지당 최대 120초 (멤버 기사 처리 포함)
        }

    /**
     * 클러스터 목록 조회 (상태/카테고리 필터)
     */
    @Transactional(readOnly = true)
    fun getClusters(
        status: ClusterStatus?,
        contentType: ContentType?,
        pageable: Pageable,
    ): Page<ClusterSummaryResponse> {
        val page =
            when {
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
        val memberResponses =
            members
                .mapNotNull { member ->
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
                        url = article.originalUrl,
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
            avgMembersPerCluster = 0.0, // 단순화: 추후 별도 쿼리로 계산
        )
    }

    /**
     * 클러스터 수동 발행
     * - 클러스터 + 모든 멤버 기사를 PUBLISHED로 전환
     */
    @Transactional
    fun publishCluster(
        clusterId: Long,
        reviewer: String,
        note: String? = null,
    ): ClusterSummaryResponse {
        val cluster =
            clusterRepository.findById(clusterId)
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
    fun rejectCluster(
        clusterId: Long,
        reviewer: String,
        reason: String,
    ): ClusterSummaryResponse {
        val cluster =
            clusterRepository.findById(clusterId)
                ?: throw IllegalArgumentException("Cluster not found: $clusterId")
        val updated = cluster.reject(reviewer, reason)
        val saved = clusterRepository.save(updated)
        log.info("클러스터 반려: clusterId={}, reviewer={}, reason={}", clusterId, reviewer, reason)
        return ClusterSummaryResponse.from(saved)
    }

    /**
     * 전체 PENDING_REVIEW 클러스터 일괄 발행 — 페이지 단위 별도 트랜잭션
     *
     * - 페이지(PAGE_SIZE)마다 별도 트랜잭션으로 커밋 → 일부 성공 보존, 락 점유 시간 단축
     * - 클러스터별로 멤버 기사 모두 PUBLISHED 전환 (가능한 것만)
     *
     * ※ @Transactional 미적용: 페이지마다 pageTxTemplate.execute 로 자체 트랜잭션 처리
     */
    fun publishAllPending(
        reviewer: String,
        note: String? = null,
    ): ClusterPublishAllResult {
        var publishedClusters = 0L
        var skippedClusters = 0L
        var failedClusters = 0L
        var publishedArticles = 0L
        val errors = mutableListOf<String>()
        val startedAt = System.currentTimeMillis()

        // 페이지 0 만 반복 — PENDING_REVIEW 가 PUBLISHED 로 빠지면서 자연 좌측 시프트
        var iteration = 0
        while (true) {
            val pageable =
                org.springframework.data.domain.PageRequest.of(
                    0,
                    PAGE_SIZE,
                    org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC,
                        "lastUpdatedAt",
                    ),
                )

            val pageResult: ClusterPageStats =
                pageTxTemplate.execute {
                    val page = clusterRepository.findByStatus(ClusterStatus.PENDING_REVIEW, pageable)
                    if (page.isEmpty) {
                        return@execute ClusterPageStats(0, 0, 0, 0, 0, emptyList())
                    }

                    var pagePublishedClusters = 0L
                    var pageSkipped = 0L
                    var pageFailed = 0L
                    var pagePublishedArticles = 0L
                    val pageErrors = mutableListOf<String>()

                    for (cluster in page.content) {
                        try {
                            val updated = cluster.publish(reviewer, note)
                            val saved = clusterRepository.save(updated)
                            pagePublishedClusters++

                            val members = memberRepository.findByClusterId(saved.id ?: continue)
                            for (member in members) {
                                val article = articleRepository.findById(member.articleId) ?: continue
                                if (article.status.isPublished()) continue
                                if (!article.status.canPublish()) continue
                                try {
                                    articleRepository.save(article.publish())
                                    pagePublishedArticles++
                                } catch (e: Exception) {
                                    pageErrors.add("articleId=${article.id}: ${e.message}")
                                }
                            }
                        } catch (e: IllegalStateException) {
                            pageSkipped++
                        } catch (e: Exception) {
                            pageFailed++
                            pageErrors.add("clusterId=${cluster.id}: ${e.message}")
                        }
                    }
                    ClusterPageStats(
                        fetched = page.content.size,
                        publishedClusters = pagePublishedClusters,
                        publishedArticles = pagePublishedArticles,
                        skipped = pageSkipped,
                        failed = pageFailed,
                        errors = pageErrors,
                    )
                } ?: ClusterPageStats(0, 0, 0, 0, 0, emptyList())

            publishedClusters += pageResult.publishedClusters
            publishedArticles += pageResult.publishedArticles
            skippedClusters += pageResult.skipped
            failedClusters += pageResult.failed
            for (err in pageResult.errors) {
                if (errors.size < MAX_ERROR_LOG) errors.add(err)
            }

            log.info(
                "클러스터 전체 발행 반복 {} 처리: fetched={}, publishedClusters={}, publishedArticles={}, skipped={}, failed={}",
                iteration,
                pageResult.fetched,
                pageResult.publishedClusters,
                pageResult.publishedArticles,
                pageResult.skipped,
                pageResult.failed,
            )

            if (pageResult.fetched == 0) break
            if (pageResult.publishedClusters == 0L && pageResult.failed == 0L) break

            iteration++
            if (iteration > MAX_PAGES) {
                log.warn("publishAllPending MAX_PAGES({}) 초과 — 조기 종료", MAX_PAGES)
                break
            }
            if (System.currentTimeMillis() - startedAt > MAX_DURATION_MS) {
                log.warn("publishAllPending MAX_DURATION_MS({}) 초과 — 조기 종료", MAX_DURATION_MS)
                break
            }
        }

        log.info(
            "클러스터 전체 발행 완료: reviewer={}, publishedClusters={}, publishedArticles={}, skipped={}, failed={}, durationMs={}",
            reviewer,
            publishedClusters,
            publishedArticles,
            skippedClusters,
            failedClusters,
            System.currentTimeMillis() - startedAt,
        )
        return ClusterPublishAllResult(
            publishedClusters = publishedClusters,
            publishedArticles = publishedArticles,
            skippedClusters = skippedClusters,
            failedClusters = failedClusters,
            errors = errors,
        )
    }

    /** 클러스터 페이지 처리 통계 (내부용) */
    private data class ClusterPageStats(
        val fetched: Int,
        val publishedClusters: Long,
        val publishedArticles: Long,
        val skipped: Long,
        val failed: Long,
        val errors: List<String>,
    )

    companion object {
        private const val PAGE_SIZE = 50
        private const val MAX_PAGES = 200
        private const val MAX_ERROR_LOG = 20
        private const val MAX_DURATION_MS = 10 * 60 * 1000L // 10분
    }
}

/**
 * 클러스터 전체 발행 결과
 */
data class ClusterPublishAllResult(
    val publishedClusters: Long,
    val publishedArticles: Long,
    val skippedClusters: Long,
    val failedClusters: Long,
    val errors: List<String>,
)
