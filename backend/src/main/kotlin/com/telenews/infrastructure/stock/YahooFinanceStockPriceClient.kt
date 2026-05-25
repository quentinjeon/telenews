package com.telenews.infrastructure.stock

import com.telenews.application.stock.port.StockPriceCollectorPort
import com.telenews.domain.stock.Market
import org.slf4j.LoggerFactory
import org.springframework.http.HttpEntity
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.stereotype.Component
import org.springframework.web.client.RestTemplate
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId

/**
 * Yahoo Finance 비공식 API 기반 주가 수집 어댑터
 * - API Key 불필요 (무료)
 * - KOSPI: {code}.KS, KOSDAQ: {code}.KQ, US: {code} 그대로
 * - URL: https://query2.finance.yahoo.com/v8/finance/chart/{symbol}?interval=1d&range=1y
 */
@Component
class YahooFinanceStockPriceClient(
    private val restTemplate: RestTemplate,
) : StockPriceCollectorPort {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private const val BASE_URL = "https://query2.finance.yahoo.com/v8/finance/chart"
        private val SEOUL_ZONE = ZoneId.of("Asia/Seoul")

        private val RANGE_MAP =
            mapOf(
                30 to "1mo",
                90 to "3mo",
                180 to "6mo",
                365 to "1y",
                730 to "2y",
            )
    }

    override fun fetchPrices(
        stockCode: String,
        market: Market,
        daysBack: Int,
    ): List<StockPriceCollectorPort.StockPriceData> {
        val symbol = toYahooSymbol(stockCode, market)
        val range = resolveRange(daysBack)
        val url = "$BASE_URL/$symbol?interval=1d&range=$range"

        return try {
            val headers =
                HttpHeaders().apply {
                    set("User-Agent", "Mozilla/5.0 (compatible; TeleNews/1.0)")
                    set("Accept", "application/json")
                }
            val response = restTemplate.exchange(url, HttpMethod.GET, HttpEntity<Void>(headers), Map::class.java)
            parseResponse(response.body, symbol)
        } catch (e: Exception) {
            log.warn("Yahoo Finance 주가 수집 실패: symbol={}, error={}", symbol, e.message)
            emptyList()
        }
    }

    /**
     * 종목코드 + 시장 → Yahoo Finance 심볼 변환
     * - KOSPI: 005930 → 005930.KS
     * - KOSDAQ: 035420 → 035420.KQ
     * - NYSE/NASDAQ: AAPL → AAPL
     */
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

    private fun resolveRange(daysBack: Int): String = RANGE_MAP.entries.firstOrNull { daysBack <= it.key }?.value ?: "1y"

    @Suppress("UNCHECKED_CAST")
    private fun parseResponse(
        body: Map<*, *>?,
        symbol: String,
    ): List<StockPriceCollectorPort.StockPriceData> {
        val chart = body?.get("chart") as? Map<String, Any> ?: return emptyList()
        val result =
            (chart["result"] as? List<Map<String, Any>>)?.firstOrNull() ?: run {
                val error = chart["error"] as? Map<String, Any>
                if (error != null) {
                    log.warn("Yahoo Finance API 오류: symbol={}, error={}", symbol, error["description"])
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

        val results = mutableListOf<StockPriceCollectorPort.StockPriceData>()

        for (i in timestamps.indices) {
            val open = opens.getOrNull(i)?.toLong() ?: continue
            val high = highs.getOrNull(i)?.toLong() ?: continue
            val low = lows.getOrNull(i)?.toLong() ?: continue
            val close = closes.getOrNull(i)?.toLong() ?: continue
            val volume = volumes.getOrNull(i)?.toLong() ?: 0L

            // 데이터 유효성 검사 (0이거나 음수이면 스킵)
            if (open <= 0 || high <= 0 || low <= 0 || close <= 0) continue

            val tradeDate =
                Instant
                    .ofEpochSecond(timestamps[i].toLong())
                    .atZone(SEOUL_ZONE)
                    .toLocalDate()

            // 전일 대비 등락률 계산
            val prevClose = if (i > 0) closes.getOrNull(i - 1)?.toDouble() else null
            val changePct =
                if (prevClose != null && prevClose > 0) {
                    BigDecimal((close - prevClose) / prevClose * 100)
                        .setScale(2, RoundingMode.HALF_UP)
                } else {
                    null
                }

            results.add(
                StockPriceCollectorPort.StockPriceData(
                    tradeDate = tradeDate,
                    openPrice = open,
                    highPrice = high,
                    lowPrice = low,
                    closePrice = close,
                    volume = volume,
                    changePct = changePct,
                ),
            )
        }

        log.debug("Yahoo Finance 수집 완료: symbol={}, {}건", symbol, results.size)
        return results
    }
}
