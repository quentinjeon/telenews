package com.telenews.application.channel.usecase

import com.telenews.application.channel.dto.ChannelResponse
import com.telenews.application.channel.dto.CreateChannelCommand
import com.telenews.application.channel.dto.CreateNewsOutletCommand
import com.telenews.application.channel.dto.UpdateChannelCommand
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.SourceType
import com.telenews.domain.common.DomainException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 채널/뉴스소스 관리 UseCase
 * - 텔레그램 채널 + 신문사 소스 CRUD
 */
@Service
class ManageChannelUseCase(
    private val channelRepository: ChannelRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 전체 채널 목록 조회
     */
    @Transactional(readOnly = true)
    fun getAllChannels(): List<ChannelResponse> =
        channelRepository.findAll().map { ChannelResponse.from(it) }

    /**
     * 소스 타입별 채널 목록 조회
     */
    @Transactional(readOnly = true)
    fun getChannelsBySourceType(sourceType: SourceType): List<ChannelResponse> =
        channelRepository.findBySourceType(sourceType).map { ChannelResponse.from(it) }

    /**
     * 채널 상세 조회
     */
    @Transactional(readOnly = true)
    fun getChannelById(id: Long): ChannelResponse {
        val channel = channelRepository.findById(id)
            ?: throw DomainException.ChannelNotFound(id)
        return ChannelResponse.from(channel)
    }

    /**
     * 텔레그램 채널 등록
     */
    @Transactional
    fun createChannel(command: CreateChannelCommand): ChannelResponse {
        val channel = Channel.createFromUrl(command.telegramUrl, command.name)

        // 중복 확인
        if (channel.telegramId != null && channelRepository.existsByTelegramId(channel.telegramId)) {
            throw DomainException.ChannelAlreadyExists(channel.telegramId)
        }

        val saved = channelRepository.save(
            channel.copy(
                description = command.description,
                scrapeIntervalSeconds = command.scrapeIntervalSeconds,
            )
        )
        log.info("텔레그램 채널 등록 완료: ${saved.name} (@${saved.telegramId})")
        return ChannelResponse.from(saved)
    }

    /**
     * 신문사 소스 등록
     */
    @Transactional
    fun createNewsOutlet(command: CreateNewsOutletCommand): ChannelResponse {
        // RSS URL 중복 확인
        if (channelRepository.existsByRssUrl(command.rssUrl)) {
            throw DomainException.NewsOutletAlreadyExists(command.rssUrl)
        }

        val channel = Channel.createNewsOutlet(
            name = command.name,
            rssUrl = command.rssUrl,
            websiteUrl = command.websiteUrl,
            description = command.description,
            logoUrl = command.logoUrl,
        ).copy(scrapeIntervalSeconds = command.scrapeIntervalSeconds)

        val saved = channelRepository.save(channel)
        log.info("신문사 소스 등록 완료: ${saved.name} (${saved.rssUrl})")
        return ChannelResponse.from(saved)
    }

    /**
     * 채널 정보 수정
     */
    @Transactional
    fun updateChannel(id: Long, command: UpdateChannelCommand): ChannelResponse {
        val channel = channelRepository.findById(id)
            ?: throw DomainException.ChannelNotFound(id)

        val updated = channel.copy(
            name = command.name ?: channel.name,
            description = command.description ?: channel.description,
            scrapeIntervalSeconds = command.scrapeIntervalSeconds ?: channel.scrapeIntervalSeconds,
            rssUrl = command.rssUrl ?: channel.rssUrl,
            websiteUrl = command.websiteUrl ?: channel.websiteUrl,
            logoUrl = command.logoUrl ?: channel.logoUrl,
        )

        val saved = channelRepository.save(updated)
        return ChannelResponse.from(saved)
    }

    /**
     * 채널 활성화
     */
    @Transactional
    fun activateChannel(id: Long): ChannelResponse {
        val channel = channelRepository.findById(id)
            ?: throw DomainException.ChannelNotFound(id)
        val activated = channel.activate()
        return ChannelResponse.from(channelRepository.save(activated))
    }

    /**
     * 채널 비활성화
     */
    @Transactional
    fun deactivateChannel(id: Long): ChannelResponse {
        val channel = channelRepository.findById(id)
            ?: throw DomainException.ChannelNotFound(id)
        val deactivated = channel.deactivate()
        return ChannelResponse.from(channelRepository.save(deactivated))
    }

    /**
     * 채널 삭제
     */
    @Transactional
    fun deleteChannel(id: Long) {
        if (channelRepository.findById(id) == null) {
            throw DomainException.ChannelNotFound(id)
        }
        channelRepository.deleteById(id)
        log.info("채널 삭제 완료: id=$id")
    }
}
