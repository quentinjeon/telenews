package com.telenews.application.channel.usecase

import com.telenews.application.channel.dto.ChannelResponse
import com.telenews.application.channel.dto.CreateChannelCommand
import com.telenews.application.channel.dto.CreateNewsOutletCommand
import com.telenews.application.channel.dto.UpdateChannelCommand
import com.telenews.application.channel.dto.UpdateLicensePolicyCommand
import com.telenews.application.theme.dto.RssSampleItem
import com.telenews.application.theme.dto.RssValidationResult
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.SourceType
import com.telenews.domain.common.DomainException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import javax.xml.parsers.DocumentBuilderFactory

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
    fun getAllChannels(): List<ChannelResponse> = channelRepository.findAll().map { ChannelResponse.from(it) }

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
        val channel =
            channelRepository.findById(id)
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

        val saved =
            channelRepository.save(
                channel.copy(
                    description = command.description,
                    scrapeIntervalSeconds = command.scrapeIntervalSeconds,
                ),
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

        val channel =
            Channel
                .createNewsOutlet(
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
    fun updateChannel(
        id: Long,
        command: UpdateChannelCommand,
    ): ChannelResponse {
        val channel =
            channelRepository.findById(id)
                ?: throw DomainException.ChannelNotFound(id)

        val updated =
            channel.copy(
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
        val channel =
            channelRepository.findById(id)
                ?: throw DomainException.ChannelNotFound(id)
        val activated = channel.activate()
        return ChannelResponse.from(channelRepository.save(activated))
    }

    /**
     * 채널 비활성화
     */
    @Transactional
    fun deactivateChannel(id: Long): ChannelResponse {
        val channel =
            channelRepository.findById(id)
                ?: throw DomainException.ChannelNotFound(id)
        val deactivated = channel.deactivate()
        return ChannelResponse.from(channelRepository.save(deactivated))
    }

    /**
     * 채널 라이선스 정책 변경.
     * tier만 바뀌면 [ChannelLicensePolicy.forTier]가 권장값을 채우고,
     * 옵션이 함께 오면 그 값으로 덮어쓴다.
     */
    @Transactional
    fun updateLicensePolicy(
        id: Long,
        command: UpdateLicensePolicyCommand,
    ): ChannelResponse {
        val channel =
            channelRepository.findById(id)
                ?: throw DomainException.ChannelNotFound(id)
        val newPolicy = command.applyTo(channel.licensePolicy)
        val saved = channelRepository.save(channel.copy(licensePolicy = newPolicy))
        log.info(
            "채널 라이선스 정책 변경: ${saved.name} ({} → {})",
            channel.licensePolicy.tier,
            newPolicy.tier,
        )
        return ChannelResponse.from(saved)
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

    /**
     * RSS URL 유효성 검증 + 미리보기
     */
    fun validateRssUrl(url: String): RssValidationResult {
        return try {
            val client =
                HttpClient
                    .newBuilder()
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build()

            val request =
                HttpRequest
                    .newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "TeleNews RSS Validator/1.0")
                    .GET()
                    .build()

            val response = client.send(request, HttpResponse.BodyHandlers.ofString())

            if (response.statusCode() != 200) {
                return RssValidationResult(
                    valid = false,
                    url = url,
                    errorMessage = "HTTP ${response.statusCode()} 응답",
                )
            }

            val body = response.body()
            val factory = DocumentBuilderFactory.newInstance()
            factory.isNamespaceAware = false
            val builder = factory.newDocumentBuilder()
            val doc = builder.parse(body.byteInputStream())
            doc.documentElement.normalize()

            val rootTag = doc.documentElement.tagName

            // RSS 2.0 또는 Atom 형식 확인
            if (rootTag != "rss" && rootTag != "feed") {
                return RssValidationResult(
                    valid = false,
                    url = url,
                    errorMessage = "RSS/Atom 형식이 아닙니다 (root: $rootTag)",
                )
            }

            val title: String?
            val description: String?
            val sampleItems: List<RssSampleItem>

            if (rootTag == "rss") {
                // RSS 2.0
                val channel = doc.getElementsByTagName("channel").item(0)
                title = getChildText(channel, "title")
                description = getChildText(channel, "description")

                val items = doc.getElementsByTagName("item")
                sampleItems =
                    (0 until minOf(items.length, 3)).map { i ->
                        val item = items.item(i)
                        RssSampleItem(
                            title = getChildText(item, "title") ?: "(제목 없음)",
                            link = getChildText(item, "link"),
                            publishedAt = getChildText(item, "pubDate"),
                        )
                    }
            } else {
                // Atom
                title = getChildText(doc.documentElement, "title")
                description = getChildText(doc.documentElement, "subtitle")

                val entries = doc.getElementsByTagName("entry")
                sampleItems =
                    (0 until minOf(entries.length, 3)).map { i ->
                        val entry = entries.item(i)
                        RssSampleItem(
                            title = getChildText(entry, "title") ?: "(제목 없음)",
                            link = getChildAttribute(entry, "link", "href"),
                            publishedAt =
                                getChildText(entry, "published")
                                    ?: getChildText(entry, "updated"),
                        )
                    }
            }

            val itemCount =
                if (rootTag == "rss") {
                    doc.getElementsByTagName("item").length
                } else {
                    doc.getElementsByTagName("entry").length
                }

            RssValidationResult(
                valid = true,
                url = url,
                title = title,
                description = description,
                itemCount = itemCount,
                sampleItems = sampleItems,
            )
        } catch (e: Exception) {
            log.warn("RSS URL 검증 실패: $url", e)
            RssValidationResult(
                valid = false,
                url = url,
                errorMessage = "RSS 파싱 실패: ${e.message}",
            )
        }
    }

    private fun getChildText(
        node: org.w3c.dom.Node,
        tagName: String,
    ): String? {
        if (node is org.w3c.dom.Element) {
            val elements = node.getElementsByTagName(tagName)
            if (elements.length > 0) {
                return elements.item(0)?.textContent?.trim()
            }
        }
        return null
    }

    private fun getChildAttribute(
        node: org.w3c.dom.Node,
        tagName: String,
        attrName: String,
    ): String? {
        if (node is org.w3c.dom.Element) {
            val elements = node.getElementsByTagName(tagName)
            if (elements.length > 0) {
                val element = elements.item(0) as? org.w3c.dom.Element
                return element?.getAttribute(attrName)?.takeIf { it.isNotBlank() }
            }
        }
        return null
    }
}
