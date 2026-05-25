package com.telenews.infrastructure.persistence.content

import com.telenews.domain.content.ContentJobSource
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(
    name = "content_job_sources",
    uniqueConstraints = [UniqueConstraint(columnNames = ["job_id", "article_id"])],
)
class ContentJobSourceEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "job_id", nullable = false)
    val jobId: Long,
    @Column(name = "article_id", nullable = false)
    val articleId: Long,
    @Column(name = "article_title", nullable = false, length = 500)
    val articleTitle: String,
    @Column(name = "article_summary", nullable = false, columnDefinition = "TEXT")
    val articleSummary: String,
    @Column(name = "article_original_excerpt", columnDefinition = "TEXT")
    val articleOriginalExcerpt: String? = null,
    @Column(name = "article_content_type", nullable = false, length = 20)
    val articleContentType: String,
    @Column(name = "article_category", nullable = false, length = 30)
    val articleCategory: String,
    @Column(name = "article_importance", nullable = false, columnDefinition = "DECIMAL(3,2)")
    val articleImportance: Double,
    @Column(name = "article_sentiment", nullable = false, length = 20)
    val articleSentiment: String,
    @Column(name = "article_published_at")
    val articlePublishedAt: Instant? = null,
    @Column(name = "priority_rank", nullable = false)
    val priorityRank: Int = 1,
    @Column(name = "cluster_id", length = 36)
    val clusterId: String? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): ContentJobSource =
        ContentJobSource(
            id = id,
            jobId = jobId,
            articleId = articleId,
            articleTitle = articleTitle,
            articleSummary = articleSummary,
            articleOriginalExcerpt = articleOriginalExcerpt,
            articleContentType = articleContentType,
            articleCategory = articleCategory,
            articleImportance = articleImportance,
            articleSentiment = articleSentiment,
            articlePublishedAt = articlePublishedAt,
            priorityRank = priorityRank,
            clusterId = clusterId,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(source: ContentJobSource): ContentJobSourceEntity =
            ContentJobSourceEntity(
                id = source.id,
                jobId = source.jobId,
                articleId = source.articleId,
                articleTitle = source.articleTitle,
                articleSummary = source.articleSummary,
                articleOriginalExcerpt = source.articleOriginalExcerpt,
                articleContentType = source.articleContentType,
                articleCategory = source.articleCategory,
                articleImportance = source.articleImportance,
                articleSentiment = source.articleSentiment,
                articlePublishedAt = source.articlePublishedAt,
                priorityRank = source.priorityRank,
                clusterId = source.clusterId,
                createdAt = source.createdAt,
            )
    }
}
