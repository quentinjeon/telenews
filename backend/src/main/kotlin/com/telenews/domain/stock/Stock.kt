package com.telenews.domain.stock

import java.time.Instant

/**
 * 도메인 엔티티: 종목
 * - 주식 종목 마스터 데이터
 */
data class Stock(
    val id: Long? = null,
    val code: String,
    val name: String,
    val market: Market = Market.KOSPI,
    val sector: String? = null,
    val dartCorpCode: String? = null,
    val isActive: Boolean = true,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    fun deactivate(): Stock = copy(isActive = false, updatedAt = Instant.now())

    fun activate(): Stock = copy(isActive = true, updatedAt = Instant.now())

    companion object {
        fun create(
            code: String,
            name: String,
            market: Market = Market.KOSPI,
            sector: String? = null,
            dartCorpCode: String? = null,
        ): Stock =
            Stock(
                code = code.trim().uppercase(),
                name = name.trim(),
                market = market,
                sector = sector,
                dartCorpCode = dartCorpCode,
            )
    }
}

/**
 * 주식 시장 유형
 */
enum class Market(
    val displayName: String,
) {
    KOSPI("코스피"),
    KOSDAQ("코스닥"),
    KONEX("코넥스"),
    NYSE("뉴욕증권거래소"),
    NASDAQ("나스닥"),
    ;

    companion object {
        fun fromString(value: String): Market = entries.find { it.name.equals(value, ignoreCase = true) } ?: KOSPI
    }
}
