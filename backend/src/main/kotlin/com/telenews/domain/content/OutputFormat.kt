package com.telenews.domain.content

enum class OutputFormat(
    val displayName: String,
) {
    TWITTER("트위터 스레드"),
    BLOG("블로그 포스트"),
    NEWSLETTER("뉴스레터"),
    REPORT("투자 리포트"),
    ;

    companion object {
        fun fromString(value: String): OutputFormat =
            entries.find { it.name.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown OutputFormat: $value")
    }
}
