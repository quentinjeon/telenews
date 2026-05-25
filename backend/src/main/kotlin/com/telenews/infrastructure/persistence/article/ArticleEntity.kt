package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.*
import com.telenews.domain.article.ContentSource
import com.telenews.domain.article.PublishedBy
import com.telenews.domain.channel.SourceType
import com.telenews.domain.embedding.EmbeddingStatus
import com.telenews.infrastructure.persistence.common.StringListJsonConverter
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
    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 20)
    var contentType: ContentType = ContentType.NEWS,
    @Column(name = "content_hash", length = 64)
    var contentHash: String? = null,
    @Column(nullable = false, length = 500)
    var title: String,
    @Column(nullable = false, columnDefinition = "TEXT")
    var summary: String,
    @Column(name = "original_content", nullable = false, columnDefinition = "LONGTEXT")
    val originalContent: String,
    @Column(name = "rss_description", columnDefinition = "TEXT")
    var rssDescription: String? = null,
    @Column(name = "full_content", columnDefinition = "LONGTEXT")
    var fullContent: String? = null,
    @Enumerated(EnumType.STRING)
    @Column(name = "content_source", nullable = false, length = 30)
    var contentSource: ContentSource = ContentSource.LEGACY,
    @Column(name = "content_length", nullable = false)
    var contentLength: Int = 0,
    @Column(name = "original_url", length = 500)
    var originalUrl: String? = null,
    @Column(length = 200)
    var author: String? = null,
    @Column(name = "thumbnail_url", length = 500)
    var thumbnailUrl: String? = null,
    @Convert(converter = StringListJsonConverter::class)
    @Column(columnDefinition = "JSON")
    var keywords: List<String> = emptyList(),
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
    @Column(name = "view_count", nullable = false)
    var viewCount: Int = 0,
    @Enumerated(EnumType.STRING)
    @Column(name = "published_by", nullable = false, length = 20)
    var publishedBy: PublishedBy = PublishedBy.MANUAL,
    @Column(name = "feed_score", nullable = false)
    var feedScore: Double = 0.0,
    @Column(name = "cluster_id")
    var clusterId: Long? = null,
    @Enumerated(EnumType.STRING)
    @Column(name = "embedding_status", nullable = false, length = 20)
    var embeddingStatus: EmbeddingStatus = EmbeddingStatus.PENDING,
    @Column(name = "category_confidence", nullable = false)
    var categoryConfidence: Double = 0.0,
    @Column(name = "classified_by", nullable = false, length = 20)
    var classifiedBy: String = "NONE",
    @Column(name = "classified_at")
    var classifiedAt: Instant? = null,
) {
    fun toDomain(): Article =
        Article(
            id = id,
            rawMessageId = rawMessageId,
            channelId = channelId,
            sourceType = sourceType,
            contentType = contentType,
            contentHash = contentHash,
            title = title,
            summary = summary,
            originalContent = originalContent,
            rssDescription = rssDescription,
            fullContent = fullContent,
            contentSource = contentSource,
            contentLength = contentLength,
            originalUrl = originalUrl,
            author = author,
            thumbnailUrl = thumbnailUrl,
            keywords = keywords,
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
            viewCount = viewCount,
            publishedBy = publishedBy,
            feedScore = feedScore,
            categoryConfidence = categoryConfidence,
            classifiedBy = classifiedBy,
            classifiedAt = classifiedAt,
            clusterId = clusterId,
            embeddingStatus = embeddingStatus,
        )

    companion object {
        fun fromDomain(article: Article): ArticleEntity =
            ArticleEntity(
                id = article.id,
                rawMessageId = article.rawMessageId,
                channelId = article.channelId,
                sourceType = article.sourceType,
                contentType = article.contentType,
                contentHash = article.contentHash,
                title = article.title,
                summary = article.summary,
                originalContent = article.originalContent,
                rssDescription = article.rssDescription,
                fullContent = article.fullContent,
                contentSource = article.contentSource,
                contentLength = article.contentLength,
                originalUrl = article.originalUrl,
                author = article.author,
                thumbnailUrl = article.thumbnailUrl,
                keywords = article.keywords,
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
                viewCount = article.viewCount,
                publishedBy = article.publishedBy,
                feedScore = article.feedScore,
                categoryConfidence = article.categoryConfidence,
                classifiedBy = article.classifiedBy,
                classifiedAt = article.classifiedAt,
                clusterId = article.clusterId,
                embeddingStatus = article.embeddingStatus,
            )
    }
}
