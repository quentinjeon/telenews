package com.telenews.domain.article

import com.telenews.domain.channel.SourceType
import com.telenews.domain.common.DomainException
import java.time.Instant

/**
 * 도메인 엔티티: 뉴스 아티클
 * - 텔레그램/신문사 원본을 AI가 요약/분석한 결과물
 * - 순수 Kotlin, 외부 의존성 없음
 */
data class Article(
    val id: Long? = null,
    val rawMessageId: Long? = null,
    val channelId: Long,
    val sourceType: SourceType = SourceType.TELEGRAM,
    val title: String,
    val summary: String,
    val originalContent: String,
    val originalUrl: String? = null,
    val author: String? = null,
    val thumbnailUrl: String? = null,
    val keywords: List<String> = emptyList(),
    val category: ArticleCategory = ArticleCategory.OTHERS,
    val importanceScore: Double = 0.0,
    val sentiment: Sentiment = Sentiment.NEUTRAL,
    val status: ArticleStatus = ArticleStatus.DRAFT,
    val reviewedBy: String? = null,
    val reviewedAt: Instant? = null,
    val rejectReason: String? = null,
    val editorNote: String? = null,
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
     * 검토 대기로 전환 (AI 요약 후 자동 전환, DRAFT에서도 가능)
     */
    fun submitForReview(): Article {
        if (status != ArticleStatus.SUMMARIZED && status != ArticleStatus.DRAFT) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0, status.name, ArticleStatus.REVIEW_PENDING.name
            )
        }
        return copy(
            status = ArticleStatus.REVIEW_PENDING,
            updatedAt = Instant.now(),
        )
    }

    /**
     * 검토 시작 (어드민이 검토 시작)
     */
    fun startReview(reviewer: String): Article {
        if (!status.canReview()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0, status.name, ArticleStatus.IN_REVIEW.name
            )
        }
        return copy(
            status = ArticleStatus.IN_REVIEW,
            reviewedBy = reviewer,
            updatedAt = Instant.now(),
        )
    }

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
            reviewedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
    }

    /**
     * 반려
     */
    fun reject(reason: String, reviewer: String): Article {
        if (!status.canReject()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0, status.name, ArticleStatus.REJECTED.name
            )
        }
        return copy(
            status = ArticleStatus.REJECTED,
            rejectReason = reason,
            reviewedBy = reviewer,
            reviewedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
    }

    /**
     * 보류
     */
    fun putOnHold(note: String? = null): Article {
        if (!status.canHold()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0, status.name, ArticleStatus.ON_HOLD.name
            )
        }
        return copy(
            status = ArticleStatus.ON_HOLD,
            editorNote = note ?: editorNote,
            updatedAt = Instant.now(),
        )
    }

    /**
     * 편집자 노트 업데이트
     */
    fun updateEditorNote(note: String): Article = copy(
        editorNote = note,
        updatedAt = Instant.now(),
    )

    /**
     * 제목/요약 수정 (큐레이션 중 편집)
     */
    fun editContent(
        title: String? = null,
        summary: String? = null,
        category: ArticleCategory? = null,
    ): Article = copy(
        title = title ?: this.title,
        summary = summary ?: this.summary,
        category = category ?: this.category,
        updatedAt = Instant.now(),
    )

    /**
     * 분류 규칙 기반 카테고리 업데이트
     * - 가장 높은 우선순위의 매칭된 테마 slug를 기반으로 결정
     */
    fun updateCategory(newCategory: ArticleCategory): Article = copy(
        category = newCategory,
        updatedAt = Instant.now(),
    )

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
         * 원본 메시지로부터 초안 아티클 생성 (텔레그램)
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
            sourceType = SourceType.TELEGRAM,
            status = ArticleStatus.DRAFT,
        )

        /**
         * RSS 뉴스로부터 초안 아티클 생성
         */
        fun createFromRss(
            channelId: Long,
            title: String,
            content: String,
            originalUrl: String,
            author: String? = null,
            thumbnailUrl: String? = null,
        ): Article = Article(
            channelId = channelId,
            title = title,
            summary = "",
            originalContent = content,
            originalUrl = originalUrl,
            author = author,
            thumbnailUrl = thumbnailUrl,
            sourceType = SourceType.NEWS_OUTLET,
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
