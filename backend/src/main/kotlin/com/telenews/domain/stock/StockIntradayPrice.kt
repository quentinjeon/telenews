package com.telenews.domain.stock

import java.time.LocalDateTime

/**
 * 종목 분봉 가격 (1분/5분).
 * - trade_time 은 KST 기준 분 단위
 * - 뉴스 송출 시각 ± 윈도우 분봉 임팩트 분석에 사용
 */
data class StockIntradayPrice(
    val id: Long? = null,
    val stockCode: String,
    val intervalType: IntradayInterval,
    val tradeTime: LocalDateTime,
    val openPrice: Long,
    val highPrice: Long,
    val lowPrice: Long,
    val closePrice: Long,
    val volume: Long,
    val market: String = "KOSPI",
    val source: String = "YAHOO",
)

enum class IntradayInterval(
    val displayName: String,
    val yahooParam: String,
    val minutes: Int,
) {
    MIN_1("1분봉", "1m", 1),
    MIN_5("5분봉", "5m", 5),
    ;

    companion object {
        fun fromString(value: String): IntradayInterval = entries.find { it.name.equals(value, ignoreCase = true) } ?: MIN_5
    }
}
