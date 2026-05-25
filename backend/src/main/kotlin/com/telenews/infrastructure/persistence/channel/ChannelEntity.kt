package com.telenews.infrastructure.persistence.channel

import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelLicensePolicy
import com.telenews.domain.channel.ChannelStatus
import com.telenews.domain.channel.LicenseTier
import com.telenews.domain.channel.SourceType
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 채널/뉴스소스
 * - 도메인 모델 ↔ 영속 모델 변환 메서드 포함
 */
@Entity
@Table(name = "channels")
class ChannelEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "telegram_id", unique = true, length = 100)
    val telegramId: String? = null,
    @Column(nullable = false, length = 255)
    var name: String,
    @Column(length = 100)
    var username: String?,
    @Column(columnDefinition = "TEXT")
    var description: String?,
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: ChannelStatus = ChannelStatus.ACTIVE,
    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    var sourceType: SourceType = SourceType.TELEGRAM,
    @Column(name = "rss_url", length = 500)
    var rssUrl: String? = null,
    @Column(name = "website_url", length = 500)
    var websiteUrl: String? = null,
    @Column(name = "logo_url", length = 500)
    var logoUrl: String? = null,
    @Column(name = "reliability_score", nullable = false)
    var reliabilityScore: Double = 0.5,
    @Column(name = "scrape_interval_seconds", nullable = false)
    var scrapeIntervalSeconds: Int = 300,
    @Column(name = "last_scraped_at")
    var lastScrapedAt: Instant? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
    @Enumerated(EnumType.STRING)
    @Column(name = "license_tier", nullable = false, length = 20)
    var licenseTier: LicenseTier = LicenseTier.STANDARD,
    @Column(name = "allow_full_content_storage", nullable = false)
    var allowFullContentStorage: Boolean = false,
    @Column(name = "allow_ai_input", nullable = false)
    var allowAiInput: Boolean = true,
    @Column(name = "allow_derivative_embedding", nullable = false)
    var allowDerivativeEmbedding: Boolean = true,
    @Column(name = "allow_image_storage", nullable = false)
    var allowImageStorage: Boolean = true,
    @Column(name = "allow_image_proxy", nullable = false)
    var allowImageProxy: Boolean = false,
    @Column(name = "max_quote_chars", nullable = false)
    var maxQuoteChars: Int = 200,
    @Column(name = "attribution_required", nullable = false)
    var attributionRequired: Boolean = true,
    @Column(name = "source_url_required", nullable = false)
    var sourceUrlRequired: Boolean = true,
    @Column(name = "retention_days")
    var retentionDays: Int? = null,
    @Column(name = "policy_note", columnDefinition = "TEXT")
    var policyNote: String? = null,
) {
    /**
     * JPA 엔티티 → 도메인 모델 변환
     */
    fun toDomain(): Channel =
        Channel(
            id = id,
            telegramId = telegramId,
            name = name,
            username = username,
            description = description,
            status = status,
            sourceType = sourceType,
            rssUrl = rssUrl,
            websiteUrl = websiteUrl,
            logoUrl = logoUrl,
            reliabilityScore = reliabilityScore,
            scrapeIntervalSeconds = scrapeIntervalSeconds,
            lastScrapedAt = lastScrapedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
            licensePolicy =
                ChannelLicensePolicy(
                    tier = licenseTier,
                    allowFullContentStorage = allowFullContentStorage,
                    allowAiInput = allowAiInput,
                    allowDerivativeEmbedding = allowDerivativeEmbedding,
                    allowImageStorage = allowImageStorage,
                    allowImageProxy = allowImageProxy,
                    maxQuoteChars = maxQuoteChars,
                    attributionRequired = attributionRequired,
                    sourceUrlRequired = sourceUrlRequired,
                    retentionDays = retentionDays,
                    policyNote = policyNote,
                ),
        )

    companion object {
        /**
         * 도메인 모델 → JPA 엔티티 변환
         */
        fun fromDomain(channel: Channel): ChannelEntity {
            val policy = channel.licensePolicy
            return ChannelEntity(
                id = channel.id,
                telegramId = channel.telegramId,
                name = channel.name,
                username = channel.username,
                description = channel.description,
                status = channel.status,
                sourceType = channel.sourceType,
                rssUrl = channel.rssUrl,
                websiteUrl = channel.websiteUrl,
                logoUrl = channel.logoUrl,
                reliabilityScore = channel.reliabilityScore,
                scrapeIntervalSeconds = channel.scrapeIntervalSeconds,
                lastScrapedAt = channel.lastScrapedAt,
                createdAt = channel.createdAt,
                updatedAt = channel.updatedAt,
                licenseTier = policy.tier,
                allowFullContentStorage = policy.allowFullContentStorage,
                allowAiInput = policy.allowAiInput,
                allowDerivativeEmbedding = policy.allowDerivativeEmbedding,
                allowImageStorage = policy.allowImageStorage,
                allowImageProxy = policy.allowImageProxy,
                maxQuoteChars = policy.maxQuoteChars,
                attributionRequired = policy.attributionRequired,
                sourceUrlRequired = policy.sourceUrlRequired,
                retentionDays = policy.retentionDays,
                policyNote = policy.policyNote,
            )
        }
    }
}
