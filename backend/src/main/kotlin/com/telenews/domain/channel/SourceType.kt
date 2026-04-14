package com.telenews.domain.channel

/**
 * 뉴스 소스 유형
 * - TELEGRAM: 텔레그램 채널
 * - NEWS_OUTLET: 신문사/언론사 (RSS/API)
 * - DART: DART 전자공시 (Phase 3)
 * - KIND: KIND 거래소공시 (Phase 3)
 * - SECURITIES: 증권사 리서치 (Phase 5)
 */
enum class SourceType(val displayName: String) {
    TELEGRAM("텔레그램"),
    NEWS_OUTLET("신문사/언론사"),
    DART("DART 전자공시"),
    KIND("KIND 거래소공시"),
    SECURITIES("증권사 리서치"),
    ;

    companion object {
        fun fromString(value: String): SourceType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: TELEGRAM
    }
}
