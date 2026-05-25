package com.telenews.domain.content

enum class SelectionMode(
    val displayName: String,
) {
    MANUAL("수동 선택"),
    LATEST_N("최신 N개 자동 선택"),
    CLUSTERED("클러스터링 기반 선택"),
    ;

    companion object {
        fun fromString(value: String): SelectionMode =
            entries.find { it.name.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown SelectionMode: $value")
    }
}
