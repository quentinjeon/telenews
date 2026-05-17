package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.channel.SourceType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

/**
 * Spring Data JPA 리포지토리: 아티클 (통합 콘텐츠 모델)
 */
@Repository
interface ArticleJpaRepository : JpaRepository<ArticleEntity, Long> {

    fun findAllByStatus(status: ArticleStatus, pageable: Pageable): Page<ArticleEntity>

    fun findAllByStatusIn(statuses: List<ArticleStatus>, pageable: Pageable): Page<ArticleEntity>

    fun findAllByCategoryAndStatus(
        category: ArticleCategory,
        status: ArticleStatus,
        pageable: Pageable,
    ): Page<ArticleEntity>

    fun findAllByChannelIdAndStatus(
        channelId: Long,
        status: ArticleStatus,
        pageable: Pageable,
    ): Page<ArticleEntity>

    fun findAllBySourceType(sourceType: SourceType, pageable: Pageable): Page<ArticleEntity>

    fun findAllByStatus(status: ArticleStatus): List<ArticleEntity>

    fun findAllByStatusIn(statuses: List<ArticleStatus>): List<ArticleEntity>

    @Query("""
        SELECT a FROM ArticleEntity a
        WHERE a.status = :status AND a.sourceType = :sourceType
        ORDER BY a.createdAt ASC
        LIMIT :limit
    """)
    fun findByStatusAndSourceType(
        @Param("status") status: ArticleStatus,
        @Param("sourceType") sourceType: SourceType,
        @Param("limit") limit: Int,
    ): List<ArticleEntity>

    fun existsByRawMessageId(rawMessageId: Long): Boolean

    fun existsByOriginalUrl(originalUrl: String): Boolean

    fun existsByContentHash(contentHash: String): Boolean

    fun countByStatus(status: ArticleStatus): Long

    @Query("""
        SELECT a FROM ArticleEntity a 
        WHERE a.status = 'PUBLISHED' 
        AND (a.title LIKE %:keyword% OR a.summary LIKE %:keyword% OR a.keywords LIKE %:keyword%)
    """)
    fun searchByKeyword(@Param("keyword") keyword: String, pageable: Pageable): Page<ArticleEntity>

    // 통합 콘텐츠 모델: contentType 기반 조회
    fun findAllByStatusInAndContentType(
        statuses: List<ArticleStatus>,
        contentType: ContentType,
        pageable: Pageable,
    ): Page<ArticleEntity>

    fun findAllByCategoryAndStatusIn(
        category: ArticleCategory,
        statuses: List<ArticleStatus>,
        pageable: Pageable,
    ): Page<ArticleEntity>

    fun findAllByCategoryAndContentTypeAndStatusIn(
        category: ArticleCategory,
        contentType: ContentType,
        statuses: List<ArticleStatus>,
        pageable: Pageable,
    ): Page<ArticleEntity>

    @Query("""
        SELECT a FROM ArticleEntity a 
        WHERE a.status IN :statuses 
        AND a.contentType = :contentType
        AND (a.title LIKE %:keyword% OR a.summary LIKE %:keyword% OR a.keywords LIKE %:keyword%)
    """)
    fun searchByKeywordAndContentType(
        @Param("keyword") keyword: String,
        @Param("contentType") contentType: ContentType,
        @Param("statuses") statuses: List<ArticleStatus>,
        pageable: Pageable,
    ): Page<ArticleEntity>

    @Query("""
        SELECT a FROM ArticleEntity a 
        WHERE a.status IN :statuses 
        AND (a.title LIKE %:keyword% OR a.summary LIKE %:keyword% OR a.keywords LIKE %:keyword%)
    """)
    fun searchByKeywordAndStatuses(
        @Param("keyword") keyword: String,
        @Param("statuses") statuses: List<ArticleStatus>,
        pageable: Pageable,
    ): Page<ArticleEntity>

