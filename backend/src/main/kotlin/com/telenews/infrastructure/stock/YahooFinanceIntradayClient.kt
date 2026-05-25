package com.telenews.infrastructure.stock

import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.Market
import com.telenews.domain.stock.StockIntradayPrice
import org.slf4j.LoggerFactory
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.time.Instant
import java.time.ZoneId

/**
 * Yahoo Finance 분봉(1m/5m) 수집 어댑터.
 * - 1m: 7일까지 / 5m: 60일까지 (Yahoo 공개 제약)
 * - Yahoo timestamp(UTC) → KST(Asia/Seoul) 로 변환하여 저장
 */
@Component
class YahooFinanceIntradayClient(
    private val restTemplate: RestTemplate,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private const val BASE_URL = "https://query2.finance.yahoo.com/v8/finance/chart"
        private val SEOUL_ZONE = ZoneId.of("Asia/Seoul")
    }

    /**
     * @param fromEpoch Yahoo period1 (UTC epoch sec) — 포함
     * @param toEpoch   Yahoo period2 (UTC epoch sec) — 제외
     */
    fun fetchIntraday(
        stockCode: String,
        market: Market,
        interval: IntradayInterval,
        fromEpoch: Long,
        toEpoch: Long,
    ): List<StockIntradayPrice> {
        // 1차 시도 — market 기반 정규 symbol
        val primary = fetchOnce(stockCode, market, interval, fromEpoch, toEpoch)

        // KOSPI/KOSDAQ 간 잘못 분류된 종목 대비 — 1차 결과가 너무 적으면(<5 rows) 반대 suffix 자동 retry.
        // 빈 결과뿐 아니라 "Yahoo가 우연히 다른 종목 매칭으로 1~몇 건만 주는" 케이스도 포함.
        // (예: DB market=KOSPI 인데 실제는 KOSDAQ 인 RF머트리얼즈 327260)
        if (primary.size >= 5 || market !in setOf(Market.KOSPI, Market.KOSDAQ)) {
            return primary
        }

        val flipped = if (market == Market.KOSPI) Market.KOSDAQ else Market.KOSPI
        val retry = fetchOnce(stockCode, flipped, interval, fromEpoch, toEpoch)
        if (retry.size > primary.size) {
            log.info(
                "Yahoo 분봉 suffix retry 성공: code={} market(DB)={} → market(Yahoo)={} primary={} retry={}",
                stockCode,
                market,
                flipped,
                primary.size,
                retry.size,
            )
            return retry
        }
        return primary
    }

    private fun fetchOnce(
        stockCode: String,
        market: Market,
        interval: IntradayInterval,
        fromEpoch: Long,
        toEpoch: Long,
    ): List<StockIntradayPrice> {
        val symbol = toYahooSymbol(stockCode, market)
        val url = "$BASE_URL/$symbol?interval=${interval.yahooParam}&period1=$fromEpoch&period2=$toEpoch"
        return try {
            val headers =
                HttpHeaders().apply {
                    set("User-Agent", "Mozilla/5.0 (compatible; TeleNews/1.0)")
                    set("Accept", "application/json")
                }
            val response =
                restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    HttpEntity<Void>(headers),
                    Map::class.java,
                )
            parse(response.body, symbol, stockCode, market, interval)
        } catch (e: Exception) {
            log.warn(
                "Yahoo Finance 분봉 수집 실패: symbol={}, interval={}, error={}",
                symbol,
                interval,
                e.message,
            )
            emptyList()
        }
    }

    private fun toYahooSymbol(
        stockCode: String,
        market: Market,
    ): String =
        when (market) {
            Market.KOSPI -> "$stockCode.KS"
            Market.KOSDAQ -> "$stockCode.KQ"
            Market.KONEX -> "$stockCode.KN"
            Market.NYSE, Market.NASDAQ -> stockCode.uppercase()
        }

    @Suppress("UNCHECKED_CAST")
    private fun parse(
        body: Map<*, *>?,
        symbol: String,
        stockCode: String,
        market: Market,
        interval: IntradayInterval,
    ): List<StockIntradayPrice> {
        val chart = body?.get("chart") as? Map<String, Any> ?: return emptyList()
        val result =
            (chart["result"] as? List<Map<String, Any>>)?.firstOrNull() ?: run {
                val error = chart["error"] as? Map<String, Any>
                if (error != null) {
                    log.warn("Yahoo 분봉 응답 에러: symbol={}, err={}", symbol, error["description"])
                }
                return emptyList()
            }

        val timestamps = result["timestamp"] as? List<Number> ?: return emptyList()
        val indicators = result["indicators"] as? Map<String, Any> ?: return emptyList()
        val quotes = (indicators["quote"] as? List<Map<String, Any>>)?.firstOrNull() ?: return emptyList()

        val opens = quotes["open"] as? List<Number?> ?: return emptyList()
        val highs = quotes["high"] as? List<Number?> ?: return emptyList()
        val lows = quotes["low"] as? List<Number?> ?: return emptyList()
        val closes = quotes["close"] as? List<Number?> ?: return emptyList()
        val volumes = quotes["volume"] as? List<Number?> ?: return emptyList()

        val out = mutableListOf<StockIntradayPrice>()
        for (i in timestamps.indices) {
            val open = opens.getOrNull(i)?.toLong() ?: continue
            val high = highs.getOrNull(i)?.toLong() ?: continue
            val low = lows.getOrNull(i)?.toLong() ?: continue
            val close = closes.getOrNull(i)?.toLong() ?: continue
            val volume = volumes.getOrNull(i)?.toLong() ?: 0L
            if (open <= 0 || high <= 0 || low <= 0 || close <= 0) continue

            val tradeTime =
                Instant
                    .ofEpochSecond(timestamps[i].toLong())
                    .atZone(SEOUL_ZONE)
                    .toLocalDateTime()

            out.add(
                StockIntradayPrice(
                    stockCode = stockCode,
                    intervalType = interval,
                    tradeTime = tradeTime,
                    openPrice = open,
                    highPrice = high,
                    lowPrice = low,
                    closePrice = close,
                    volume = volume,
                    market = market.name,
                    source = "YAHOO",
                ),
            )
        }
        log.debug(
            "Yahoo 분봉 수집 완료: symbol={}, interval={}, rows={}",
            symbol,
            interval,
            out.size,
        )
        return out
    }
}
