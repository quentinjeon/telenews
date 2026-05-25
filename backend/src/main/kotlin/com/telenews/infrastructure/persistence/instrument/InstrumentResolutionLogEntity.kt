package com.telenews.infrastructure.persistence.instrument

import com.telenews.domain.instrument.InstrumentResolutionLog
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "instrument_resolution_logs")
class InstrumentResolutionLogEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "article_id")
    val articleId: Long? = null,
    @Column(name = "cluster_id")
    val clusterId: Long? = null,
    @Column(name = "stock_code", length = 20)
    val stockCode: String? = null,
    @Column(nullable = false, length = 20)
    val lane: String,
    @Column(nullable = false, length = 20)
    val outcome: String,
    @Column(name = "match_method", length = 30)
    val matchMethod: String? = null,
    @Column
    val confidence: Double? = null,
    @Column(length = 500)
    val message: String? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): InstrumentResolutionLog =
        InstrumentResolutionLog(
            id = id,
            articleId = articleId,
            clusterId = clusterId,
            stockCode = stockCode,
            lane = lane,
            outcome = outcome,
            matchMethod = matchMethod,
            confidence = confidence,
            message = message,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(log: InstrumentResolutionLog): InstrumentResolutionLogEntity =
            InstrumentResolutionLogEntity(
                id = log.id,
                articleId = log.articleId,
                clusterId = log.clusterId,
                stockCode = log.stockCode,
                lane = log.lane,
                outcome = log.outcome,
                matchMethod = log.matchMethod,
                confidence = log.confidence,
                message = log.message?.take(500),
                createdAt = log.createdAt,
            )
    }
}
