package com.telenews.domain.agent

/**
 * 시그널 유형 — 매매 판단 결과
 */
enum class SignalType(
    val displayName: String,
    val scoreRange: IntRange,
) {
    STRONG_BUY("강력 매수", 60..100),
    BUY("매수", 20..59),
    HOLD("관망", -19..19),
    SELL("매도", -59..-20),
    STRONG_SELL("강력 매도", -100..-60),
    ;

    fun isBuySignal(): Boolean = this == STRONG_BUY || this == BUY

    fun isSellSignal(): Boolean = this == STRONG_SELL || this == SELL

    fun isHoldSignal(): Boolean = this == HOLD

    companion object {
        /**
         * 점수 기반 시그널 유형 자동 결정
         * @param score -100.0 ~ +100.0 범위
         */
        fun fromScore(score: Double): SignalType =
            when {
                score >= 60 -> STRONG_BUY
                score >= 20 -> BUY
                score >= -19 -> HOLD
                score >= -59 -> SELL
                else -> STRONG_SELL
            }

        fun fromString(value: String): SignalType = entries.find { it.name == value.uppercase() } ?: HOLD
    }
}
