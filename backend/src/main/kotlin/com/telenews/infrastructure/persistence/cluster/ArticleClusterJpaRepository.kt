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

    @Query("""
        SELECT c FROM ArticleClusterEntity c
        WHERE c.contentType = :contentType
          AND c.status = com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW
          AND c.lastUpdatedAt >= :since
        ORDER BY c.lastUpdatedAt DESC
    """)
    fun findActiveClusters(
        @Param("contentType") contentType: ContentType,
        @Param("since") since: Instant,
    ): List<ArticleClusterEntity>

    fun findByStatus(status: ClusterStatus, pageable: Pageable): Page<ArticleClusterEntity>

    fun findByContentTypeAndStatus(
        contentType: ContentType,
        status: ClusterStatus,
        pageable: Pageable,
    ): Page<ArticleClusterEntity>

    fun countByStatus(status: ClusterStatus): Long

    fun countByStatusAndContentType(status: ClusterStatus, contentType: ContentType): Long

    @Query("""
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status = com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW
          AND c.lastUpdatedAt < :cutoff
        ORDER BY c.lastUpdatedAt ASC
    """)
    fun findInactiveClusters(@Param("cutoff") cutoff: Instant, pageable: Pageable): List<ArticleClusterEntity>

    @Query("""
        SELECT c FROM ArticleClusterEntity c
        WHERE c.category = :category
          AND c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.lastUpdatedAt >= :since
          AND c.memberCount >= :minMembers
        ORDER BY c.trendingScore DESC, c.lastUpdatedAt DESC
    """)
    fun findTrendingByCategory(
        @Param("category") category: com.telenews.domain.article.ArticleCategory,
        @Param("since") since: Instant,
        @Param("minMembers") minMembers: Int,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    @Query("""
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.lastUpdatedAt >= :since
          AND c.memberCount >= :minMembers
        ORDER BY c.trendingScore DESC, c.lastUpdatedAt DESC
    """)
    fun findTrendingGlobal(
        @Param("since") since: Instant,
        @Param("minMembers") minMembers: Int,
        pageable: Pageable,
    ): List<ArticleClusterEntity>

    @Query("""
        SELECT c FROM ArticleClusterEntity c
        WHERE c.status IN (com.telenews.domain.cluster.ClusterStatus.PENDING_REVIEW,
                           com.telenews.domain.cluster.ClusterStatus.AUTO_PUBLISHED,
                           com.telenews.domain.cluster.ClusterStatus.PUBLISHED)
          AND c.lastUpdatedAt >= :since
    """)
    fun findActiveSince(
        @Param("since") since: Instant,
        pageable: Pageable,
    ): List<ArticleClusterEntity>
}

@Repository
interface ClusterMemberJpaRepository : JpaRepository<ClusterMemberEntity, Long> {
    fun findByClusterId(clusterId: Long): List<ClusterMemberEntity>
    fun findByArticleId(articleId: Long): ClusterMemberEntity?
    fun countByClusterId(clusterId: Long): Long
    fun deleteByClusterId(clusterId: Long)
    fun deleteByArticleId(articleId: Long)
}
