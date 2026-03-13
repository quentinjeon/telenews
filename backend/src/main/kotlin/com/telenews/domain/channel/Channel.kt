package com.telenews.domain.channel

import java.time.Instant

/**
 * 도메인 엔티티: 텔레그램 채널
 * - JPA 의존성 없는 순수 도메인 모델
 * - 불변 data class + 상태 변경은 copy()로 수행
 */
data class Channel(
    val id: Long? = null,
    val telegramId: String,
    val name: String,
    val username: String?,
    val description: String?,
    val status: ChannelStatus,
    val scrapeIntervalSeconds: Int = 300,
    val lastScrapedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    /**
     * 채널 활성화
     */
    fun activate(): Channel = copy(
        status = ChannelStatus.ACTIVE,
        updatedAt = Instant.now(),
    )

    /**
     * 채널 비활성화
     */
    fun deactivate(): Channel = copy(
        status = ChannelStatus.INACTIVE,
        updatedAt = Instant.now(),
    )

    /**
     * 스크래핑 완료 시간 업데이트
     */
    fun markScraped(): Channel = copy(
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

    companion object {
        /**
         * 텔레그램 URL로 채널 생성 팩토리 메서드
         */
        fun createFromUrl(url: String, name: String): Channel {
            val username = extractUsername(url)
            return Channel(
                telegramId = username,
                name = name,
                username = username,
                description = null,
                status = ChannelStatus.ACTIVE,
            )
        }

        private fun extractUsername(url: String): String {
            val regex = Regex("(?:https?://)?(?:t\\.me|telegram\\.me)/([a-zA-Z0-9_]+)")
            return regex.find(url)?.groupValues?.get(1)
                ?: throw com.telenews.domain.common.DomainException.InvalidChannelUrl(url)
        }
    }
}
