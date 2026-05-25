package com.telenews.infrastructure.persistence.feed

import com.telenews.domain.article.ArticleViewHistory
import com.telenews.domain.article.ArticleViewHistoryRepository
import com.telenews.domain.article.ArticleViewSummary
import com.telenews.domain.article.CategoryViewStat
import org.springframework.stereotype.Component

@Component
class ArticleViewHistoryRepositoryImpl(
    private val jpaRepository: ArticleViewHistoryJpaRepository,
) : ArticleViewHistoryRepository {
    override fun findByArticleIdAndViewerId(
        articleId: Long,
        viewerId: String,
    ): ArticleViewHistory? = jpaRepository.findByArticleIdAndViewerId(articleId, viewerId)?.toDomain()

    override fun save(history: ArticleViewHistory): ArticleViewHistory =
        jpaRepository.save(ArticleViewHistoryEntity.fromDomain(history)).toDomain()

    override fun countByArticleId(articleId: Long): Long = jpaRepository.countByArticleId(articleId)

    override fun findTopByViewCount(limit: Int): List<ArticleViewSummary> =
        jpaRepository.findTopArticlesByViewCount(limit).map {
            ArticleViewSummary(
                articleId = it.articleId,
                totalViews = it.totalViews,
                uniqueViewers = it.uniqueViewers,
            )
        }

    override fun findViewStatsByCategory(): List<CategoryViewStat> =
        jpaRepository.findViewStatsByCategory().map {
            CategoryViewStat(
                category = it.category,
                totalViews = it.totalViews,
                articleCount = it.articleCount,
                avgViews = it.avgViews,
            )
        }
}
