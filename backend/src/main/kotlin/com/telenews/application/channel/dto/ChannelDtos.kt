package com.telenews.application.channel.dto

import com.telenews.domain.channel.Channel
import java.time.Instant

/**
 * 채널/뉴스소스 응답 DTO
 */
data class ChannelResponse(
    val id: Long,
    val telegramId: String?,
    val name: String,
    val username: String?,
    val description: String?,
    val status: String,
    val sourceType: String,
    val rssUrl: String?,
    val websiteUrl: String?,
    val logoUrl: String?,
    val reliabilityScore: Double,
    val scrapeIntervalSeconds: Int,
    val lastScrapedAt: Instant?,
    val createdAt: Instant,
) {
    companion object {
        fun from(channel: Channel): ChannelResponse = ChannelResponse(
            id = channel.id ?: 0,
            telegramId = channel.telegramId,
            name = channel.name,
            username = channel.username,
            description = channel.description,
            status = channel.status.name,
            sourceType = channel.sourceType.name,
            rssUrl = channel.rssUrl,
            websiteUrl = channel.websiteUrl,
            logoUrl = channel.logoUrl,
            reliabilityScore = channel.reliabilityScore,
            scrapeIntervalSeconds = channel.scrapeIntervalSeconds,
            lastScrapedAt = channel.lastScrapedAt,
            createdAt = channel.createdAt,
        )
    }
}

/**
 * 텔레그램 채널 등록 요청 DTO
 */
data class CreateChannelCommand(
    val name: String,
    val telegramUrl: String,
    val description: String? = null,
    val scrapeIntervalSeconds: Int = 300,
)

/**
 * 신문사 소스 등록 요청 DTO
 */
data class CreateNewsOutletCommand(
    val name: String,
    val rssUrl: String,
    val websiteUrl: String? = null,
    val description: String? = null,
    val logoUrl: String? = null,
    val scrapeIntervalSeconds: Int = 600,
)

/**
 * 채널/소스 수정 요청 DTO
 */
data class UpdateChannelCommand(
    val name: String? = null,
    val description: String? = null,
    val scrapeIntervalSeconds: Int? = null,
    val rssUrl: String? = null,
    val websiteUrl: String? = null,
    val logoUrl: String? = null,
)
