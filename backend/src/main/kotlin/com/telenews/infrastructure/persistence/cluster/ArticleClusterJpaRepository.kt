package com.telenews.infrastructure.persistence.cluster

import com.telenews.domain.article.ContentType
import com.telenews.domain.cluster.ClusterStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
interface ArticleClusterJpaRepository : JpaRepository<ArticleClusterEntity, Long> {
    @Query(
        """
        SELECT c FROM ArticleClusterEntity c
        WHERE c.contentType = :contentType
          AND c.status = com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW
          AND c.lastUpdatedAt >= :since
        ORDER BY c.lastUpdatedAt DESC
    """,
    )
    fun findActiveClusters(
        @Param("contentType") contentType: ContentType,
        @Param("since") since: Instant,
    ): List<ArticleClusterEntity>

    fun findByStatus(
        status: ClusterStatus,
        pageable: Pageable,
    ): Page<ArticleClusterEntity>

    fun findByContentTypeAndStatus(
        contentType: ContentType,
        status: ClusterStatus,
        pageable: Pageable,
    ): Page<ArticleClusterEntity>

    fun countByStatus(status: ClusterStatus): Long

    fun countByStatusAndContentType(
        status: ClusterStatus,
        contentType: ContentType,
    ): Long

    @Query(
        """
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status = com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW
          AND c.lastUpdatedAt < :cutoff
        ORDER BY c.lastUpdatedAt ASC
    """,
    )
    fun findInactiveClusters(
        @Param("cutoff") cutoff: Instant,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    @Query(
        """
        SELECT c FROM ArticleClusterEntity c
        WHERE c.category = :category
          AND c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.lastUpdatedAt >= :since
          AND c.memberCount >= :minMembers
        ORDER BY c.trendingScore DESC, c.lastUpdatedAt DESC
    """,
    )
    fun findTrendingByCategory(
        @Param("category") category: com.telenews.domain.article.ArticleCategory,
        @Param("since") since: Instant,
        @Param("minMembers") minMembers: Int,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    @Query(
        """
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.lastUpdatedAt >= :since
          AND c.memberCount >= :minMembers
        ORDER BY c.trendingScore DESC, c.lastUpdatedAt DESC
    """,
    )
    fun findTrendingGlobal(
        @Param("since") since: Instant,
        @Param("minMembers") minMembers: Int,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    @Query(
        """
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.lastUpdatedAt >= :since
    """,
    )
    fun findActiveSince(
        @Param("since") since: Instant,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    /**
     * AI 헤드라인 훅 생성 대상 클러스터 조회
     * - ai_hook IS NULL 이거나, 마지막 생성 시각이 백오프 cutoff 이전
     * - 활성 상태 + 최소 멤버 수 충족
     */
    @Query(
        """
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.memberCount >= :minMembers
          AND (c.aiHook IS NULL AND (c.aiHookGeneratedAt IS NULL OR c.aiHookGeneratedAt < :backoffCutoff))
        ORDER BY c.lastUpdatedAt DESC
    """,
    )
    fun findHookPending(
        @Param("minMembers") minMembers: Int,
        @Param("backoffCutoff") backoffCutoff: Instant,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    /**
     * advanced_score 기준 top-N (카테고리 옵션, 최소 멤버 옵션)
     */
    @Query(
        """
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.lastUpdatedAt >= :since
          AND c.memberCount >= :minMembers
          AND (:category IS NULL OR c.category = :category)
        ORDER BY c.advancedScore DESC, c.lastUpdatedAt DESC
    """,
    )
    fun findTopByAdvancedScore(
        @Param("category") category: com.telenews.domain.article.ArticleCategory?,
        @Param("since") since: Instant,
        @Param("minMembers") minMembers: Int,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    /**
     * 최근 생성된(firstSeenAt > since) 활성 클러스터 — exploration 슬롯용
     */
    @Query(
        """
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.firstSeenAt >= :since
          AND (:category IS NULL OR c.category = :category)
          AND c.id NOT IN :excludeIds
        ORDER BY c.firstSeenAt DESC
    """,
    )
    fun findNewlyCreatedSince(
        @Param("category") category: com.telenews.domain.article.ArticleCategory?,
        @Param("since") since: Instant,
        @Param("excludeIds") excludeIds: Collection<Long>,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    // ===== Analytics 용 집계 쿼리 (Cluster Analytics Dashboard) =====

    /** 전체 클러스터에 대한 [status, count] 그룹화 */
    @Query(
        """
        SELECT c.status as status, COUNT(c) as cnt FROM ArticleClusterEntity c
        GROUP BY c.status
    """,
    )
    fun countGroupByStatus(): List<StatusCountRow>

    /** [category, status, count] — 카테고리별 발행율 계산용 */
    @Query(
        """
        SELECT c.category as category, c.status as status, COUNT(c) as cnt
        FROM ArticleClusterEntity c
        GROUP BY c.category, c.status
    """,
    )
    fun countGroupByCategoryAndStatus(): List<CategoryStatusCountRow>

    /** firstSeenAt 기준 시간별 신규 클러스터 카운트 */
    @Query(
        """
        SELECT FUNCTION('DATE_FORMAT', c.firstSeenAt, '%Y-%m-%d %H:00:00') as bucket, COUNT(c) as cnt
        FROM ArticleClusterEntity c
        WHERE c.firstSeenAt >= :since
        GROUP BY FUNCTION('DATE_FORMAT', c.firstSeenAt, '%Y-%m-%d %H:00:00')
        ORDER BY bucket ASC
    """,
    )
    fun countCreatedHourly(
        @Param("since") since: Instant,
    ): List<TimeBucketRow>

    /** firstSeenAt 기준 일별 신규 클러스터 카운트 */
    @Query(
        """
        SELECT FUNCTION('DATE_FORMAT', c.firstSeenAt, '%Y-%m-%d') as bucket, COUNT(c) as cnt
        FROM ArticleClusterEntity c
        WHERE c.firstSeenAt >= :since
        GROUP BY FUNCTION('DATE_FORMAT', c.firstSeenAt, '%Y-%m-%d')
        ORDER BY bucket ASC
    """,
    )
    fun countCreatedDaily(
        @Param("since") since: Instant,
    ): List<TimeBucketRow>

    /** publishedAt 기준 일별 발행 클러스터 카운트 (PUBLISHED + AUTO_PUBLISHED) */
    @Query(
        """
        SELECT FUNCTION('DATE_FORMAT', c.publishedAt, '%Y-%m-%d') as bucket, COUNT(c) as cnt
        FROM ArticleClusterEntity c
        WHERE c.publishedAt IS NOT NULL
          AND c.publishedAt >= :since
        GROUP BY FUNCTION('DATE_FORMAT', c.publishedAt, '%Y-%m-%d')
        ORDER BY bucket ASC
    """,
    )
    fun countPublishedDaily(
        @Param("since") since: Instant,
    ): List<TimeBucketRow>

    /** 멤버 수 분포 (1 / 2-5 / 6-10 / 11+) */
    @Query(
        """
        SELECT
            CASE
                WHEN c.memberCount = 1 THEN '1'
                WHEN c.memberCount BETWEEN 2 AND 5 THEN '2-5'
                WHEN c.memberCount BETWEEN 6 AND 10 THEN '6-10'
                ELSE '11+'
            END as bucket,
            COUNT(c) as cnt
        FROM ArticleClusterEntity c
        GROUP BY
            CASE
                WHEN c.memberCount = 1 THEN '1'
                WHEN c.memberCount BETWEEN 2 AND 5 THEN '2-5'
                WHEN c.memberCount BETWEEN 6 AND 10 THEN '6-10'
                ELSE '11+'
            END
        ORDER BY bucket ASC
    """,
    )
    fun countMemberDistribution(): List<MemberBucketRow>

    /** 평균 멤버 수, 평균 sourceCount, 평균 트렌딩 점수, 신뢰 매체 비율 */
    @Query(
        """
        SELECT
            AVG(c.memberCount) as avgMembers,
            AVG(c.sourceCount) as avgSources,
            AVG(c.trendingScore) as avgTrending,
            SUM(CASE WHEN c.hasTrustedSource = true THEN 1 ELSE 0 END) as trustedCount,
            COUNT(c) as totalCount
        FROM ArticleClusterEntity c
        WHERE c.lastUpdatedAt >= :since
    """,
    )
    fun aggregateSince(
        @Param("since") since: Instant,
    ): AggregateRow
}

/** JPA projection — STATUS x COUNT */
interface StatusCountRow {
    fun getStatus(): ClusterStatus

    fun getCnt(): Long
}

/** JPA projection — CATEGORY x STATUS x COUNT */
interface CategoryStatusCountRow {
    fun getCategory(): com.telenews.domain.article.ArticleCategory

    fun getStatus(): ClusterStatus

    fun getCnt(): Long
}

/** JPA projection — 시간 버킷(yyyy-MM-dd 또는 yyyy-MM-dd HH:00:00) x COUNT */
interface TimeBucketRow {
    fun getBucket(): String

    fun getCnt(): Long
}

/** JPA projection — 멤버 수 범위 버킷 x COUNT */
interface MemberBucketRow {
    fun getBucket(): String

    fun getCnt(): Long
}

/** JPA projection — 집계 메트릭 */
interface AggregateRow {
    fun getAvgMembers(): Double?

    fun getAvgSources(): Double?

    fun getAvgTrending(): Double?

    fun getTrustedCount(): Long?

    fun getTotalCount(): Long?
}

@Repository
interface ClusterMemberJpaRepository : JpaRepository<ClusterMemberEntity, Long> {
    fun findByClusterId(clusterId: Long): List<ClusterMemberEntity>

    fun findByArticleId(articleId: Long): ClusterMemberEntity?

    fun countByClusterId(clusterId: Long): Long

    fun deleteByClusterId(clusterId: Long)

    fun deleteByArticleId(articleId: Long)
}
