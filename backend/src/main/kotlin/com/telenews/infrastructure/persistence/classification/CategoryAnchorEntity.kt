package com.telenews.infrastructure.persistence.classification

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.classification.CategoryAnchor
import com.telenews.domain.embedding.EmbeddingStatus
import com.telenews.infrastructure.persistence.cluster.ArticleClusterEntity
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "category_anchors")
class CategoryAnchorEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, unique = true)
    var category: ArticleCategory,
    @Column(name = "display_name", nullable = false, length = 50)
    var displayName: String,
    @Column(name = "anchor_text", nullable = false, columnDefinition = "TEXT")
    var anchorText: String,
    @Column(name = "anchor_embedding", columnDefinition = "LONGTEXT")
    var anchorEmbedding: String? = null,
    @Column(name = "embedding_status", nullable = false, length = 20)
    var embeddingStatus: String = "PENDING",
    @Column(name = "embedded_at")
    var embeddedAt: Instant? = null,
    @Column(name = "keyword_weight", nullable = false)
    var keywordWeight: Double = 0.45,
    @Column(name = "embedding_weight", nullable = false)
    var embeddingWeight: Double = 0.40,
    @Column(name = "source_weight", nullable = false)
    var sourceWeight: Double = 0.10,
    @Column(name = "ai_weight", nullable = false)
    var aiWeight: Double = 0.05,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): CategoryAnchor =
        CategoryAnchor(
            id = id,
            category = category,
            displayName = displayName,
            anchorText = anchorText,
            anchorEmbedding = anchorEmbedding?.let { ArticleClusterEntity.parseVector(it) },
            embeddingStatus = EmbeddingStatus.valueOf(embeddingStatus),
            embeddedAt = embeddedAt,
            keywordWeight = keywordWeight,
            embeddingWeight = embeddingWeight,
            sourceWeight = sourceWeight,
            aiWeight = aiWeight,
            isActive = isActive,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(anchor: CategoryAnchor): CategoryAnchorEntity =
            CategoryAnchorEntity(
                id = anchor.id,
                category = anchor.category,
                displayName = anchor.displayName,
                anchorText = anchor.anchorText,
                anchorEmbedding = anchor.anchorEmbedding?.let { ArticleClusterEntity.serializeVector(it) },
                embeddingStatus = anchor.embeddingStatus.name,
                embeddedAt = anchor.embeddedAt,
                keywordWeight = anchor.keywordWeight,
                embeddingWeight = anchor.embeddingWeight,
                sourceWeight = anchor.sourceWeight,
                aiWeight = anchor.aiWeight,
                isActive = anchor.isActive,
                createdAt = anchor.createdAt,
                updatedAt = anchor.updatedAt,
            )
    }
}
