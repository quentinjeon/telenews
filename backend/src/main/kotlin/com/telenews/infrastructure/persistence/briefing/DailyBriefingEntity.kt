package com.telenews.infrastructure.persistence.briefing

import com.telenews.domain.briefing.Brief
import com.telenews.domain.briefing.BriefingType
import com.telenews.domain.briefing.DeliveryStatus
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.time.LocalDate

@Entity
@Table(name = "daily_briefings")
class DailyBriefingEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "user_id", nullable = false)
    val userId: Long,

    @Column(name = "briefing_date", nullable = false)
    val briefingDate: LocalDate,

    @Column(name = "briefing_type", nullable = false, length = 30)
    var briefingType: String = BriefingType.WHY_MOVED.name,

    @Column(nullable = false, length = 500)
    var title: String,

    @Column(nullable = false, columnDefinition = "TEXT")
    var content: String,

    @Column(name = "stock_summaries", nullable = false, columnDefinition = "JSON")
    @JdbcTypeCode(SqlTypes.JSON)
    var stockSummaries: String,

    @Column(name = "delivery_status", nullable = false, length = 20)
    var deliveryStatus: String = DeliveryStatus.DRAFT.name,

    @Column(name = "sent_via", columnDefinition = "JSON")
    @JdbcTypeCode(SqlTypes.JSON)
    var sentVia: String? = null,

    @Column(name = "sent_at")
    var sentAt: Instant? = null,

    @Column(name = "source_trigger", columnDefinition = "JSON")
    @JdbcTypeCode(SqlTypes.JSON)
    var sourceTrigger: String? = null,

    @Column(name = "share_token", length = 40, unique = true)
    var shareToken: String? = null,

    @Column(name = "is_read", nullable = false)
    var isRead: Boolean = false,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at")
    var updatedAt: Instant? = null,
) {
    fun toDomain(): Brief = Brief(
        id = id,
        userId = userId,
        briefingDate = briefingDate,
        briefingType = runCatching { BriefingType.valueOf(briefingType) }.getOrDefault(BriefingType.WHY_MOVED),
        title = title,
        content = content,
        stockSummariesJson = stockSummaries,
        deliveryStatus = runCatching { DeliveryStatus.valueOf(deliveryStatus) }.getOrDefault(DeliveryStatus.DRAFT),
        sentViaJson = sentVia,
        sentAt = sentAt,
        sourceTriggerJson = sourceTrigger,
        shareToken = shareToken,
        isRead = isRead,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(d: Brief): DailyBriefingEntity = DailyBriefingEntity(
            id = d.id,
            userId = d.userId,
            briefingDate = d.briefingDate,
            briefingType = d.briefingType.name,
            title = d.title,
            content = d.content,
            stockSummaries = d.stockSummariesJson,
            deliveryStatus = d.deliveryStatus.name,
            sentVia = d.sentViaJson,
            sentAt = d.sentAt,
            sourceTrigger = d.sourceTriggerJson,
            shareToken = d.shareToken,
            isRead = d.isRead,
            createdAt = d.createdAt,
            updatedAt = d.updatedAt,
        )
    }
}
