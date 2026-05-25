package com.telenews.infrastructure.persistence.classification

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

/**
 * ArticleTheme Spring Data JPA Repository
 */
interface ArticleThemeJpaRepository : JpaRepository<ArticleThemeEntity, Long> {
    fun findAllByArticleId(articleId: Long): List<ArticleThemeEntity>

    fun findAllByThemeId(themeId: Long): List<ArticleThemeEntity>

    fun deleteAllByArticleId(articleId: Long)

    fun deleteAllByArticleIdAndTaggedBy(
        articleId: Long,
        taggedBy: String,
    )

    fun existsByArticleIdAndThemeId(
        articleId: Long,
        themeId: Long,
    ): Boolean

    fun countByThemeId(themeId: Long): Long

    /** 유니크 기사 수: article_themes에 존재하는 기사 중 중복 제거한 수 */
    @Query("SELECT COUNT(DISTINCT e.articleId) FROM ArticleThemeEntity e")
    fun countDistinctArticleIds(): Long
}
