package com.telenews.infrastructure.persistence.classification

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.classification.CategoryScore
import com.telenews.domain.classification.CategoryScoreRepository
import jakarta.persistence.*
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Component
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.io.Serializable
import java.time.Instant

@Embeddable
class ArticleCategoryScoreId(
    @Column(name = "article_id", nullable = false)
    var articleId: Long = 0,
    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    var category: ArticleCategory = ArticleCategory.OTHERS,
) : Serializable {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ArticleCategoryScoreId) return false
        return articleId == other.articleId && category == other.category
    }

    override fun hashCode(): Int = (articleId.hashCode() * 31) + category.hashCode()
}

@Entity
@Table(name = "article_category_scores")
class ArticleCategoryScoreEntity(
    @EmbeddedId
    var pk: ArticleCategoryScoreId = ArticleCategoryScoreId(),
    @Column(name = "keyword_score", nullable = false)
    var keywordScore: Double = 0.0,
    @Column(name = "embedding_score", nullable = false)
    var embeddingScore: Double = 0.0,
    @Column(name = "source_score", nullable = false)
    var sourceScore: Double = 0.0,
    @Column(name = "ai_score", nullable = false)
    var aiScore: Double = 0.0,
    @Column(name = "total_score", nullable = false)
    var totalScore: Double = 0.0,
    @Column(name = "rank_position", nullable = false)
    var rankPosition: Int = 0,
    @Column(name = "classified_at", nullable = false)
    var classifiedAt: Instant = Instant.now(),
) {
    fun toDomain(): CategoryScore =
        CategoryScore(
            articleId = pk.articleId,
            category = pk.category,
            keywordScore = keywordScore,
            embeddingScore = embeddingScore,
            sourceScore = sourceScore,
            aiScore = aiScore,
            totalScore = totalScore,
            rankPosition = rankPosition,
            classifiedAt = classifiedAt,
        )

    companion object {
        fun fromDomain(score: CategoryScore): ArticleCategoryScoreEntity =
            ArticleCategoryScoreEntity(
                pk = ArticleCategoryScoreId(articleId = score.articleId, category = score.category),
                keywordScore = score.keywordScore,
                embeddingScore = score.embeddingScore,
                sourceScore = score.sourceScore,
                aiScore = score.aiScore,
                totalScore = score.totalScore,
                rankPosition = score.rankPosition,
                classifiedAt = score.classifiedAt,
            )
    }
}

@Repository
interface ArticleCategoryScoreJpaRepository : JpaRepository<ArticleCategoryScoreEntity, ArticleCategoryScoreId> {
    @Modifying
    @Transactional
    @Query("DELETE FROM ArticleCategoryScoreEntity s WHERE s.pk.articleId = :articleId")
    fun deleteByArticleId(
        @Param("articleId") articleId: Long,
    )

    @Query("SELECT s FROM ArticleCategoryScoreEntity s WHERE s.pk.articleId = :articleId ORDER BY s.rankPosition ASC")
    fun findByArticleId(
        @Param("articleId") articleId: Long,
    ): List<ArticleCategoryScoreEntity>

    @Query(
        """
        SELECT s.pk.articleId FROM ArticleCategoryScoreEntity s
        WHERE s.rankPosition = 1 AND s.totalScore < :threshold
        ORDER BY s.totalScore ASC
    """,
    )
    fun findLowConfidenceArticleIds(
        @Param("threshold") threshold: Double,
        pageable: org.springframework.data.domain.Pageable,
    ): List<Long>
}

@Component
class CategoryScoreRepositoryImpl(
    private val jpa: ArticleCategoryScoreJpaRepository,
) : CategoryScoreRepository {
    override fun saveAll(scores: List<CategoryScore>) {
        if (scores.isEmpty()) return
        jpa.saveAll(scores.map { ArticleCategoryScoreEntity.fromDomain(it) })
    }

    override fun deleteByArticleId(articleId: Long) {
        jpa.deleteByArticleId(articleId)
    }

    override fun findByArticleId(articleId: Long): List<CategoryScore> = jpa.findByArticleId(articleId).map { it.toDomain() }

    override fun findLowConfidenceArticles(
        threshold: Double,
        limit: Int,
    ): List<Long> =
        jpa.findLowConfidenceArticleIds(
            threshold,
            org.springframework.data.domain.PageRequest
                .of(0, limit),
        )
}
