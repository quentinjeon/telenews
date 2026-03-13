package com.telenews.domain.channel

/**
 * 뉴스 소스 유형
 * - TELEGRAM: 텔레그램 채널
 * - NEWS_OUTLET: 신문사/언론사 (RSS/API)
 */
enum class SourceType(val displayName: String) {
    TELEGRAM("텔레그램"),
    NEWS_OUTLET("신문사/언론사"),
    ;

    companion object {
        fun fromString(value: String): SourceType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: TELEGRAM
    }
}
