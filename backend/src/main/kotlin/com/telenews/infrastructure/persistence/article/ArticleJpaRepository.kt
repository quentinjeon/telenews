package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.channel.SourceType
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

/**
 * Spring Data JPA 리포지토리: 아티클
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

    fun existsByRawMessageId(rawMessageId: Long): Boolean

    fun existsByOriginalUrl(originalUrl: String): Boolean

    fun countByStatus(status: ArticleStatus): Long

    @Query("""
        SELECT a FROM ArticleEntity a 
        WHERE a.status = 'PUBLISHED' 
        AND (a.title LIKE %:keyword% OR a.summary LIKE %:keyword% OR a.keywords LIKE %:keyword%)
    """)
    fun searchByKeyword(@Param("keyword") keyword: String, pageable: Pageable): Page<ArticleEntity>
}
