package com.telenews.infrastructure.persistence.channel

import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelStatus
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
) {
    /**
     * JPA 엔티티 → 도메인 모델 변환
     */
    fun toDomain(): Channel = Channel(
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
    )

    companion object {
        /**
         * 도메인 모델 → JPA 엔티티 변환
         */
        fun fromDomain(channel: Channel): ChannelEntity = ChannelEntity(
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
        )
    }
}
