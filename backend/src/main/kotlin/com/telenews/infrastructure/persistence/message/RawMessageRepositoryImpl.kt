package com.telenews.infrastructure.persistence.message

import com.telenews.domain.message.RawMessage
import com.telenews.domain.message.RawMessageRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

/**
 * RawMessageRepository 포트의 JPA 구현체
 */
@Component
class RawMessageRepositoryImpl(
    private val jpaRepository: RawMessageJpaRepository,
) : RawMessageRepository {

    override fun findById(id: Long): RawMessage? =
        jpaRepository.findByIdOrNull(id)?.toDomain()

    override fun findByChannelIdAndTelegramMessageId(
        channelId: Long,
        telegramMessageId: Long,
    ): RawMessage? =
        jpaRepository.findByChannelIdAndTelegramMessageId(channelId, telegramMessageId)?.toDomain()

    override fun findUnprocessed(limit: Int): List<RawMessage> =
        jpaRepository.findAllByProcessedFalseOrderBySentAtAsc()
            .take(limit)
            .map { it.toDomain() }

    override fun findByChannelId(channelId: Long): List<RawMessage> =
        jpaRepository.findAllByChannelId(channelId).map { it.toDomain() }

    override fun save(message: RawMessage): RawMessage {
        val entity = RawMessageEntity.fromDomain(message)
        return jpaRepository.save(entity).toDomain()
    }

    override fun saveAll(messages: List<RawMessage>): List<RawMessage> =
        jpaRepository.saveAll(messages.map { RawMessageEntity.fromDomain(it) })
            .map { it.toDomain() }

    override fun existsByChannelIdAndTelegramMessageId(
        channelId: Long,
        telegramMessageId: Long,
    ): Boolean =
        jpaRepository.existsByChannelIdAndTelegramMessageId(channelId, telegramMessageId)
}
