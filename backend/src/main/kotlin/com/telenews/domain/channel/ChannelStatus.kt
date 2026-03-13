package com.telenews.domain.channel

/**
 * 채널 상태 열거형
 */
enum class ChannelStatus {
    ACTIVE,
    INACTIVE,
    ;

    fun isActive(): Boolean = this == ACTIVE
}
