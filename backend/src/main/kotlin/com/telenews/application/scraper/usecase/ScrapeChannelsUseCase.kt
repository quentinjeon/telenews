package com.telenews.application.scraper.usecase

import com.telenews.application.scraper.port.TelegramScraperPort
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.message.RawMessageRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 채널 스크래핑 UseCase
 * - 활성 채널 대상으로 텔레그램 메시지를 수집하여 DB 저장
 */
@Service
class ScrapeChannelsUseCase(
    private val channelRepository: ChannelRepository,
    private val rawMessageRepository: RawMessageRepository,
    private val telegramScraper: TelegramScraperPort,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 스크래핑이 필요한 모든 채널을 순회하며 메시지 수집
     */
    @Transactional
    suspend fun scrapeAllActiveChannels() {
        val channels = channelRepository.findChannelsNeedingScraping()
        log.info("스크래핑 대상 채널 ${channels.size}개")

        channels.forEach { channel ->
            try {
                scrapeChannel(channel)
            } catch (e: Exception) {
                log.error("채널 스크래핑 실패 [${channel.name}]: ${e.message}", e)
            }
        }
    }

    /**
     * 특정 채널 스크래핑
     */
    @Transactional
    suspend fun scrapeChannel(channel: Channel) {
        val username = channel.username ?: return
        log.info("스크래핑 시작: ${channel.name} (@$username)")

        // 텔레그램에서 메시지 수집
        val messages =
            telegramScraper.scrapeChannel(
                channelUsername = username,
                channelId = channel.id!!,
            )

        // 중복 제거 후 저장
        var savedCount = 0
        messages.forEach { msg ->
            val exists =
                rawMessageRepository.existsByChannelIdAndTelegramMessageId(
                    channelId = msg.channelId,
                    telegramMessageId = msg.telegramMessageId,
                )
            if (!exists) {
                rawMessageRepository.save(msg)
                savedCount++
            }
        }

        // 채널 스크래핑 시간 업데이트
        channelRepository.save(channel.markScraped())

        log.info("스크래핑 완료: ${channel.name} — 신규 메시지 ${savedCount}개 저장")
    }
}
