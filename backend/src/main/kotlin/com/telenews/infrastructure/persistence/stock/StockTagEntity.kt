package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.StockTag
import com.telenews.domain.stock.TagSource
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(
    name = "article_stock_tags",
    uniqueConstraints = [UniqueConstraint(columnNames = ["article_id", "stock_id"])]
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

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): StockTag = StockTag(
        id = id,
        articleId = articleId,
        stockId = stockId,
        relevance = relevance,
        taggedBy = taggedBy,
        createdAt = createdAt,
    )

    companion object {
        fun fromDomain(tag: StockTag): StockTagEntity = StockTagEntity(
            id = tag.id,
            articleId = tag.articleId,
            stockId = tag.stockId,
            relevance = tag.relevance,
            taggedBy = tag.taggedBy,
            createdAt = tag.createdAt,
        )
    }
}
