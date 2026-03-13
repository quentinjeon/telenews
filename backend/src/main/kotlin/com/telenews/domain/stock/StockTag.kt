package com.telenews.domain.stock

import java.time.Instant

/**
 * 도메인 엔티티: 아티클-종목 태그
 * - 아티클과 종목의 연결 관계
 */
data class StockTag(
    val id: Long? = null,
    val articleId: Long,
    val stockId: Long,
    val relevance: Double = 0.5,
    val taggedBy: TagSource = TagSource.AI,
    val createdAt: Instant = Instant.now(),
) {
    init {
        require(relevance in 0.0..1.0) { "관련도는 0.0~1.0 범위여야 합니다" }
    }

    companion object {
        fun create(
            articleId: Long,
            stockId: Long,
            relevance: Double = 0.5,
            taggedBy: TagSource = TagSource.AI,
        ): StockTag = StockTag(
            articleId = articleId,
            stockId = stockId,
            relevance = relevance.coerceIn(0.0, 1.0),
            taggedBy = taggedBy,
        )
    }
}

/**
 * 태그 출처
 */
enum class TagSource {
    AI,
    ADMIN,
}
