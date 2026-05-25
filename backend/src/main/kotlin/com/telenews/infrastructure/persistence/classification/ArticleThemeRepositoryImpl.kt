package com.telenews.infrastructure.persistence.classification

import com.telenews.domain.classification.ArticleTheme
import com.telenews.domain.classification.ArticleThemeRepository
import com.telenews.domain.classification.TaggedBy
import org.springframework.stereotype.Component

/**
 * ArticleThemeRepository 포트의 JPA 구현체
 */
@Component
class ArticleThemeRepositoryImpl(
    private val jpaRepository: ArticleThemeJpaRepository,
) : ArticleThemeRepository {
    override fun findByArticleId(articleId: Long): List<ArticleTheme> = jpaRepository.findAllByArticleId(articleId).map { it.toDomain() }

    override fun findByThemeId(themeId: Long): List<ArticleTheme> = jpaRepository.findAllByThemeId(themeId).map { it.toDomain() }

    override fun save(articleTheme: ArticleTheme): ArticleTheme {
        val entity = ArticleThemeEntity.fromDomain(articleTheme)
        return jpaRepository.save(entity).toDomain()
    }

    override fun saveAll(articleThemes: List<ArticleTheme>): List<ArticleTheme> =
        jpaRepository
            .saveAll(articleThemes.map { ArticleThemeEntity.fromDomain(it) })
            .map { it.toDomain() }

    override fun deleteByArticleId(articleId: Long) = jpaRepository.deleteAllByArticleId(articleId)

    override fun deleteByArticleIdAndTaggedBy(
        articleId: Long,
        taggedBy: TaggedBy,
    ) = jpaRepository.deleteAllByArticleIdAndTaggedBy(articleId, taggedBy.name)

    override fun existsByArticleIdAndThemeId(
        articleId: Long,
        themeId: Long,
    ): Boolean = jpaRepository.existsByArticleIdAndThemeId(articleId, themeId)

    override fun countByThemeId(themeId: Long): Long = jpaRepository.countByThemeId(themeId)

    override fun countDistinctArticleIds(): Long = jpaRepository.countDistinctArticleIds()
}
