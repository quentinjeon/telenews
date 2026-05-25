package com.telenews.domain.stock

import com.telenews.domain.instrument.MatchMethod
import java.time.Instant

/**
 * 도메인 엔티티: 아티클-종목 태그
 * - 아티클과 종목의 연결 관계 (article_stock_tags)
 * - v1.0 확장: matchMethod, confidence (Instrument Resolution PRD)
 */
data class StockTag(
    val id: Long? = null,
    val articleId: Long,
    val stockId: Long,
    val relevance: Double = 0.5,
    val confidence: Double = 0.5,
    val matchMethod: MatchMethod = MatchMethod.AI_EXTRACT,
    val taggedBy: TagSource = TagSource.AI,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant? = null,
) {
    init {
        require(relevance in 0.0..1.0) { "관련도는 0.0~1.0 범위여야 합니다" }
        require(confidence in 0.0..1.0) { "신뢰도는 0.0~1.0 범위여야 합니다" }
    }

    companion object {
        fun create(
            articleId: Long,
            stockId: Long,
            relevance: Double = 0.5,
            confidence: Double = 0.5,
            matchMethod: MatchMethod = MatchMethod.AI_EXTRACT,
            taggedBy: TagSource = TagSource.AI,
        ): StockTag =
            StockTag(
                articleId = articleId,
                stockId = stockId,
                relevance = relevance.coerceIn(0.0, 1.0),
                confidence = confidence.coerceIn(0.0, matchMethod.maxConfidence),
                matchMethod = matchMethod,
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
