package com.telenews.domain.message

import java.time.Instant

/**
 * 도메인 엔티티: 텔레그램 원본 메시지
 * - 스크래핑으로 수집된 메시지의 원본 데이터
 */
data class RawMessage(
    val id: Long? = null,
    val channelId: Long,
    val telegramMessageId: Long,
    val content: String,
    val mediaUrl: String? = null,
    val sentAt: Instant,
    val processed: Boolean = false,
    val createdAt: Instant = Instant.now(),
) {
    /**
     * AI 처리 완료 표시
     */
    fun markProcessed(): RawMessage = copy(processed = true)

    /**
     * 처리 대상인지 확인
     */
    fun needsProcessing(): Boolean = !processed && content.isNotBlank()

    /**
     * 요약 가능한 최소 길이 확인 (너무 짧은 메시지 필터링)
     */
    fun isSummarizable(): Boolean = content.length >= MIN_CONTENT_LENGTH

    companion object {
        const val MIN_CONTENT_LENGTH = 50

        fun create(
            channelId: Long,
            telegramMessageId: Long,
            content: String,
            mediaUrl: String? = null,
            sentAt: Instant,
        ): RawMessage =
            RawMessage(
                channelId = channelId,
                telegramMessageId = telegramMessageId,
                content = content.trim(),
                mediaUrl = mediaUrl,
                sentAt = sentAt,
            )
    }
}
