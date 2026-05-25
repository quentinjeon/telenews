package com.telenews.domain.user

import java.time.Instant

/**
 * 사용자 ↔ Telegram chat 매핑.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D3
 *
 * Lifecycle:
 *   1. 프론트에서 사용자가 "Telegram 봇 연결" 클릭
 *   2. 백엔드가 [linkToken] 발급 + row 저장 ([linkedAt] = null, [expiresAt] = +15분)
 *   3. 프론트는 `t.me/{botUsername}?start={linkToken}` 딥링크 노출
 *   4. 사용자가 클릭 → Telegram 봇이 `/start {token}` 수신
 *   5. 백엔드가 token 으로 row 찾음 + [telegramChatId] 채움 + [linkedAt] 기록
 *   6. 활성 chat_id 가 됨. 이후 Brief 발송은 이 chat 으로
 *
 * 같은 user 가 여러 row 보유 가능 (재발급 시). 가장 최근 [linkedAt] 가 활성.
 */
data class UserTelegramLink(
    val id: Long? = null,
    val userId: Long,
    val linkToken: String,
    val telegramChatId: Long? = null,
    val telegramUsername: String? = null,
    val linkedAt: Instant? = null,
    val expiresAt: Instant,
    val createdAt: Instant = Instant.now(),
) {
    /** linked 됐고 not expired (어차피 link 되면 만료 무관) → 활성. */
    val isActive: Boolean get() = linkedAt != null && telegramChatId != null

    /** linked 되지 않은 상태에서만 만료 의미. */
    val isExpired: Boolean get() = linkedAt == null && Instant.now().isAfter(expiresAt)

    fun claim(
        chatId: Long,
        username: String?,
    ): UserTelegramLink =
        copy(
            telegramChatId = chatId,
            telegramUsername = username,
            linkedAt = Instant.now(),
        )

    companion object {
        const val TOKEN_TTL_MINUTES = 15L
    }
}