    fun findAllByStatusAndContentType(status: ArticleStatus, contentType: ContentType, pageable: Pageable): Page<ArticleEntity>

    fun countByContentType(contentType: ContentType): Long

    fun countByStatusAndContentType(status: ArticleStatus, contentType: ContentType): Long

    // 종목 차트 × 뉴스 분석: 종목코드 + 날짜 기반 기사 조회
    @Query("""
        SELECT a FROM ArticleEntity a
        JOIN com.telenews.infrastructure.persistence.stock.StockTagEntity ast ON a.id = ast.articleId
        JOIN com.telenews.infrastructure.persistence.stock.StockEntity s ON ast.stockId = s.id
        WHERE s.code = :stockCode
        AND a.status IN :statuses
        AND FUNCTION('DATE', a.publishedAt) = :date
        AND ast.relevance >= :minRelevance
        ORDER BY a.importanceScore DESC, a.publishedAt DESC
    """)
    fun findByStockCodeAndDate(
        @Param("stockCode") stockCode: String,
        @Param("date") date: java.time.LocalDate,
        @Param("statuses") statuses: List<ArticleStatus>,
        @Param("minRelevance") minRelevance: Double,
    ): List<ArticleEntity>

    @Query("""
        SELECT a FROM ArticleEntity a
        JOIN com.telenews.infrastructure.persistence.stock.StockTagEntity ast ON a.id = ast.articleId
        JOIN com.telenews.infrastructure.persistence.stock.StockEntity s ON ast.stockId = s.id
        WHERE s.code = :stockCode
        AND a.status IN :statuses
        AND a.contentType = :contentType
        AND FUNCTION('DATE', a.publishedAt) = :date
        AND ast.relevance >= :minRelevance
        ORDER BY a.importanceScore DESC, a.publishedAt DESC
    """)
    fun findByStockCodeAndDateAndContentType(
        @Param("stockCode") stockCode: String,
        @Param("date") date: java.time.LocalDate,
        @Param("contentType") contentType: ContentType,
        @Param("statuses") statuses: List<ArticleStatus>,
        @Param("minRelevance") minRelevance: Double,
    ): List<ArticleEntity>

    // 자동 발행 대상 조회: SUMMARIZED 상태의 NEWS_OUTLET 기사
    @Query("""
        SELECT a FROM ArticleEntity a
        WHERE a.status = 'SUMMARIZED'
        AND a.sourceType = 'NEWS_OUTLET'
        AND a.contentType = 'NEWS'
        ORDER BY a.importanceScore DESC, a.createdAt ASC
        LIMIT :limit
    """)
    fun findSummarizedNewsOutletArticles(@Param("limit") limit: Int): List<ArticleEntity>

    // 조회수 최댓값
    @Query("SELECT COALESCE(MAX(a.viewCount), 0) FROM ArticleEntity a WHERE a.status IN :statuses")
    fun findMaxViewCount(@Param("statuses") statuses: List<ArticleStatus>): Int

    // 인기 기사 Top N (조회수 기준)
    @Query("""
        SELECT a FROM ArticleEntity a
        WHERE a.status IN :statuses
        ORDER BY a.viewCount DESC, a.publishedAt DESC
        LIMIT :limit
    """)
    fun findTopByViewCount(
        @Param("statuses") statuses: List<ArticleStatus>,
        @Param("limit") limit: Int,
    ): List<ArticleEntity>

    // 콘텐츠 생성 소스 후보 조회 (LATEST_N 모드)
    @Query("""
        SELECT a FROM ArticleEntity a
        WHERE a.status IN :statuses
        AND (:contentType IS NULL OR a.contentType = :contentType)
        AND (:category IS NULL OR a.category = :category)
        AND a.importanceScore >= :minImportanceScore
        AND a.publishedAt >= :cutoffAt
        ORDER BY a.importanceScore DESC, a.publishedAt DESC
    """)
    fun findForContentGeneration(
        @Param("contentType") contentType: ContentType?,
        @Param("category") category: ArticleCategory?,
        @Param("minImportanceScore") minImportanceScore: Double,
        @Param("cutoffAt") cutoffAt: java.time.Instant,
        @Param("statuses") statuses: List<ArticleStatus>,
    ): List<ArticleEntity>

