package com.telenews.infrastructure.persistence.message

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Spring Data JPA 리포지토리: 원본 메시지
 */
@Repository
interface RawMessageJpaRepository : JpaRepository<RawMessageEntity, Long> {
    fun findByChannelIdAndTelegramMessageId(
        channelId: Long,
        telegramMessageId: Long,
    ): RawMessageEntity?

    fun findAllByProcessedFalseOrderBySentAtAsc(): List<RawMessageEntity>

    fun findAllByChannelId(channelId: Long): List<RawMessageEntity>

    fun existsByChannelIdAndTelegramMessageId(
        channelId: Long,
        telegramMessageId: Long,
    ): Boolean
}
