package com.telenews.application.feed.usecase

import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleViewHistoryRepository
import com.telenews.domain.article.CategoryViewStat
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 피드 통계 조회 UseCase
 * - 인기 기사 Top 10, 카테고리별 통계, 자동 발행 현황
 */
@Service
@Transactional(readOnly = true)
class GetFeedStatsUseCase(
    private val articleRepository: ArticleRepository,
    private val viewHistoryRepository: ArticleViewHistoryRepository,
) {
    fun getStats(): FeedStatsResponse {
        val topArticles = articleRepository.findTopByViewCount(10)
        val categoryStats = viewHistoryRepository.findViewStatsByCategory()

        return FeedStatsResponse(
            topArticles =
                topArticles.map {
                    TopArticleItem(
                        articleId = it.id ?: 0,
                        title = it.title,
                        viewCount = it.viewCount,
                        importanceScore = it.importanceScore,
                        category = it.category.name,
                        publishedAt = it.publishedAt,
                    )
                },
            categoryStats = categoryStats,
            generatedAt = Instant.now(),
        )
    }
}

data class FeedStatsResponse(
    val topArticles: List<TopArticleItem>,
    val categoryStats: List<CategoryViewStat>,
    val generatedAt: Instant,
)

data class TopArticleItem(
    val articleId: Long,
    val title: String,
    val viewCount: Int,
    val importanceScore: Double,
    val category: String,
    val publishedAt: Instant?,
)
