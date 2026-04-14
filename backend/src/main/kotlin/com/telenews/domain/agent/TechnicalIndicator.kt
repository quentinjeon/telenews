package com.telenews.domain.agent

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/**
 * 기술적 지표 캐시 도메인 엔티티
 * - ChartAgent가 stock_prices를 기반으로 계산한 결과를 캐싱
 */
data class TechnicalIndicator(
    val id: Long? = null,
    val stockCode: String,
    val tradeDate: LocalDate,

    // RSI
    val rsi14: BigDecimal? = null,

    // MACD
    val macdLine: BigDecimal? = null,
    val macdSignal: BigDecimal? = null,
    val macdHistogram: BigDecimal? = null,

    // 볼린저 밴드
    val bollingerUpper: Long? = null,
    val bollingerMiddle: Long? = null,
    val bollingerLower: Long? = null,

    // 이동평균선
    val ma5: Long? = null,
    val ma20: Long? = null,
    val ma60: Long? = null,
    val ma120: Long? = null,

    // 종합 판단
    val trendDirection: TrendDirection? = null,
    val maAlignment: MaAlignment? = null,

    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    /**
     * RSI 과매수 판단 (70 이상)
     */
    fun isOverbought(): Boolean = rsi14?.let { it > BigDecimal("70") } ?: false

    /**
     * RSI 과매도 판단 (30 이하)
     */
    fun isOversold(): Boolean = rsi14?.let { it < BigDecimal("30") } ?: false

    /**
     * MACD 골든크로스 (히스토그램 양수 전환)
     */
    fun isMacdBullish(): Boolean = macdHistogram?.let { it > BigDecimal.ZERO } ?: false

    /**
     * 볼린저 상단 돌파 여부 확인 (주가를 받아서)
     */
    fun isBollingerUpperBreak(currentPrice: Long): Boolean =
        bollingerUpper?.let { currentPrice > it } ?: false

    /**
     * 볼린저 하단 이탈 여부 확인
     */
    fun isBollingerLowerBreak(currentPrice: Long): Boolean =
        bollingerLower?.let { currentPrice < it } ?: false
}

/**
 * 추세 방향
 */
enum class TrendDirection {
    UP, DOWN, SIDEWAYS;

    companion object {
        fun fromString(value: String?): TrendDirection? =
            value?.let { entries.find { e -> e.name == it.uppercase() } }
    }
}

/**
 * 이동평균 배열
 */
enum class MaAlignment {
    GOLDEN,  // 정배열 (단기 > 장기)
    DEATH,   // 역배열 (단기 < 장기)
    MIXED,   // 혼합
    ;

    companion object {
        fun fromString(value: String?): MaAlignment? =
            value?.let { entries.find { e -> e.name == it.uppercase() } }
    }
}
