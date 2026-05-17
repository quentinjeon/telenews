package com.telenews.domain.cluster

import com.telenews.domain.article.ContentType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import java.time.Instant

/**
 * 클러스터 Repository 포트
 */
interface ArticleClusterRepository {
    fun findById(id: Long): ArticleCluster?

    /**
     * 활성 클러스터 조회 (PENDING_REVIEW 상태 + last_updated_at이 윈도우 내)
     * - 신규 기사 흡수 후보로 사용
     */
    fun findActiveClusters(
        contentType: ContentType,
        since: Instant,
    ): List<ArticleCluster>

    fun save(cluster: ArticleCluster): ArticleCluster
    fun saveAll(clusters: List<ArticleCluster>): List<ArticleCluster>

    fun findByStatus(status: ClusterStatus, pageable: Pageable): Page<ArticleCluster>
    fun findByContentTypeAndStatus(
        contentType: ContentType,
        status: ClusterStatus,
        pageable: Pageable,
    ): Page<ArticleCluster>

    fun countByStatus(status: ClusterStatus): Long
    fun countByStatusAndContentType(status: ClusterStatus, contentType: ContentType): Long

    /**
     * 12시간 이상 신규 멤버 없는 클러스터 (자동 ARCHIVED 대상)
     */
    fun findInactiveClusters(
        cutoff: Instant,
        limit: Int = 100,
    ): List<ArticleCluster>

    /**
     * 카테고리별 트렌딩 클러스터 (멤버 N개 이상 + 시간 윈도우 내 + trendingScore DESC)
     */
    fun findTrendingByCategory(
        category: com.telenews.domain.article.ArticleCategory,
        since: Instant,
        minMembers: Int = 2,
        limit: Int = 10,
    ): List<ArticleCluster>

    /**
     * 전체 트렌딩 클러스터 (카테고리 미지정)
     */
    fun findTrendingGlobal(
        since: Instant,
        minMembers: Int = 2,
        limit: Int = 10,
    ): List<ArticleCluster>

    /**
     * 최근 활성(PENDING_REVIEW/AUTO_PUBLISHED/PUBLISHED) 클러스터 — trendingScore 재계산 대상
     */
    fun findActiveSince(
        since: Instant,
        limit: Int = 1000,
    ): List<ArticleCluster>

    fun deleteById(id: Long)
}
