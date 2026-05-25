package com.telenews.domain.article

/**
 * 뉴스 아티클 카테고리
 * - moneytoring.ai 스타일의 금융 중심 카테고리
 */
enum class ArticleCategory(
    val displayName: String,
) {
    ECONOMY("경제"),
    STOCK("주식"),
    CRYPTO("암호화폐"),
    FOREX("외환"),
    REAL_ESTATE("부동산"),
    TECH("IT/기술"),
    STARTUP("스타트업"),
    POLITICS("정치"),
    GLOBAL("해외"),
    SPORTS("스포츠"),
    ENTERTAINMENT("연예"),
    SOCIETY("사회"),
    DISCLOSURE("공시"),
    OTHERS("기타"),
    ;

    /**
     * 자동 발행 화이트리스트 카테고리 여부
     * - 투자 도메인 + 글로벌 + 공시는 자동 발행 가능
     * - 스포츠/연예/사회는 명시적 수동 발행 필요
     */
    fun isAutoPublishWhitelist(): Boolean =
        when (this) {
            ECONOMY, STOCK, CRYPTO, FOREX, REAL_ESTATE, TECH, STARTUP, POLITICS, GLOBAL, DISCLOSURE -> true
            SPORTS, ENTERTAINMENT, SOCIETY, OTHERS -> false
        }

    companion object {
        fun fromString(value: String): ArticleCategory = entries.find { it.name.equals(value, ignoreCase = true) } ?: OTHERS

        /**
         * 테마 slug → ArticleCategory 매핑
         * - 분류 규칙이 매칭된 테마의 slug를 기반으로 기사 카테고리 결정
         * - 여러 테마가 매칭될 경우, 우선순위가 가장 높은 규칙의 테마가 적용됨
         */
        fun fromThemeSlug(slug: String): ArticleCategory =
            when (slug) {
                "economy" -> ECONOMY
                "stock" -> STOCK
                "crypto" -> CRYPTO
                "real-estate" -> REAL_ESTATE
                "tech" -> TECH
                "semiconductor" -> TECH
                "ai" -> TECH
                "startup" -> STARTUP
                "energy" -> OTHERS
                "bio-health" -> OTHERS
                "politics" -> POLITICS
                "global" -> GLOBAL
                "sports" -> SPORTS
                "entertainment" -> ENTERTAINMENT
                "society" -> SOCIETY
                else -> OTHERS
            }
    }
}
