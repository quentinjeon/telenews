package com.telenews.domain.content

enum class ContentJobStatus(
    val displayName: String,
) {
    PENDING("대기 중"),
    REFINING("정제 중"),
    GENERATING("생성 중"),
    COMPLETED("완료"),
    FAILED("실패"),
    ;

    fun canRetry(): Boolean = this == FAILED

    fun isTerminal(): Boolean = this == COMPLETED || this == FAILED

    fun isRunning(): Boolean = this == REFINING || this == GENERATING

    companion object {
        fun fromString(value: String): ContentJobStatus =
            entries.find { it.name.equals(value, ignoreCase = true) }
                ?: throw IllegalArgumentException("Unknown ContentJobStatus: $value")
    }
}
