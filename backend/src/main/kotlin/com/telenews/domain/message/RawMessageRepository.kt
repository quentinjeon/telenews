package com.telenews.domain.message

/**
 * 원본 메시지 Repository 포트 (인터페이스)
 */
interface RawMessageRepository {
    fun findById(id: Long): RawMessage?

    fun findByChannelIdAndTelegramMessageId(
        channelId: Long,
        telegramMessageId: Long,
    ): RawMessage?

    fun findUnprocessed(limit: Int = 100): List<RawMessage>

    fun findByChannelId(channelId: Long): List<RawMessage>

    fun save(message: RawMessage): RawMessage

    fun saveAll(messages: List<RawMessage>): List<RawMessage>

    fun existsByChannelIdAndTelegramMessageId(
        channelId: Long,
        telegramMessageId: Long,
    ): Boolean
}
