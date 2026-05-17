package com.telenews.domain.article

/**
 * 아티클 발행 주체
 * - AUTO: 자동 발행 규칙 엔진에 의한 자동 발행
 * - SEMI_AUTO: 규칙 충족 → 관리자 최종 확인 후 발행
 * - MANUAL: 관리자 수동 발행
 */
enum class PublishedBy(val displayName: String) {
    AUTO("자동 발행"),
    SEMI_AUTO("반자동 발행"),
    MANUAL("수동 발행"),
    ;

    companion object {
        fun fromString(value: String): PublishedBy =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: MANUAL
    }
}
