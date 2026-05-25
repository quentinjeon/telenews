package com.telenews.domain.user

interface UserTelegramLinkRepository {
    fun findByLinkToken(token: String): UserTelegramLink?

    /** 사용자의 최근 linked row — 활성 chat_id 조회용. */
    fun findActiveByUserId(userId: Long): UserTelegramLink?

    /** Brief dispatch 직전에 user → chat_id 빠르게 조회. */
    fun findActiveChatIdByUserId(userId: Long): Long?

    fun save(link: UserTelegramLink): UserTelegramLink
}
