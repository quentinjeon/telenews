package com.telenews.infrastructure.persistence.cluster

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ClusterStatus
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 기사 클러스터
 */
@Entity
@Table(name = "article_clusters")
class ArticleClusterEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "representative_article_id", nullable = false)
    var representativeArticleId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 20)
    var contentType: ContentType,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var category: ArticleCategory = ArticleCategory.OTHERS,

    @Column(length = 500)
    var label: String? = null,

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    var centroid: String,

    @Column(nullable = false)
    var dimensions: Int = 1024,

    @Column(name = "member_count", nullable = false)
    var memberCount: Int = 1,

    @Column(name = "source_count", nullable = false)
    var sourceCount: Int = 1,

    @Column(name = "avg_importance", nullable = false)
    var avgImportance: Double = 0.0,

    @Column(name = "has_trusted_source", nullable = false)
    var hasTrustedSource: Boolean = false,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    var status: ClusterStatus = ClusterStatus.PENDING_REVIEW,

    @Column(name = "review_note", columnDefinition = "TEXT")
    var reviewNote: String? = null,

    @Column(name = "reviewed_by", length = 100)
    var reviewedBy: String? = null,

    @Column(name = "reviewed_at")
    var reviewedAt: Instant? = null,

    @Column(name = "first_seen_at", nullable = false, updatable = false)
    val firstSeenAt: Instant = Instant.now(),

    @Column(name = "last_updated_at", nullable = false)
    var lastUpdatedAt: Instant = Instant.now(),

    @Column(name = "published_at")
    var publishedAt: Instant? = null,

    @Column(name = "trending_score", nullable = false)
    var trendingScore: Double = 0.0,
) {
    fun toDomain(): ArticleCluster = ArticleCluster(
        id = id,
        representativeArticleId = representativeArticleId,
        contentType = contentType,
        category = category,
        label = label,
        centroid = parseVector(centroid),
        dimensions = dimensions,
        memberCount = memberCount,
        sourceCount = sourceCount,
        avgImportance = avgImportance,
        hasTrustedSource = hasTrustedSource,
        status = status,
        reviewNote = reviewNote,
        reviewedBy = reviewedBy,
        reviewedAt = reviewedAt,
        firstSeenAt = firstSeenAt,
        lastUpdatedAt = lastUpdatedAt,
        publishedAt = publishedAt,
        trendingScore = trendingScore,
    )

    companion object {
        fun fromDomain(cluster: ArticleCluster): ArticleClusterEntity = ArticleClusterEntity(
            id = cluster.id,
            representativeArticleId = cluster.representativeArticleId,
            contentType = cluster.contentType,
            category = cluster.category,
            label = cluster.label,
            centroid = serializeVector(cluster.centroid),
            dimensions = cluster.dimensions,
            memberCount = cluster.memberCount,
            sourceCount = cluster.sourceCount,
            avgImportance = cluster.avgImportance,
            hasTrustedSource = cluster.hasTrustedSource,
            status = cluster.status,
            reviewNote = cluster.reviewNote,
            reviewedBy = cluster.reviewedBy,
            reviewedAt = cluster.reviewedAt,
            firstSeenAt = cluster.firstSeenAt,
            lastUpdatedAt = cluster.lastUpdatedAt,
            publishedAt = cluster.publishedAt,
            trendingScore = cluster.trendingScore,
        )

        /**
         * FloatArray → JSON 배열 문자열
         * - JSON 직렬화 라이브러리 없이 수동 직렬화 (성능 + 의존성 최소화)
         */
        fun serializeVector(v: FloatArray): String {
            val sb = StringBuilder(v.size * 12).append('[')
            for (i in v.indices) {
                if (i > 0) sb.append(',')
                sb.append(v[i])
            }
            sb.append(']')
            return sb.toString()
        }

        /**
         * JSON 배열 문자열 → FloatArray
         */
        fun parseVector(json: String): FloatArray {
            if (json.isBlank() || json == "[]") return FloatArray(0)
            val trimmed = json.trim().removePrefix("[").removeSuffix("]")
            val parts = trimmed.split(',')
            return FloatArray(parts.size) { parts[it].trim().toFloat() }
        }
    }
}
