package com.telenews.domain.article

/**
 * 기사 열람 히스토리 Repository 포트
 */
interface ArticleViewHistoryRepository {
    fun findByArticleIdAndViewerId(
        articleId: Long,
        viewerId: String,
    ): ArticleViewHistory?

    fun save(history: ArticleViewHistory): ArticleViewHistory

    fun countByArticleId(articleId: Long): Long

    /** 인기 기사 Top N 조회 (조회수 기준) */
    fun findTopByViewCount(limit: Int): List<ArticleViewSummary>

    /** 카테고리별 열람 통계 */
    fun findViewStatsByCategory(): List<CategoryViewStat>
}

/**
 * 인기 기사 요약 (집계 VO)
 */
data class ArticleViewSummary(
    val articleId: Long,
    val totalViews: Long,
    val uniqueViewers: Long,
)

/**
 * 카테고리별 열람 통계 (집계 VO)
 */
data class CategoryViewStat(
    val category: String,
    val totalViews: Long,
    val articleCount: Long,
    val avgViews: Double,
)
