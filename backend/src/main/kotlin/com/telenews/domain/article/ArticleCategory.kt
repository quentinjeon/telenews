package com.telenews.domain.article

/**
 * 뉴스 아티클 카테고리
 * - moneytoring.ai 스타일의 금융 중심 카테고리
 */
enum class ArticleCategory(val displayName: String) {
    ECONOMY("경제"),
    STOCK("주식"),
    CRYPTO("암호화폐"),
    FOREX("외환"),
    REAL_ESTATE("부동산"),
    TECH("IT/기술"),
    STARTUP("스타트업"),
    POLITICS("정치"),
    GLOBAL("해외"),
    OTHERS("기타"),
    ;

    companion object {
        fun fromString(value: String): ArticleCategory =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: OTHERS
    }
}
