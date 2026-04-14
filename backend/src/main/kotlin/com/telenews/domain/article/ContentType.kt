package com.telenews.domain.article

/**
 * 콘텐츠 유형 — 통합 콘텐츠 모델의 핵심 구분자
 *
 * - NEWS: 뉴스 기사 (텔레그램, RSS)
 * - DISCLOSURE: 공시 (DART, KIND)
 * - RESEARCH: 증권사 리서치 리포트
 */
enum class ContentType(val displayName: String) {
    NEWS("뉴스"),
    DISCLOSURE("공시"),
    RESEARCH("리서치"),
    ;

    companion object {
        fun fromString(value: String): ContentType =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: NEWS
    }
}