    // ===== 클러스터링 (Phase 4.8) =====

    /**
     * 임베딩 대기 중인 SUMMARIZED 기사 조회
     * - embedding_status = PENDING
     * - status IN (SUMMARIZED, AUTO_PUBLISHED, REVIEW_PENDING) — 발행 후에도 임베딩 가능
     */
    @Query("""
        SELECT a FROM ArticleEntity a
        WHERE a.embeddingStatus = 'PENDING'
          AND a.status IN ('SUMMARIZED', 'AUTO_PUBLISHED', 'REVIEW_PENDING', 'PUBLISHED')
        ORDER BY a.createdAt ASC
        LIMIT :limit
    """)
    fun findPendingEmbeddingArticles(@Param("limit") limit: Int): List<ArticleEntity>

    /**
     * 임베딩 완료/실패 상태 직접 업데이트
     */
    @Modifying
    @Transactional
    @Query("UPDATE ArticleEntity a SET a.embeddingStatus = :status WHERE a.id = :articleId")
    fun updateEmbeddingStatus(
        @Param("articleId") articleId: Long,
        @Param("status") status: com.telenews.domain.embedding.EmbeddingStatus,
    ): Int

    /**
     * 클러스터 ID 업데이트
     */
    @Modifying
    @Transactional
    @Query("UPDATE ArticleEntity a SET a.clusterId = :clusterId WHERE a.id = :articleId")
    fun updateClusterId(@Param("articleId") articleId: Long, @Param("clusterId") clusterId: Long?): Int

    /**
     * 클러스터링 대기 중인 기사 조회
     * - embedding_status = COMPLETED, cluster_id IS NULL
     * - 발행되었거나 검토 대기 중인 기사 모두
     */
    @Query("""
        SELECT a FROM ArticleEntity a
        WHERE a.embeddingStatus = 'COMPLETED'
          AND a.clusterId IS NULL
          AND a.status IN ('SUMMARIZED', 'AUTO_PUBLISHED', 'REVIEW_PENDING', 'PUBLISHED')
        ORDER BY a.createdAt ASC
        LIMIT :limit
    """)
    fun findUnclusteredArticles(@Param("limit") limit: Int): List<ArticleEntity>

    // ===== 하이브리드 분류 (Phase 4.9) =====

    /**
     * 분류 대기 기사 — 임베딩 완료 + 분류 미수행 또는 OTHERS
     */
    @Query("""
        SELECT a.id FROM ArticleEntity a
        WHERE a.embeddingStatus = 'COMPLETED'
          AND (a.classifiedBy = 'NONE' OR a.category = com.telenews.domain.article.ArticleCategory.OTHERS)
          AND a.status IN ('SUMMARIZED', 'AUTO_PUBLISHED', 'REVIEW_PENDING', 'PUBLISHED')
        ORDER BY a.createdAt DESC
        LIMIT :limit
    """)
    fun findPendingHybridClassificationIds(@Param("limit") limit: Int): List<Long>

    /**
     * 전체 재분류 대상 — 임베딩 완료된 모든 기사 (시간 역순)
     */
    @Query("""
        SELECT a.id FROM ArticleEntity a
        WHERE a.embeddingStatus = 'COMPLETED'
          AND a.status IN ('SUMMARIZED', 'AUTO_PUBLISHED', 'REVIEW_PENDING', 'PUBLISHED', 'ON_HOLD')
        ORDER BY a.createdAt DESC
    """)
    fun findAllReclassifyTargetIds(): List<Long>
}
