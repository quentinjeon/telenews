package com.telenews.infrastructure.persistence.channel

import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.ChannelStatus
import com.telenews.domain.channel.SourceType
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

/**
 * ChannelRepository 포트의 JPA 구현체
 * - 도메인 인터페이스를 인프라 레이어에서 구현 (DIP)
 */
@Component
class ChannelRepositoryImpl(
    private val jpaRepository: ChannelJpaRepository,
) : ChannelRepository {

    override fun findById(id: Long): Channel? =
        jpaRepository.findByIdOrNull(id)?.toDomain()

    override fun findByTelegramId(telegramId: String): Channel? =
        jpaRepository.findByTelegramId(telegramId)?.toDomain()

    override fun findAll(): List<Channel> =
        jpaRepository.findAll().map { it.toDomain() }

    override fun findAllActive(): List<Channel> =
        jpaRepository.findAllByStatus(ChannelStatus.ACTIVE).map { it.toDomain() }

    override fun findBySourceType(sourceType: SourceType): List<Channel> =
        jpaRepository.findAllBySourceType(sourceType).map { it.toDomain() }

    override fun findActiveBySourceType(sourceType: SourceType): List<Channel> =
        jpaRepository.findAllByStatusAndSourceType(ChannelStatus.ACTIVE, sourceType).map { it.toDomain() }

    override fun findChannelsNeedingScraping(): List<Channel> =
        jpaRepository.findChannelsNeedingScraping().map { it.toDomain() }

    override fun save(channel: Channel): Channel {
        val entity = ChannelEntity.fromDomain(channel)
        return jpaRepository.save(entity).toDomain()
    }

    override fun deleteById(id: Long) =
        jpaRepository.deleteById(id)

    override fun existsByTelegramId(telegramId: String): Boolean =
        jpaRepository.existsByTelegramId(telegramId)

    override fun existsByRssUrl(rssUrl: String): Boolean =
        jpaRepository.existsByRssUrl(rssUrl)
}
