package com.telenews.infrastructure.persistence.feed

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ArticleViewHistoryJpaRepository : JpaRepository<ArticleViewHistoryEntity, Long> {
    fun findByArticleIdAndViewerId(
        articleId: Long,
        viewerId: String,
    ): ArticleViewHistoryEntity?

    fun countByArticleId(articleId: Long): Long

    @Query(
        """
        SELECT h.articleId as articleId,
               SUM(h.viewCount) as totalViews,
               COUNT(DISTINCT h.viewerId) as uniqueViewers
        FROM ArticleViewHistoryEntity h
        GROUP BY h.articleId
        ORDER BY totalViews DESC
        LIMIT :limit
    """,
    )
    fun findTopArticlesByViewCount(
        @Param("limit") limit: Int,
    ): List<ArticleViewSummaryProjection>

    @Query(
        """
        SELECT a.category as category,
               SUM(h.viewCount) as totalViews,
               COUNT(DISTINCT h.articleId) as articleCount,
               AVG(h.viewCount) as avgViews
        FROM ArticleViewHistoryEntity h
        JOIN com.telenews.infrastructure.persistence.article.ArticleEntity a ON h.articleId = a.id
        GROUP BY a.category
        ORDER BY totalViews DESC
    """,
    )
    fun findViewStatsByCategory(): List<CategoryViewStatProjection>
}

interface ArticleViewSummaryProjection {
    val articleId: Long
    val totalViews: Long
    val uniqueViewers: Long
}

interface CategoryViewStatProjection {
    val category: String
    val totalViews: Long
    val articleCount: Long
    val avgViews: Double
}
