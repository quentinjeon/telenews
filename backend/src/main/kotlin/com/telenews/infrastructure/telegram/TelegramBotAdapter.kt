package com.telenews.infrastructure.telegram

import com.telenews.application.scraper.port.TelegramScraperPort
import com.telenews.domain.message.RawMessage
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.time.Instant

/**
 * 텔레그램 Bot API 어댑터
 * - Phase 1: Bot API 기반 채널 메시지 수집
 * - Phase 2: MTProto (TDLib) Python 마이크로서비스로 확장
 */
@Component
class TelegramBotAdapter(
    @Value("\${telegram.bot-token:}")
    private val botToken: String,
    private val restTemplate: RestTemplate,
) : TelegramScraperPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val baseUrl get() = "https://api.telegram.org/bot$botToken"

    override suspend fun scrapeChannel(
        channelUsername: String,
        channelId: Long,
        afterMessageId: Long?,
    ): List<RawMessage> {
        if (botToken.isBlank()) {
            log.warn("텔레그램 봇 토큰이 설정되지 않았습니다. 스크래핑을 건너뜁니다.")
            return emptyList()
        }

        return try {
            val updates = fetchUpdates(afterMessageId)
            updates
                .filter { it.channelUsername == channelUsername }
                .map { update ->
                    RawMessage.create(
                        channelId = channelId,
                        telegramMessageId = update.messageId,
                        content = update.text,
                        sentAt = Instant.ofEpochSecond(update.date),
                    )
                }
        } catch (e: Exception) {
            log.error("텔레그램 스크래핑 실패 [@$channelUsername]: ${e.message}", e)
            emptyList()
        }
    }

    override suspend fun isConnected(): Boolean {
        if (botToken.isBlank()) return false
        return try {
            val response = restTemplate.getForObject("$baseUrl/getMe", Map::class.java)
            @Suppress("UNCHECKED_CAST")
            (response as? Map<String, Any>)?.get("ok") == true
        } catch (e: Exception) {
            log.error("텔레그램 연결 확인 실패: ${e.message}")
            false
        }
    }

    /**
     * Bot API getUpdates 호출
     */
    private fun fetchUpdates(afterMessageId: Long?): List<TelegramUpdate> {
        val url =
            buildString {
                append("$baseUrl/getUpdates?allowed_updates=[\"channel_post\"]")
                if (afterMessageId != null) {
                    append("&offset=${afterMessageId + 1}")
                }
            }

        val response = restTemplate.getForObject(url, TelegramApiResponse::class.java)
        return response?.result?.mapNotNull { it.toTelegramUpdate() } ?: emptyList()
    }
}

/**
 * 텔레그램 API 응답 모델 (내부용)
 */
data class TelegramApiResponse(
    val ok: Boolean = false,
    val result: List<TelegramUpdateRaw> = emptyList(),
)

data class TelegramUpdateRaw(
    val update_id: Long = 0,
    val channel_post: ChannelPost? = null,
) {
    fun toTelegramUpdate(): TelegramUpdate? {
        val post = channel_post ?: return null
        return TelegramUpdate(
            updateId = update_id,
            messageId = post.message_id,
            text = post.text ?: "",
            date = post.date,
            channelUsername = post.chat?.username ?: "",
        )
    }
}

data class ChannelPost(
    val message_id: Long = 0,
    val text: String? = null,
    val date: Long = 0,
    val chat: TelegramChat? = null,
)

data class TelegramChat(
    val id: Long = 0,
    val username: String? = null,
    val title: String? = null,
)

data class TelegramUpdate(
    val updateId: Long,
    val messageId: Long,
    val text: String,
    val date: Long,
    val channelUsername: String,
)
