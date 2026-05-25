package com.telenews.infrastructure.telegram

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.application.notification.port.InlineKeyboard
import com.telenews.application.notification.port.SendResult
import com.telenews.application.notification.port.TelegramOutboundPort
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.HttpStatusCodeException
import org.springframework.web.client.RestTemplate

/**
 * Telegram Bot API outbound — sendMessage 만 책임진다.
 *
 * 인바운드(scrape)는 [TelegramBotAdapter]. 두 어댑터가 같은
 * `telegram.bot-token` 을 공유하지만 책임 분리(SRP)를 위해 클래스를 나눈다.
 *
 * 인박스로 발송 가능한 chat_id 는 [com.telenews.domain.user.UserTelegramLink]
 * 에서 조회하며, 이 어댑터는 chat_id 가 주어진 상태에서 *전송만* 한다.
 */
@Component
class TelegramOutboundAdapter(
    @Value("\${telegram.bot-token:}")
    private val botToken: String,
    private val restTemplate: RestTemplate,
    private val objectMapper: ObjectMapper,
) : TelegramOutboundPort {
    private val log = LoggerFactory.getLogger(javaClass)
    private val baseUrl get() = "https://api.telegram.org/bot$botToken"

    override suspend fun sendMessage(
        chatId: Long,
        text: String,
        parseMode: TelegramOutboundPort.ParseMode,
        inlineKeyboard: InlineKeyboard?,
        disableLinkPreview: Boolean,
    ): SendResult {
        if (botToken.isBlank()) {
            log.warn("telegram.bot-token 미설정 — 발송 건너뜀 (chatId=$chatId)")
            return SendResult.Failure(errorCode = null, description = "bot token not configured")
        }
        if (text.length > MAX_TEXT_LENGTH) {
            log.warn("메시지 길이 초과 (${text.length}>$MAX_TEXT_LENGTH chars). chatId=$chatId")
            return SendResult.Failure(errorCode = null, description = "text too long (${text.length})")
        }

        val payload =
            buildMap<String, Any> {
                put("chat_id", chatId)
                put("text", text)
                when (parseMode) {
                    TelegramOutboundPort.ParseMode.MARKDOWN_V2 -> put("parse_mode", "MarkdownV2")
                    TelegramOutboundPort.ParseMode.HTML -> put("parse_mode", "HTML")
                    TelegramOutboundPort.ParseMode.PLAIN -> { /* no parse_mode */ }
                }
                if (disableLinkPreview) put("disable_web_page_preview", true)
                if (inlineKeyboard != null) put("reply_markup", inlineKeyboard.toBotApi())
            }

        val headers = HttpHeaders().apply { contentType = MediaType.APPLICATION_JSON }
        val body = objectMapper.writeValueAsString(payload)
        val entity = HttpEntity(body, headers)

        return try {
            val response =
                restTemplate.postForObject(
                    "$baseUrl/sendMessage",
                    entity,
                    SendMessageApiResponse::class.java,
                )
            if (response?.ok == true && response.result != null) {
                log.info("telegram sent (chatId=$chatId, messageId=${response.result.message_id})")
                SendResult.Success(messageId = response.result.message_id)
            } else {
                val desc = response?.description ?: "unknown bot api response"
                log.error("telegram send 실패: $desc (chatId=$chatId)")
                SendResult.Failure(errorCode = response?.error_code, description = desc)
            }
        } catch (e: HttpStatusCodeException) {
            val desc = parseErrorDescription(e.responseBodyAsString) ?: e.message ?: "http error"
            log.error("telegram send HTTP 오류 ${e.statusCode}: $desc (chatId=$chatId)")
            SendResult.Failure(errorCode = e.statusCode.value(), description = desc)
        } catch (e: Exception) {
            log.error("telegram send 실패: ${e.message} (chatId=$chatId)", e)
            SendResult.Failure(errorCode = null, description = e.message ?: "unknown error")
        }
    }

    private fun parseErrorDescription(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return runCatching {
            objectMapper
                .readTree(body)
                .path("description")
                .asText()
                .takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun InlineKeyboard.toBotApi(): Map<String, Any> =
        mapOf(
            "inline_keyboard" to
                rows.map { row ->
                    row.map { btn ->
                        when (btn) {
                            is InlineKeyboard.Button.Callback ->
                                mapOf(
                                    "text" to btn.label,
                                    "callback_data" to btn.data,
                                )
                            is InlineKeyboard.Button.Url ->
                                mapOf(
                                    "text" to btn.label,
                                    "url" to btn.url,
                                )
                        }
                    }
                },
        )

    companion object {
        const val MAX_TEXT_LENGTH = 4096
    }
}

/** Bot API sendMessage 응답 — `ok`, `result.message_id`, 실패 시 `description`/`error_code`. */
data class SendMessageApiResponse(
    val ok: Boolean = false,
    val result: SendMessageResult? = null,
    val description: String? = null,
    val error_code: Int? = null,
)

data class SendMessageResult(
    val message_id: Long = 0,
)
