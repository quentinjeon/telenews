package com.telenews.domain.embedding

import java.time.Instant

/**
 * 도메인 엔티티: 기사 임베딩 벡터
 */
data class ArticleEmbedding(
    val articleId: Long,
    val embedding: FloatArray,
    val model: String,
    val dimensions: Int = embedding.size,
    val createdAt: Instant = Instant.now(),
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ArticleEmbedding) return false
        return articleId == other.articleId
    }

    override fun hashCode(): Int = articleId.hashCode()
}

/**
 * 임베딩 상태 (articles.embedding_status)
 */
enum class EmbeddingStatus {
    PENDING,
    COMPLETED,
    FAILED,
    /** 클러스터링 후보 윈도우 밖 — 의도적으로 클러스터링 제외 (임베딩 재시도 없음) */
    SKIPPED,
    ;

    companion object {
        fun fromString(value: String): EmbeddingStatus =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: PENDING
    }
}
