package com.telenews.infrastructure.persistence.message

import com.telenews.domain.message.RawMessage
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 원본 메시지
 */
@Entity
@Table(
    name = "raw_messages",
    uniqueConstraints = [UniqueConstraint(columnNames = ["channel_id", "telegram_message_id"])],
)
class RawMessageEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "channel_id", nullable = false)
    val channelId: Long,
    @Column(name = "telegram_message_id", nullable = false)
    val telegramMessageId: Long,
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    val content: String,
    @Column(name = "media_url", length = 500)
    val mediaUrl: String? = null,
    @Column(name = "sent_at", nullable = false)
    val sentAt: Instant,
    @Column(nullable = false)
    var processed: Boolean = false,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): RawMessage =
        RawMessage(
            id = id,
            channelId = channelId,
            telegramMessageId = telegramMessageId,
            content = content,
            mediaUrl = mediaUrl,
            sentAt = sentAt,
            processed = processed,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(msg: RawMessage): RawMessageEntity =
            RawMessageEntity(
                id = msg.id,
                channelId = msg.channelId,
                telegramMessageId = msg.telegramMessageId,
                content = msg.content,
                mediaUrl = msg.mediaUrl,
                sentAt = msg.sentAt,
                processed = msg.processed,
                createdAt = msg.createdAt,
            )
    }
}
