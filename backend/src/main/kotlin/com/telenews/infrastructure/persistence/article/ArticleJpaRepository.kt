package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.channel.SourceType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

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
}
