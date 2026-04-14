package com.telenews.domain.article

/**
 * 뉴스 콘텐츠 수집 출처 구분
 * - 어떤 방식으로 기사 본문(full_content)을 수집했는지 추적
 * - 품질 관리 및 소스별 스크래핑 성능 모니터링에 활용
 */
enum class ContentSource(val displayName: String) {
    /** RSS <content:encoded> 태그에서 전문 수집 (고품질) */
    CONTENT_ENCODED("피드 전문"),

    /** 원문 URL 웹 스크래핑으로 전문 수집 */
    WEB_SCRAPED("웹 스크래핑"),

    /** RSS <description> 만 제공됨 (짧은 요약) */
    RSS_FEED("RSS 요약"),

    /** 유료 구독 필요 — 전문 접근 불가 */
    PAYWALL("유료 구독"),

    /** 스크래핑 실패 — RSS description으로 fallback */
    SCRAPE_FAILED("스크래핑 실패"),

    /** 기존 데이터 (V18 마이그레이션 이전, 출처 불명) */
    LEGACY("이전 데이터"),
    ;

    /** 전문이 실제로 수집된 케이스 (품질 지표 계산에 활용) */
    fun isFullContentAvailable(): Boolean = this == CONTENT_ENCODED || this == WEB_SCRAPED

    companion object {
        fun fromString(value: String): ContentSource =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: LEGACY
    }
}
