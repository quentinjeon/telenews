package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.*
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

    @Column(name = "raw_message_id", nullable = false, unique = true)
    val rawMessageId: Long,

    @Column(name = "channel_id", nullable = false)
    val channelId: Long,

    @Column(nullable = false, length = 500)
    var title: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    var summary: String,

    @Column(name = "original_content", nullable = false, columnDefinition = "LONGTEXT")
    val originalContent: String,

    @Column(columnDefinition = "JSON")
    var keywords: String = "[]", // JSON 문자열로 저장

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
        title = title,
        summary = summary,
        originalContent = originalContent,
        keywords = parseKeywords(keywords),
        category = category,
        importanceScore = importanceScore,
        sentiment = sentiment,
        status = status,
        publishedAt = publishedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(article: Article): ArticleEntity = ArticleEntity(
            id = article.id,
            rawMessageId = article.rawMessageId,
            channelId = article.channelId,
            title = article.title,
            summary = article.summary,
            originalContent = article.originalContent,
            keywords = article.keywords.joinToString(",", "[\"", "\"]") { "\"$it\"" }
                .let { if (article.keywords.isEmpty()) "[]" else "[${article.keywords.joinToString(",") { "\"$it\"" }}]" },
            category = article.category,
            importanceScore = article.importanceScore,
            sentiment = article.sentiment,
            status = article.status,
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
