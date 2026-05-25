package com.telenews.infrastructure.persistence.feed

import com.telenews.domain.article.ArticleViewHistory
import com.telenews.domain.article.ViewReferrer
import com.telenews.domain.article.ViewerType
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(
    name = "article_view_history",
    uniqueConstraints = [UniqueConstraint(columnNames = ["article_id", "viewer_id"])],
)
class ArticleViewHistoryEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "article_id", nullable = false)
    val articleId: Long,
    @Column(name = "viewer_id", nullable = false, length = 100)
    val viewerId: String,
    @Enumerated(EnumType.STRING)
    @Column(name = "viewer_type", nullable = false, length = 20)
    var viewerType: ViewerType = ViewerType.ANONYMOUS,
    @Column(name = "view_count", nullable = false)
    var viewCount: Int = 1,
    @Column(name = "first_viewed_at", nullable = false, updatable = false)
    val firstViewedAt: Instant = Instant.now(),
    @Column(name = "last_viewed_at", nullable = false)
    var lastViewedAt: Instant = Instant.now(),
    @Enumerated(EnumType.STRING)
    @Column(name = "referrer", length = 20)
    var referrer: ViewReferrer? = null,
) {
    fun toDomain(): ArticleViewHistory =
        ArticleViewHistory(
            id = id,
            articleId = articleId,
            viewerId = viewerId,
            viewerType = viewerType,
            viewCount = viewCount,
            firstViewedAt = firstViewedAt,
            lastViewedAt = lastViewedAt,
            referrer = referrer,
        )

    companion object {
        fun fromDomain(history: ArticleViewHistory): ArticleViewHistoryEntity =
            ArticleViewHistoryEntity(
                id = history.id,
                articleId = history.articleId,
                viewerId = history.viewerId,
                viewerType = history.viewerType,
                viewCount = history.viewCount,
                firstViewedAt = history.firstViewedAt,
                lastViewedAt = history.lastViewedAt,
                referrer = history.referrer,
            )
    }
}
