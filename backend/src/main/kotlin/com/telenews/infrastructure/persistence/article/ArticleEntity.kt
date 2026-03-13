package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.*
import com.telenews.domain.channel.SourceType
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 뉴스 아티클
 */
@Entity
@Table(name = "articles")
class ArticleEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "raw_message_id", unique = true)
    val rawMessageId: Long? = null,

    @Column(name = "channel_id", nullable = false)
    val channelId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    var sourceType: SourceType = SourceType.TELEGRAM,

    @Column(nullable = false, length = 500)
    var title: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    var summary: String,

    @Column(name = "original_content", nullable = false, columnDefinition = "LONGTEXT")
    val originalContent: String,

    @Column(name = "original_url", length = 500)
    var originalUrl: String? = null,

    @Column(length = 200)
    var author: String? = null,

    @Column(name = "thumbnail_url", length = 500)
    var thumbnailUrl: String? = null,

    @Column(columnDefinition = "JSON")
    var keywords: String = "[]",

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var category: ArticleCategory = ArticleCategory.OTHERS,

    @Column(name = "importance_score", nullable = false)
    var importanceScore: Double = 0.0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var sentiment: Sentiment = Sentiment.NEUTRAL,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: ArticleStatus = ArticleStatus.DRAFT,

    @Column(name = "reviewed_by", length = 100)
    var reviewedBy: String? = null,

    @Column(name = "reviewed_at")
    var reviewedAt: Instant? = null,

    @Column(name = "reject_reason", columnDefinition = "TEXT")
    var rejectReason: String? = null,

    @Column(name = "editor_note", columnDefinition = "TEXT")
    var editorNote: String? = null,

    @Column(name = "published_at")
    var publishedAt: Instant? = null,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): Article = Article(
        id = id,
        rawMessageId = rawMessageId,
        channelId = channelId,
        sourceType = sourceType,
        title = title,
        summary = summary,
        originalContent = originalContent,
        originalUrl = originalUrl,
        author = author,
        thumbnailUrl = thumbnailUrl,
        keywords = parseKeywords(keywords),
        category = category,
        importanceScore = importanceScore,
        sentiment = sentiment,
        status = status,
        reviewedBy = reviewedBy,
        reviewedAt = reviewedAt,
        rejectReason = rejectReason,
        editorNote = editorNote,
        publishedAt = publishedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(article: Article): ArticleEntity = ArticleEntity(
            id = article.id,
            rawMessageId = article.rawMessageId,
            channelId = article.channelId,
            sourceType = article.sourceType,
            title = article.title,
            summary = article.summary,
            originalContent = article.originalContent,
            originalUrl = article.originalUrl,
            author = article.author,
            thumbnailUrl = article.thumbnailUrl,
            keywords = if (article.keywords.isEmpty()) "[]"
            else "[${article.keywords.joinToString(",") { "\"$it\"" }}]",
            category = article.category,
            importanceScore = article.importanceScore,
            sentiment = article.sentiment,
            status = article.status,
            reviewedBy = article.reviewedBy,
            reviewedAt = article.reviewedAt,
            rejectReason = article.rejectReason,
            editorNote = article.editorNote,
            publishedAt = article.publishedAt,
            createdAt = article.createdAt,
            updatedAt = article.updatedAt,
        )

        private fun parseKeywords(json: String): List<String> {
            if (json.isBlank() || json == "[]") return emptyList()
            return json
                .removePrefix("[")
                .removeSuffix("]")
                .split(",")
                .map { it.trim().removeSurrounding("\"") }
                .filter { it.isNotBlank() }
        }
    }
}
