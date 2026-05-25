package com.telenews.domain.classification

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.embedding.EmbeddingStatus
import java.time.Instant

/**
 * 카테고리 anchor — 카테고리당 1개의 대표 텍스트와 임베딩 벡터
 * - anchor_text: 관리자가 편집 가능한 자유 텍스트 (50~300자 권장)
 * - anchor_embedding: bge-m3 1024차원 벡터
 * - keyword/embedding/source/ai 가중치는 점수 합산 시 사용
 */
data class CategoryAnchor(
    val id: Long? = null,
    val category: ArticleCategory,
    val displayName: String,
    val anchorText: String,
    val anchorEmbedding: FloatArray? = null,
    val embeddingStatus: EmbeddingStatus = EmbeddingStatus.PENDING,
    val embeddedAt: Instant? = null,
    val keywordWeight: Double = 0.45,
    val embeddingWeight: Double = 0.40,
    val sourceWeight: Double = 0.10,
    val aiWeight: Double = 0.05,
    val isActive: Boolean = true,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    fun updateText(newText: String): CategoryAnchor =
        copy(
            anchorText = newText,
            anchorEmbedding = null,
            embeddingStatus = EmbeddingStatus.PENDING,
            embeddedAt = null,
            updatedAt = Instant.now(),
        )

    fun updateWeights(
        keyword: Double? = null,
        embedding: Double? = null,
        source: Double? = null,
        ai: Double? = null,
    ): CategoryAnchor =
        copy(
            keywordWeight = keyword ?: keywordWeight,
            embeddingWeight = embedding ?: embeddingWeight,
            sourceWeight = source ?: sourceWeight,
            aiWeight = ai ?: aiWeight,
            updatedAt = Instant.now(),
        )

    fun applyEmbedding(vector: FloatArray): CategoryAnchor =
        copy(
            anchorEmbedding = vector,
            embeddingStatus = EmbeddingStatus.COMPLETED,
            embeddedAt = Instant.now(),
            updatedAt = Instant.now(),
        )

    fun markFailed(): CategoryAnchor =
        copy(
            embeddingStatus = EmbeddingStatus.FAILED,
            updatedAt = Instant.now(),
        )

    /** equals/hashCode를 FloatArray가 아닌 id+text 기준으로 */
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CategoryAnchor) return false
        return id == other.id && category == other.category
    }

    override fun hashCode(): Int {
        var result = id?.hashCode() ?: 0
        result = 31 * result + category.hashCode()
        return result
    }
}

/**
 * 분류 결정 주체
 */
enum class ClassifiedBy {
    NONE, // 미분류
    RULE, // 기존 KEYWORD/SOURCE 규칙만으로 결정
    EMBEDDING, // 임베딩 점수가 결정적
    HYBRID, // 키워드 + 임베딩 결합으로 결정
    AI, // Tier 3 (GPT-4o-mini) 백업으로 결정
    ADMIN_MANUAL, // 관리자가 수동 보정
    ;

    companion object {
        fun fromString(value: String?): ClassifiedBy = entries.find { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}
