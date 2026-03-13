package com.telenews.domain.channel

/**
 * 채널 Repository 포트 (인터페이스)
 * - 도메인 레이어에 정의, 인프라 레이어에서 구현
 */
interface ChannelRepository {
    fun findById(id: Long): Channel?
    fun findByTelegramId(telegramId: String): Channel?
    fun findAll(): List<Channel>
    fun findAllActive(): List<Channel>
    fun findChannelsNeedingScraping(): List<Channel>
    fun save(channel: Channel): Channel
    fun deleteById(id: Long)
    fun existsByTelegramId(telegramId: String): Boolean
}
