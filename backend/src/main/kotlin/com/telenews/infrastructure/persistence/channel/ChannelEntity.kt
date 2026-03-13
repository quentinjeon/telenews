package com.telenews.infrastructure.persistence.channel

import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelStatus
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 채널
 * - 도메인 모델 ↔ 영속 모델 변환 메서드 포함
 */
@Entity
@Table(name = "channels")
class ChannelEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "telegram_id", nullable = false, unique = true, length = 100)
    val telegramId: String,

    @Column(nullable = false, length = 255)
    var name: String,

    @Column(length = 100)
    var username: String?,

    @Column(columnDefinition = "TEXT")
    var description: String?,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    var status: ChannelStatus = ChannelStatus.ACTIVE,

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
            scrapeIntervalSeconds = channel.scrapeIntervalSeconds,
            lastScrapedAt = channel.lastScrapedAt,
            createdAt = channel.createdAt,
            updatedAt = channel.updatedAt,
        )
    }
}
