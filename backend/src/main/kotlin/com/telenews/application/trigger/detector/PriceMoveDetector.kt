package com.telenews.application.trigger.detector

import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.StockIntradayPriceRepository
import com.telenews.domain.trigger.Trigger
import com.telenews.domain.trigger.TriggerPayload
import com.telenews.domain.trigger.TriggerType
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * T1 — 가격 이상 변동 detector.
 *
 * PRD: Docs/prd/20260525-why-moved-wedge-v2-prd.md §7.1
 *
 * 룰 (v2 PRD §7.1):
 *  - 15분 윈도우 가격 변화율 |ΔPct| ≥ priceThreshold (기본 3%) OR
 *  - σ-기반 통계적 이상치 — 최근 N개 1분봉 returns 의 표준편차 σ 대비 sigmaThreshold (기본 2.0) 초과
 *
 * 둘 중 하나라도 만족하면 Trigger 발동. 두 시그널이 다른 정보 가치를 가짐
 * (절대 변화 vs 변동성-상대 변화).
 *
 * 데이터 소스: stock_intraday_prices (V33). 1분봉 기준. 데이터 부족 (windowMinutes
 * 안에 필요한 bar 수 미달) 시 null 반환 — 트리거 미발동.
 */
@Component
class PriceMoveDetector(
    private val intradayRepo: StockIntradayPriceRepository,
    @Value("\${trigger.t1.window-minutes:15}")
    private val windowMinutes: Int,
    @Value("\${trigger.t1.price-threshold-pct:3.0}")
    private val priceThresholdPct: Double,
    @Value("\${trigger.t1.sigma-threshold:2.0}")
    private val sigmaThreshold: Double,
    @Value("\${trigger.t1.sigma-lookback-bars:60}")
    private val sigmaLookbackBars: Int,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val zoneKst = ZoneId.of("Asia/Seoul")

    /**
     * Returns a trigger if (ticker) currently exhibits a T1 event at [now].
     *
     * Pure detector — caller does dedup + fan-out. userId is wired up at the
     * orchestrator level since detection is per-ticker, not per-(user, ticker).
     *
     * @return Pair of (payload, currentPrice) for the orchestrator to build
     *         per-user Trigger objects, or null if no event.
     */
    fun detect(
        ticker: String,
        now: Instant = Instant.now(),
    ): TriggerPayload.PriceMove? {
        val nowLdt = LocalDateTime.ofInstant(now, zoneKst)
        // Fetch a generous window — sigmaLookbackBars + windowMinutes worth of 1m bars.
        val barsNeeded = (sigmaLookbackBars + windowMinutes + 5)
        val fromLdt = nowLdt.minusMinutes(barsNeeded.toLong())

        val bars =
            intradayRepo
                .findByCodeAndIntervalAndTimeRange(
                    stockCode = ticker,
                    interval = IntradayInterval.MIN_1,
                    from = fromLdt,
                    to = nowLdt,
                ).sortedBy { it.tradeTime }

        if (bars.size < windowMinutes + 2) {
            // Not enough data — silently skip. This is *expected* for tickers we
            // haven't been polling. The CollectIntradayPricesUseCase will fill in.
            return null
        }

        val current = bars.last()
        // Baseline = first bar within the windowMinutes range
        val windowStart = nowLdt.minusMinutes(windowMinutes.toLong())
        val baseline =
            bars.firstOrNull { !it.tradeTime.isBefore(windowStart) }
                ?: return null

        val changePct = pctChange(baseline.closePrice, current.closePrice)
        val sigma = sigmaOfReturns(bars.takeLast(sigmaLookbackBars + 1))

        val priceTrigger = abs(changePct) >= priceThresholdPct
        val sigmaTrigger = sigma > 0 && abs(changePct / sigma) >= sigmaThreshold

        if (!priceTrigger && !sigmaTrigger) return null

        log.info(
            "T1 발동 [$ticker] {}min Δ={}% σ={} ({}/{})",
            windowMinutes,
            "%.2f".format(changePct),
            "%.3f".format(sigma),
            if (priceTrigger) "price" else "-",
            if (sigmaTrigger) "sigma" else "-",
        )

        return TriggerPayload.PriceMove(
            windowMinutes = windowMinutes,
            changePct = changePct,
            sigma = sigma,
            baselinePrice = baseline.closePrice,
            currentPrice = current.closePrice,
        )
    }

    /** Build a per-user trigger from a detected payload. */
    fun toTrigger(
        userId: Long,
        ticker: String,
        payload: TriggerPayload.PriceMove,
        at: Instant,
    ): Trigger =
        Trigger(
            userId = userId,
            ticker = ticker,
            type = TriggerType.T1_PRICE_MOVE,
            detectedAt = at,
            payload = payload,
        )

    private fun pctChange(
        from: Long,
        to: Long,
    ): Double {
        if (from == 0L) return 0.0
        return (to - from).toDouble() / from.toDouble() * 100.0
    }

    /** σ of bar-to-bar % returns. */
    private fun sigmaOfReturns(bars: List<com.telenews.domain.stock.StockIntradayPrice>): Double {
        if (bars.size < 2) return 0.0
        val returns = bars.zipWithNext { a, b -> pctChange(a.closePrice, b.closePrice) }
        val mean = returns.average()
        val variance = returns.sumOf { (it - mean) * (it - mean) } / returns.size
        return sqrt(variance)
    }
}
