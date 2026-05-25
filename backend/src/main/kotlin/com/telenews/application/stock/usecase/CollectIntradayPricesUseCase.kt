package com.telenews.application.stock.usecase

import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.Market
import com.telenews.domain.stock.StockIntradayPrice
import com.telenews.domain.stock.StockIntradayPriceRepository
import com.telenews.infrastructure.stock.NaverFinanceIntradayClient
import com.telenews.infrastructure.stock.YahooFinanceIntradayClient
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 분봉 lazy-fetch 프록시 UseCase.
 *
 * 데이터 소스 우선순위:
 *   1. **Naver Finance** (KOSPI/KOSDAQ, 1분봉) — 장 외 시간에도 당일 분봉 제공
 *   2. **Yahoo Finance** fallback (NYSE/NASDAQ 또는 Naver 실패 시)
 *
 * 캐시 정책:
 *   - DB 캐시(stock_intraday_prices) 가 충분하면 외부 호출 0회
 *   - 미스 시 외부에서 받아 upsert (UNIQUE 위반은 existsByKey 로 사전 필터)
 */
@Service
@Transactional
class CollectIntradayPricesUseCase(
    private val intradayRepository: StockIntradayPriceRepository,
    private val naverClient: NaverFinanceIntradayClient,
    private val yahooClient: YahooFinanceIntradayClient,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private val SEOUL_ZONE = ZoneId.of("Asia/Seoul")
    }

    /**
     * 주어진 KST 시간 윈도우에 대한 분봉이 캐시에 충분하면 캐시 반환,
     * 아니면 외부 API 에서 받아 upsert 후 윈도우 내 반환.
     */
    fun ensureRange(
        stockCode: String,
        market: Market,
        interval: IntradayInterval,
        from: LocalDateTime,
        to: LocalDateTime,
    ): List<StockIntradayPrice> {
        val cached = intradayRepository.findByCodeAndIntervalAndTimeRange(stockCode, interval, from, to)
        val expectedMinRows = estimateExpectedRows(interval, from, to)
        if (cached.size >= expectedMinRows && cached.isNotEmpty()) {
            log.debug("분봉 캐시 히트: code={}, interval={}, rows={}", stockCode, interval, cached.size)
            return cached
        }

        // 1) Naver 1분봉 시도 — 한국 종목 + 1분봉 인터벌일 때만
        val fromNaver: List<StockIntradayPrice> =
            if (
                interval == IntradayInterval.MIN_1 && NaverFinanceIntradayClient.supports(market)
            ) {
                naverClient
                    .fetchMinute(stockCode, market, count = 500)
                    .filter { it.tradeTime in from..to }
            } else {
                emptyList()
            }

        if (fromNaver.isNotEmpty()) {
            persistNew(fromNaver, "Naver")
            return fromNaver
        }

        // 2) Yahoo fallback — Naver 빈 응답이거나 미국 시장, 또는 5분봉
        val fromEpoch = from.atZone(SEOUL_ZONE).toEpochSecond()
        val toEpoch = to.atZone(SEOUL_ZONE).toEpochSecond()
        val fromYahoo = yahooClient.fetchIntraday(stockCode, market, interval, fromEpoch, toEpoch)
        if (fromYahoo.isEmpty()) {
            log.warn(
                "분봉 모든 소스 실패: code={}, interval={}, from={}, to={}",
                stockCode,
                interval,
                from,
                to,
            )
            return cached
        }
        persistNew(fromYahoo, "Yahoo")
        return fromYahoo.filter { it.tradeTime in from..to }
    }

    /**
     * 단순히 종목별 최신 N분봉을 받아 캐시에 저장 — 종목 페이지 "오늘 분봉" 위젯용.
     * 윈도우/임팩트 계산은 호출자에서 후처리.
     */
    fun fetchLatestMinutes(
        stockCode: String,
        market: Market,
        count: Int = 400,
    ): List<StockIntradayPrice> {
        if (!NaverFinanceIntradayClient.supports(market)) {
            log.debug("Naver 미지원 — Yahoo 의 latest 분봉은 별도 구현 필요. code={}, market={}", stockCode, market)
            return emptyList()
        }
        val rows = naverClient.fetchMinute(stockCode, market, count)
        if (rows.isNotEmpty()) persistNew(rows, "Naver")
        return rows
    }

    private fun persistNew(
        rows: List<StockIntradayPrice>,
        source: String,
    ) {
        val newRows =
            rows.filter {
                !intradayRepository.existsByKey(it.stockCode, it.intervalType, it.tradeTime)
            }
        if (newRows.isNotEmpty()) {
            intradayRepository.saveAll(newRows)
            log.info(
                "분봉 저장 완료(source={}): code={}, interval={}, saved={} skipped={}",
                source,
                rows.first().stockCode,
                rows.first().intervalType,
                newRows.size,
                rows.size - newRows.size,
            )
        }
    }

    /** 윈도우 분 수 / 인터벌 분 수 의 절반을 캐시 hit 임계값으로 사용 (장 외 시간 윈도우는 0건이어도 정상). */
    private fun estimateExpectedRows(
        interval: IntradayInterval,
        from: LocalDateTime,
        to: LocalDateTime,
    ): Int {
        val totalMinutes =
            java.time.Duration
                .between(from, to)
                .toMinutes()
                .coerceAtLeast(0)
        return (totalMinutes / interval.minutes / 2).toInt().coerceAtLeast(1)
    }
}
