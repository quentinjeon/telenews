package com.telenews.domain.classification

/**
 * 아티클-테마 매핑 Repository 포트 (인터페이스)
 */
interface ArticleThemeRepository {
    fun findByArticleId(articleId: Long): List<ArticleTheme>

    fun findByThemeId(themeId: Long): List<ArticleTheme>

    fun save(articleTheme: ArticleTheme): ArticleTheme

    fun saveAll(articleThemes: List<ArticleTheme>): List<ArticleTheme>

    fun deleteByArticleId(articleId: Long)

    fun deleteByArticleIdAndTaggedBy(
        articleId: Long,
        taggedBy: TaggedBy,
    )

    fun existsByArticleIdAndThemeId(
        articleId: Long,
        themeId: Long,
    ): Boolean

    fun countByThemeId(themeId: Long): Long

    /** 유니크 기사 수 — 전체 분류된 기사 수 (article_id 기준 중복 제거) */
    fun countDistinctArticleIds(): Long
}
