package com.telenews.infrastructure.persistence.user

import com.telenews.domain.user.UserTelegramLink
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "user_telegram_links")
class UserTelegramLinkEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    @Column(name = "link_token", nullable = false, length = 64, unique = true)
    val linkToken: String,
    @Column(name = "telegram_chat_id")
    var telegramChatId: Long? = null,
    @Column(name = "telegram_username", length = 64)
    var telegramUsername: String? = null,
    @Column(name = "linked_at")
    var linkedAt: Instant? = null,
    @Column(name = "expires_at", nullable = false)
    val expiresAt: Instant,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): UserTelegramLink =
        UserTelegramLink(
            id = id,
            userId = userId,
            linkToken = linkToken,
            telegramChatId = telegramChatId,
            telegramUsername = telegramUsername,
            linkedAt = linkedAt,
            expiresAt = expiresAt,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(domain: UserTelegramLink): UserTelegramLinkEntity =
            UserTelegramLinkEntity(
                id = domain.id,
                userId = domain.userId,
                linkToken = domain.linkToken,
                telegramChatId = domain.telegramChatId,
                telegramUsername = domain.telegramUsername,
                linkedAt = domain.linkedAt,
                expiresAt = domain.expiresAt,
                createdAt = domain.createdAt,
            )
    }
}
