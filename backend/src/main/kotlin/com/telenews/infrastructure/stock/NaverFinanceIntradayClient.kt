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
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 네이버 금융 비공식 분봉 API 클라이언트.
 *
 * 엔드포인트: https://api.stock.naver.com/chart/domestic/item/{code}/minute?count=N
 *
 * 응답 (KST):
 *  [{ localDateTime: "20260519090000", openPrice, highPrice, lowPrice, currentPrice, accumulatedTradingVolume }]
 *
 * 장점 (Yahoo 대비):
 *  - 인증 불필요, 무료
 *  - 한국 종목(KOSPI/KOSDAQ) 완전 지원
 *  - 장 종료 후 호출에도 당일 09:00~15:30 분봉 전체 제공
 *  - JSON + KST 시간 (UTC 변환 불필요)
 *
 * 제약:
 *  - 1분봉만 (5분봉 별도 endpoint 미확인 — 1분봉을 클라이언트에서 재집계해야 함)
 *  - count=N 으로 최신 N개만 — 특정 과거 시점 조회 어려움 (당일 + 직전 거래일 정도까지만 실용적)
 *  - 비공식 API — rate limit / 정책 변경 가능성
 */
@Component
class NaverFinanceIntradayClient(
    private val restTemplate: RestTemplate,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private const val BASE_URL = "https://api.stock.naver.com/chart/domestic/item"
        private val NAVER_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")

        /**
         * 한국 거래 종목만 지원. KOSPI/KOSDAQ 만 호출 가치 있음.
         */
        fun supports(market: Market): Boolean = market == Market.KOSPI || market == Market.KOSDAQ
    }

    /**
     * 1분봉 N개 조회 (오래된 → 최신 순).
     *
     * @param count 최대 가져올 분봉 수 (500 = 1.3 거래일 정도). API 한도 미정 — 1000 까지는 검증됨.
     */
    fun fetchMinute(
        stockCode: String,
        market: Market,
        count: Int = 500,
    ): List<StockIntradayPrice> {
        if (!supports(market)) {
            log.debug("Naver: 미지원 시장 {} — 스킵", market)
            return emptyList()
        }

        val url = "$BASE_URL/$stockCode/minute?count=${count.coerceIn(10, 2000)}"
        return try {
            val headers =
                HttpHeaders().apply {
                    set("User-Agent", "Mozilla/5.0 (compatible; TeleNews/1.0)")
                    set("Accept", "application/json")
                    set("Referer", "https://m.stock.naver.com/")
                }
            val response =
                restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    HttpEntity<Void>(headers),
                    List::class.java,
                )
            parse(response.body, stockCode, market)
        } catch (e: Exception) {
            log.warn("Naver 분봉 수집 실패: code={}, err={}", stockCode, e.message)
            emptyList()
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parse(
        body: List<*>?,
        stockCode: String,
        market: Market,
    ): List<StockIntradayPrice> {
        if (body.isNullOrEmpty()) return emptyList()
        val out = mutableListOf<StockIntradayPrice>()
        for (raw in body) {
            val item = raw as? Map<String, Any> ?: continue
            val localStr = item["localDateTime"] as? String ?: continue
            val open = (item["openPrice"] as? Number)?.toLong() ?: continue
            val high = (item["highPrice"] as? Number)?.toLong() ?: continue
            val low = (item["lowPrice"] as? Number)?.toLong() ?: continue
            val close = (item["currentPrice"] as? Number)?.toLong() ?: continue
            val volume = (item["accumulatedTradingVolume"] as? Number)?.toLong() ?: 0L
            if (open <= 0 || high <= 0 || low <= 0 || close <= 0) continue

            val tradeTime =
                try {
                    LocalDateTime.parse(localStr, NAVER_TIME_FORMATTER)
                } catch (_: Exception) {
                    continue
                }

            out.add(
                StockIntradayPrice(
                    stockCode = stockCode,
                    intervalType = IntradayInterval.MIN_1,
                    tradeTime = tradeTime,
                    openPrice = open,
                    highPrice = high,
                    lowPrice = low,
                    closePrice = close,
                    volume = volume,
                    market = market.name,
                    source = "NAVER",
                ),
            )
        }
        log.debug("Naver 분봉 파싱 완료: code={}, rows={}", stockCode, out.size)
        return out
    }
}
