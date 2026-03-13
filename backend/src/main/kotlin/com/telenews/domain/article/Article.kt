package com.telenews.domain.article

import com.telenews.domain.common.DomainException
import java.time.Instant

/**
 * 도메인 엔티티: 뉴스 아티클
 * - 텔레그램 원본 메시지를 AI가 요약/분석한 결과물
 * - 순수 Kotlin, 외부 의존성 없음
 */
data class Article(
    val id: Long? = null,
    val rawMessageId: Long,
    val channelId: Long,
    val title: String,
    val summary: String,
    val originalContent: String,
    val keywords: List<String> = emptyList(),
    val category: ArticleCategory = ArticleCategory.OTHERS,
    val importanceScore: Double = 0.0,
    val sentiment: Sentiment = Sentiment.NEUTRAL,
    val status: ArticleStatus = ArticleStatus.DRAFT,
    val publishedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    /**
     * AI 요약 결과 적용
     */
    fun applySummary(
        title: String,
        summary: String,
        keywords: List<String>,
        category: ArticleCategory,
        importanceScore: Double,
        sentiment: Sentiment,
    ): Article = copy(
        title = title,
        summary = summary,
        keywords = keywords,
        category = category,
        importanceScore = importanceScore.coerceIn(0.0, 1.0),
        sentiment = sentiment,
        status = ArticleStatus.SUMMARIZED,
        updatedAt = Instant.now(),
    )

    /**
     * 아티클 발행
     */
    fun publish(): Article {
        if (!status.canPublish()) {
            throw DomainException.ArticleAlreadyPublished(id ?: 0)
        }
        return copy(
            status = ArticleStatus.PUBLISHED,
            publishedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
    }

    /**
     * 보관 처리
     */
    fun archive(): Article = copy(
        status = ArticleStatus.ARCHIVED,
        updatedAt = Instant.now(),
    )

    /**
     * 중요도가 높은 아티클인지 확인
     */
    fun isHighImportance(): Boolean = importanceScore >= HIGH_IMPORTANCE_THRESHOLD

    companion object {
        const val HIGH_IMPORTANCE_THRESHOLD = 0.7

        /**
         * 원본 메시지로부터 초안 아티클 생성
         */
        fun createDraft(
            rawMessageId: Long,
            channelId: Long,
            originalContent: String,
        ): Article = Article(
            rawMessageId = rawMessageId,
            channelId = channelId,
            title = "",
            summary = "",
            originalContent = originalContent,
            status = ArticleStatus.DRAFT,
        )
    }
}

/**
 * 감성 분석 결과
 */
enum class Sentiment(val displayName: String) {
    POSITIVE("긍정"),
    NEGATIVE("부정"),
    NEUTRAL("중립"),
    ;

    companion object {
        fun fromString(value: String): Sentiment =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: NEUTRAL
    }
}
