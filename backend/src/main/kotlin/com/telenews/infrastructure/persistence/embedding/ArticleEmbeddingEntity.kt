package com.telenews.infrastructure.persistence.embedding

import com.telenews.domain.embedding.ArticleEmbedding
import com.telenews.infrastructure.persistence.cluster.ArticleClusterEntity
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 기사 임베딩 벡터
 */
@Entity
@Table(name = "article_embeddings")
class ArticleEmbeddingEntity(
    @Id
    @Column(name = "article_id")
    val articleId: Long,
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    var embedding: String,
    @Column(nullable = false, length = 50)
    var model: String,
    @Column(nullable = false)
    var dimensions: Int,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): ArticleEmbedding =
        ArticleEmbedding(
            articleId = articleId,
            embedding = ArticleClusterEntity.parseVector(embedding),
            model = model,
            dimensions = dimensions,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(e: ArticleEmbedding): ArticleEmbeddingEntity =
            ArticleEmbeddingEntity(
                articleId = e.articleId,
                embedding = ArticleClusterEntity.serializeVector(e.embedding),
                model = e.model,
                dimensions = e.dimensions,
                createdAt = e.createdAt,
            )
    }
}
