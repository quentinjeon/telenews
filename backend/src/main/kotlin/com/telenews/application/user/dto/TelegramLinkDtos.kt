package com.telenews.application.user.dto

import com.telenews.domain.user.UserTelegramLink
import java.time.Instant

/**
 * Telegram bot deep link 발급 응답.
 *  - `deepLink` 를 그대로 anchor href 로 사용 (예: `t.me/openclaw_brief_bot?start=abc123`)
 *  - `token` 은 프론트가 보관할 필요 없음 — bot 이 `/start {token}` 으로 백엔드에 전달
 *  - `expiresAt` 까지 클릭하지 않으면 새 deep link 재발급 필요
 */
data class CreateTelegramLinkResponse(
    val token: String,
    val deepLink: String,
    val expiresAt: Instant,
)

data class TelegramLinkStatusResponse(
    val linked: Boolean,
    val telegramUsername: String? = null,
    val linkedAt: Instant? = null,
) {
    companion object {
        fun from(link: UserTelegramLink?): TelegramLinkStatusResponse {
            if (link == null) return TelegramLinkStatusResponse(linked = false)
            return TelegramLinkStatusResponse(
                linked = link.isActive,
                telegramUsername = link.telegramUsername,
                linkedAt = link.linkedAt,
            )
        }
    }
}
