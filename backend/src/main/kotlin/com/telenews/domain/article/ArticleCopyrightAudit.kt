package com.telenews.domain.article

import com.telenews.domain.channel.ChannelLicensePolicy
import com.telenews.domain.channel.LicenseTier
import java.time.Instant

/**
 * 기사별 저작권 처리 감사 로그.
 *
 * 수집 시점에 어떤 정책 스냅샷으로 처리됐는지 1:1로 기록한다.
 */
data class ArticleCopyrightAudit(
    val id: Long? = null,
    val articleId: Long,
    val channelId: Long,
    val policyTier: LicenseTier,
    val allowAiInput: Boolean,
    val maxQuoteChars: Int,
    val contentStorageDecision: ContentStorageDecision,
    val imageStorageDecision: ImageStorageDecision,
    val downgradedFrom: LicenseTier? = null,
    val downgradeReason: String? = null,
    val retentionExpiresAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
) {
    companion object {
        fun fromPolicy(
            articleId: Long,
            channelId: Long,
            originalPolicy: ChannelLicensePolicy,
            effectivePolicy: ChannelLicensePolicy,
            hadFullContent: Boolean,
            hadThumbnail: Boolean,
        ): ArticleCopyrightAudit {
            val storageDecision =
                when {
                    hadFullContent && effectivePolicy.storesFullContent() -> ContentStorageDecision.FULL
                    effectivePolicy.tier == LicenseTier.HEADLINE_ONLY -> ContentStorageDecision.HEADLINE
                    effectivePolicy.storesQuote() -> ContentStorageDecision.QUOTE
                    else -> ContentStorageDecision.NONE
                }
            val imageDecision =
                when {
                    !hadThumbnail -> ImageStorageDecision.SKIPPED
                    effectivePolicy.allowImageStorage -> ImageStorageDecision.STORED
                    else -> ImageStorageDecision.BLOCKED_BY_MARKER
                }
            val downgraded =
                if (originalPolicy.tier != effectivePolicy.tier) {
                    originalPolicy.tier
                } else {
                    null
                }
            val expires =
                effectivePolicy.retentionDays?.let {
                    Instant.now().plusSeconds(it.toLong() * 86_400)
                }
            return ArticleCopyrightAudit(
                articleId = articleId,
                channelId = channelId,
                policyTier = effectivePolicy.tier,
                allowAiInput = effectivePolicy.allowAiInput,
                maxQuoteChars = effectivePolicy.maxQuoteChars,
                contentStorageDecision = storageDecision,
                imageStorageDecision = imageDecision,
                downgradedFrom = downgraded,
                downgradeReason = if (downgraded != null) effectivePolicy.policyNote else null,
                retentionExpiresAt = expires,
            )
        }
    }
}

enum class ContentStorageDecision { FULL, QUOTE, HEADLINE, NONE }

enum class ImageStorageDecision { STORED, SKIPPED, BLOCKED_BY_MARKER }
