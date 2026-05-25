package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.ArticleCopyrightAudit
import com.telenews.domain.article.ContentStorageDecision
import com.telenews.domain.article.ImageStorageDecision
import com.telenews.domain.channel.LicenseTier
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "article_copyright_audit")
class ArticleCopyrightAuditEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "article_id", nullable = false, unique = true)
    var articleId: Long,
    @Column(name = "channel_id", nullable = false)
    var channelId: Long,
    @Enumerated(EnumType.STRING)
    @Column(name = "policy_tier", nullable = false, length = 20)
    var policyTier: LicenseTier,
    @Column(name = "allow_ai_input", nullable = false)
    var allowAiInput: Boolean,
    @Column(name = "max_quote_chars", nullable = false)
    var maxQuoteChars: Int,
    @Enumerated(EnumType.STRING)
    @Column(name = "content_storage_decision", nullable = false, length = 20)
    var contentStorageDecision: ContentStorageDecision,
    @Enumerated(EnumType.STRING)
    @Column(name = "image_storage_decision", nullable = false, length = 20)
    var imageStorageDecision: ImageStorageDecision,
    @Enumerated(EnumType.STRING)
    @Column(name = "downgraded_from", length = 20)
    var downgradedFrom: LicenseTier? = null,
    @Column(name = "downgrade_reason", columnDefinition = "TEXT")
    var downgradeReason: String? = null,
    @Column(name = "retention_expires_at")
    var retentionExpiresAt: Instant? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): ArticleCopyrightAudit =
        ArticleCopyrightAudit(
            id = id,
            articleId = articleId,
            channelId = channelId,
            policyTier = policyTier,
            allowAiInput = allowAiInput,
            maxQuoteChars = maxQuoteChars,
            contentStorageDecision = contentStorageDecision,
            imageStorageDecision = imageStorageDecision,
            downgradedFrom = downgradedFrom,
            downgradeReason = downgradeReason,
            retentionExpiresAt = retentionExpiresAt,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(audit: ArticleCopyrightAudit): ArticleCopyrightAuditEntity =
            ArticleCopyrightAuditEntity(
                id = audit.id,
                articleId = audit.articleId,
                channelId = audit.channelId,
                policyTier = audit.policyTier,
                allowAiInput = audit.allowAiInput,
                maxQuoteChars = audit.maxQuoteChars,
                contentStorageDecision = audit.contentStorageDecision,
                imageStorageDecision = audit.imageStorageDecision,
                downgradedFrom = audit.downgradedFrom,
                downgradeReason = audit.downgradeReason,
                retentionExpiresAt = audit.retentionExpiresAt,
                createdAt = audit.createdAt,
            )
    }
}
