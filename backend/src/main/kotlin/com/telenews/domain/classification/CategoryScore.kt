package com.telenews.domain.classification

import com.telenews.domain.article.ArticleCategory
import java.time.Instant

/**
 * 단일 기사 × 카테고리 점수 (article_category_scores 테이블 도메인)
 */
data class CategoryScore(
    val articleId: Long,
    val category: ArticleCategory,
    val keywordScore: Double,
    val embeddingScore: Double,
    val sourceScore: Double,
    val aiScore: Double,
    val totalScore: Double,
    val rankPosition: Int,
    val classifiedAt: Instant = Instant.now(),
) {
    companion object {
        fun compute(
            articleId: Long,
            category: ArticleCategory,
            keyword: Double,
            embedding: Double,
            source: Double,
            ai: Double,
            weights: AnchorWeights,
            rankPosition: Int,
        ): CategoryScore {
            val total =
                keyword * weights.keyword +
                    embedding * weights.embedding +
                    source * weights.source +
                    ai * weights.ai
            return CategoryScore(
                articleId = articleId,
                category = category,
                keywordScore = keyword,
                embeddingScore = embedding,
                sourceScore = source,
                aiScore = ai,
                totalScore = total,
                rankPosition = rankPosition,
            )
        }
    }
}

data class AnchorWeights(
    val keyword: Double,
    val embedding: Double,
    val source: Double,
    val ai: Double,
) {
    companion object {
        fun fromAnchor(anchor: CategoryAnchor): AnchorWeights =
            AnchorWeights(
                keyword = anchor.keywordWeight,
                embedding = anchor.embeddingWeight,
                source = anchor.sourceWeight,
                ai = anchor.aiWeight,
            )

        val DEFAULT = AnchorWeights(0.45, 0.40, 0.10, 0.05)
    }
}

interface CategoryScoreRepository {
    fun saveAll(scores: List<CategoryScore>)

    fun deleteByArticleId(articleId: Long)

    fun findByArticleId(articleId: Long): List<CategoryScore>

    fun findLowConfidenceArticles(
        threshold: Double,
        limit: Int,
    ): List<Long>
}
