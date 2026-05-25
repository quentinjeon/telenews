package com.telenews.domain.content

enum class ContentStatus(
    val displayName: String,
) {
    DRAFT("초안"),
    APPROVED("승인됨"),
    PUBLISHED("발행됨"),
    REJECTED("반려됨"),
    ;

    fun canApprove(): Boolean = this == DRAFT

    fun canReject(): Boolean = this == DRAFT

    fun canPublish(): Boolean = this == APPROVED

    fun canEdit(): Boolean = this == DRAFT || this == APPROVED

    companion object {
        fun fromString(value: String): ContentStatus =
            entries.find { it.name.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown ContentStatus: $value")
    }
}
