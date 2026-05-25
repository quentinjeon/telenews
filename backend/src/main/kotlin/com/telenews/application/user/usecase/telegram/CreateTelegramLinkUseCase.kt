package com.telenews.application.user.usecase.telegram

import com.telenews.application.user.dto.CreateTelegramLinkResponse
import com.telenews.domain.user.UserTelegramLink
import com.telenews.domain.user.UserTelegramLinkRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Base64

/**
 * Telegram bot deep link 발급.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D3
 *
 * 사용 시점: 프론트 `/onboarding` Step 1 에서 "Telegram 봇 연결" 클릭 시 호출.
 * 같은 user 가 여러 번 호출해도 새 row 발급 (가장 최근 linked row 가 활성).
 */
@Service
@Transactional
class CreateTelegramLinkUseCase(
    private val repository: UserTelegramLinkRepository,
    @Value("\${telegram.bot-username:openclaw_brief_bot}")
    private val botUsername: String,
) {
    fun execute(userId: Long): CreateTelegramLinkResponse {
        val token = randomToken()
        val expiresAt = Instant.now().plus(UserTelegramLink.TOKEN_TTL_MINUTES, ChronoUnit.MINUTES)
        val saved =
            repository.save(
                UserTelegramLink(
                    userId = userId,
                    linkToken = token,
                    expiresAt = expiresAt,
                ),
            )
        // Telegram deep link spec: https://core.telegram.org/bots/features#deep-linking
        val deepLink = "https://t.me/$botUsername?start=${saved.linkToken}"
        return CreateTelegramLinkResponse(
            token = saved.linkToken,
            deepLink = deepLink,
            expiresAt = expiresAt,
        )
    }

    /** URL-safe 32 bytes → base64url (44 chars before strip) → 40+ chars 토큰. */
    private fun randomToken(): String {
        val bytes = ByteArray(TOKEN_BYTES)
        SECURE_RANDOM.nextBytes(bytes)
        return URL_ENCODER.encodeToString(bytes).take(TOKEN_LENGTH)
    }

    companion object {
        private const val TOKEN_BYTES = 32
        private const val TOKEN_LENGTH = 40
        private val SECURE_RANDOM = SecureRandom()
        private val URL_ENCODER = Base64.getUrlEncoder().withoutPadding()
    }
}
