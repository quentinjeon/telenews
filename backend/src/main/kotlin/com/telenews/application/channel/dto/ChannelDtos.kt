package com.telenews.application.channel.dto

import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelLicensePolicy
import com.telenews.domain.channel.LicenseTier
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
    val licensePolicy: LicensePolicyDto,
) {
    companion object {
        fun from(channel: Channel): ChannelResponse =
            ChannelResponse(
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
                licensePolicy = LicensePolicyDto.from(channel.licensePolicy),
            )
    }
}

/**
 * 채널 라이선스 정책 응답/수정 DTO.
 */
data class LicensePolicyDto(
    val tier: String,
    val allowFullContentStorage: Boolean,
    val allowAiInput: Boolean,
    val allowDerivativeEmbedding: Boolean,
    val allowImageStorage: Boolean,
    val allowImageProxy: Boolean,
    val maxQuoteChars: Int,
    val attributionRequired: Boolean,
    val sourceUrlRequired: Boolean,
    val retentionDays: Int?,
    val policyNote: String?,
) {
    fun toDomain(): ChannelLicensePolicy =
        ChannelLicensePolicy(
            tier = LicenseTier.fromString(tier),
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
        )

    companion object {
        fun from(policy: ChannelLicensePolicy): LicensePolicyDto =
            LicensePolicyDto(
                tier = policy.tier.name,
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

/**
 * 채널 라이선스 정책 변경 요청.
 * tier만 지정하면 [ChannelLicensePolicy.forTier]가 권장값을 채운다.
 * 세부 옵션을 별도로 지정하면 그 값이 우선.
 */
data class UpdateLicensePolicyCommand(
    val tier: String,
    val allowFullContentStorage: Boolean? = null,
    val allowAiInput: Boolean? = null,
    val allowDerivativeEmbedding: Boolean? = null,
    val allowImageStorage: Boolean? = null,
    val allowImageProxy: Boolean? = null,
    val maxQuoteChars: Int? = null,
    val attributionRequired: Boolean? = null,
    val sourceUrlRequired: Boolean? = null,
    val retentionDays: Int? = null,
    val policyNote: String? = null,
) {
    fun applyTo(current: ChannelLicensePolicy): ChannelLicensePolicy {
        val newTier = LicenseTier.fromString(tier)
        val base =
            if (newTier != current.tier) {
                ChannelLicensePolicy.forTier(newTier, note = policyNote ?: current.policyNote)
            } else {
                current
            }
        return base.copy(
            allowFullContentStorage = allowFullContentStorage ?: base.allowFullContentStorage,
            allowAiInput = allowAiInput ?: base.allowAiInput,
            allowDerivativeEmbedding = allowDerivativeEmbedding ?: base.allowDerivativeEmbedding,
            allowImageStorage = allowImageStorage ?: base.allowImageStorage,
            allowImageProxy = allowImageProxy ?: base.allowImageProxy,
            maxQuoteChars = maxQuoteChars ?: base.maxQuoteChars,
            attributionRequired = attributionRequired ?: base.attributionRequired,
            sourceUrlRequired = sourceUrlRequired ?: base.sourceUrlRequired,
            retentionDays = retentionDays ?: base.retentionDays,
            policyNote = policyNote ?: base.policyNote,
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
