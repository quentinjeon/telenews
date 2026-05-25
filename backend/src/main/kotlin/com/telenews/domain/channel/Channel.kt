package com.telenews.domain.channel

import java.time.Instant

/**
 * 도메인 엔티티: 뉴스 소스 (텔레그램 채널 + 신문사)
 * - JPA 의존성 없는 순수 도메인 모델
 * - 불변 data class + 상태 변경은 copy()로 수행
 */
data class Channel(
    val id: Long? = null,
    val telegramId: String? = null,
    val name: String,
    val username: String?,
    val description: String?,
    val status: ChannelStatus,
    val sourceType: SourceType = SourceType.TELEGRAM,
    val rssUrl: String? = null,
    val websiteUrl: String? = null,
    val logoUrl: String? = null,
    val reliabilityScore: Double = 0.5,
    val scrapeIntervalSeconds: Int = 300,
    val lastScrapedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    /**
     * 저작권 라이선스 정책. 수집/AI/노출 단계에서 자동 적용된다.
     * 미지정 채널은 [ChannelLicensePolicy.DEFAULT] (STANDARD)로 처리.
     */
    val licensePolicy: ChannelLicensePolicy = ChannelLicensePolicy.DEFAULT,
) {
    /**
     * 채널 활성화
     */
    fun activate(): Channel =
        copy(
            status = ChannelStatus.ACTIVE,
            updatedAt = Instant.now(),
        )

    /**
     * 채널 비활성화
     */
    fun deactivate(): Channel =
        copy(
            status = ChannelStatus.INACTIVE,
            updatedAt = Instant.now(),
        )

    /**
     * 스크래핑 완료 시간 업데이트
     */
    fun markScraped(): Channel =
        copy(
            lastScrapedAt = Instant.now(),
            updatedAt = Instant.now(),
        )

    /**
     * 스크래핑이 필요한지 확인
     */
    fun needsScraping(): Boolean {
        if (status != ChannelStatus.ACTIVE) return false
        val lastScraped = lastScrapedAt ?: return true
        return Instant.now().epochSecond - lastScraped.epochSecond >= scrapeIntervalSeconds
    }

    /**
     * 텔레그램 소스인지 확인
     */
    fun isTelegram(): Boolean = sourceType == SourceType.TELEGRAM

    /**
     * 신문사 소스인지 확인
     */
    fun isNewsOutlet(): Boolean = sourceType == SourceType.NEWS_OUTLET

    companion object {
        /**
         * 텔레그램 URL로 채널 생성 팩토리 메서드
         */
        fun createFromUrl(
            url: String,
            name: String,
        ): Channel {
            val username = extractUsername(url)
            return Channel(
                telegramId = username,
                name = name,
                username = username,
                description = null,
                status = ChannelStatus.ACTIVE,
                sourceType = SourceType.TELEGRAM,
            )
        }

        /**
         * RSS 신문사 소스 생성 팩토리 메서드
         */
        fun createNewsOutlet(
            name: String,
            rssUrl: String,
            websiteUrl: String? = null,
            description: String? = null,
            logoUrl: String? = null,
        ): Channel =
            Channel(
                telegramId = null,
                name = name,
                username = null,
                description = description,
                status = ChannelStatus.ACTIVE,
                sourceType = SourceType.NEWS_OUTLET,
                rssUrl = rssUrl,
                websiteUrl = websiteUrl,
                logoUrl = logoUrl,
            )

        /**
         * DART 전자공시 소스 생성 팩토리 메서드
         */
        fun createDartSource(): Channel =
            Channel(
                telegramId = null,
                name = "DART 전자공시",
                username = null,
                description = "금융감독원 전자공시시스템 (DART OpenAPI)",
                status = ChannelStatus.ACTIVE,
                sourceType = SourceType.DART,
                websiteUrl = "https://dart.fss.or.kr",
                scrapeIntervalSeconds = 600,
            )

        private fun extractUsername(url: String): String {
            val regex = Regex("(?:https?://)?(?:t\\.me|telegram\\.me)/([a-zA-Z0-9_]+)")
            return regex.find(url)?.groupValues?.get(1)
                ?: throw com.telenews.domain.common.DomainException
                    .InvalidChannelUrl(url)
        }
    }
}
