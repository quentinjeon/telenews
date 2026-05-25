package com.telenews.infrastructure.persistence.channel

import com.telenews.domain.channel.ChannelStatus
import com.telenews.domain.channel.SourceType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

/**
 * Spring Data JPA 리포지토리
 */
@Repository
interface ChannelJpaRepository : JpaRepository<ChannelEntity, Long> {
    fun findByTelegramId(telegramId: String): ChannelEntity?

    fun findAllByStatus(status: ChannelStatus): List<ChannelEntity>

    fun findAllBySourceType(sourceType: SourceType): List<ChannelEntity>

    fun findAllByStatusAndSourceType(
        status: ChannelStatus,
        sourceType: SourceType,
    ): List<ChannelEntity>

    fun existsByTelegramId(telegramId: String): Boolean

    fun existsByRssUrl(rssUrl: String): Boolean

    @Query(
        """
        SELECT c FROM ChannelEntity c 
        WHERE c.status = 'ACTIVE' 
        AND (c.lastScrapedAt IS NULL 
             OR TIMESTAMPDIFF(SECOND, c.lastScrapedAt, CURRENT_TIMESTAMP) >= c.scrapeIntervalSeconds)
    """,
    )
    fun findChannelsNeedingScraping(): List<ChannelEntity>
}
