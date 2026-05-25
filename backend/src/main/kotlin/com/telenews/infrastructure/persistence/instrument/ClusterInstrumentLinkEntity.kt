package com.telenews.infrastructure.persistence.instrument

import com.telenews.domain.instrument.ClusterInstrumentLink
import com.telenews.domain.instrument.MatchMethod
import jakarta.persistence.*
import java.io.Serializable
import java.time.Instant

/**
 * JPA 엔티티: 클러스터-종목 집계 링크
 * 복합 PK = (cluster_id, stock_id)
 */
@Entity
@Table(name = "cluster_instrument_links")
@IdClass(ClusterInstrumentLinkId::class)
class ClusterInstrumentLinkEntity(
    @Id
    @Column(name = "cluster_id", nullable = false)
    var clusterId: Long,
    @Id
    @Column(name = "stock_id", nullable = false)
    var stockId: Long,
    @Column(name = "relevance_score", nullable = false)
    var relevanceScore: Double,
    @Column(name = "raw_score", nullable = false)
    var rawScore: Double,
    @Column(name = "article_count", nullable = false)
    var articleCount: Int = 0,
    @Column(name = "top_similarity")
    var topSimilarity: Double? = null,
    @Enumerated(EnumType.STRING)
    @Column(name = "match_method", nullable = false, length = 30)
    var matchMethod: MatchMethod = MatchMethod.CLUSTER_AGGREGATE,
    @Column(name = "computed_at", nullable = false)
    var computedAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): ClusterInstrumentLink =
        ClusterInstrumentLink(
            clusterId = clusterId,
            stockId = stockId,
            relevanceScore = relevanceScore,
            rawScore = rawScore,
            articleCount = articleCount,
            topSimilarity = topSimilarity,
            matchMethod = matchMethod,
            computedAt = computedAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(link: ClusterInstrumentLink): ClusterInstrumentLinkEntity =
            ClusterInstrumentLinkEntity(
                clusterId = link.clusterId,
                stockId = link.stockId,
                relevanceScore = link.relevanceScore,
                rawScore = link.rawScore,
                articleCount = link.articleCount,
                topSimilarity = link.topSimilarity,
                matchMethod = link.matchMethod,
                computedAt = link.computedAt,
                updatedAt = link.updatedAt ?: Instant.now(),
            )
    }
}

data class ClusterInstrumentLinkId(
    var clusterId: Long = 0,
    var stockId: Long = 0,
) : Serializable
