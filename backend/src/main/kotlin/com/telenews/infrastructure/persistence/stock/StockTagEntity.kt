package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.instrument.MatchMethod
import com.telenews.domain.stock.StockTag
import com.telenews.domain.stock.TagSource
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(
    name = "article_stock_tags",
    uniqueConstraints = [UniqueConstraint(columnNames = ["article_id", "stock_id"])],
)
class StockTagEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "article_id", nullable = false)
    val articleId: Long,
    @Column(name = "stock_id", nullable = false)
    val stockId: Long,
    @Column(nullable = false)
    val relevance: Double = 0.5,
    @Enumerated(EnumType.STRING)
    @Column(name = "tagged_by", nullable = false, length = 20)
    val taggedBy: TagSource = TagSource.AI,
    @Enumerated(EnumType.STRING)
    @Column(name = "match_method", nullable = false, length = 30)
    val matchMethod: MatchMethod = MatchMethod.AI_EXTRACT,
    @Column(nullable = false)
    val confidence: Double = 0.5,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    val updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): StockTag =
        StockTag(
            id = id,
            articleId = articleId,
            stockId = stockId,
            relevance = relevance,
            confidence = confidence,
            matchMethod = matchMethod,
            taggedBy = taggedBy,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(tag: StockTag): StockTagEntity =
            StockTagEntity(
                id = tag.id,
                articleId = tag.articleId,
                stockId = tag.stockId,
                relevance = tag.relevance,
                taggedBy = tag.taggedBy,
                matchMethod = tag.matchMethod,
                confidence = tag.confidence,
                createdAt = tag.createdAt,
                updatedAt = tag.updatedAt ?: Instant.now(),
            )
    }
}
