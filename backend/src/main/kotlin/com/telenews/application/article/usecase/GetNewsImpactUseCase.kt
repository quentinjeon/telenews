package com.telenews.application.article.usecase

import com.telenews.application.article.dto.BaselineMetrics
import com.telenews.application.article.dto.ImpactMetrics
import com.telenews.application.article.dto.IntradayCandle
import com.telenews.application.article.dto.NewsImpactResponse
import com.telenews.application.stock.usecase.CollectIntradayPricesUseCase
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.common.DomainException
import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.Market
import com.telenews.domain.stock.StockIntradayPrice
import com.telenews.domain.stock.StockIntradayPriceRepository
import com.telenews.domain.stock.StockRepository
import com.telenews.domain.stock.StockTagRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs

/**
 * 뉴스 송출 시각 ± 윈도우 분봉 임팩트 분석.
 *
 * 알고리즘:
 *   1. article.publishedAt (없으면 createdAt) 을 KST 분 단위로 절삭
 *   2. 분봉 인터벌 자동 결정: 7일 이내면 MIN_1, 아니면 MIN_5
 *   3. CollectIntradayUseCase.ensureRange 로 DB 캐시 + lazy Yahoo fetch
 *   4. publishedAt 기준 이전 N개를 baseline, 이후 N개를 impact 윈도우로 분리
 *   5. volumeSpikeRatio = avgVolumeAfter / avgVolumeBaseline (0 분모 가드)
 *   6. priceChangePct = (lastClose − firstOpen) / firstOpen × 100
 *
 * Lazy-fetch: DB 캐시가 충분하면 Yahoo 호출 0회. cacheHit 플래그로 응답에 표기.
 */
@Service
@Transactional
class GetNewsImpactUseCase(
    private val articleRepository: ArticleRepository,
    private val stockTagRepository: StockTagRepository,
    private val stockRepository: StockRepository,
    private val intradayRepository: StockIntradayPriceRepository,
    private val collectIntradayUseCase: CollectIntradayPricesUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private val SEOUL_ZONE = ZoneId.of("Asia/Seoul")
        private const val DEFAULT_WINDOW_MIN = 60

        /** 1분봉 가능한 Yahoo 윈도우 — 7일 안전 마진 (Naver 는 당일만이라 따로 처리) */
        private const val MIN_1_MAX_DAYS = 6L

        /** 한국 거래소 장 시작/종료 (KST 분 단위) */
        private const val MARKET_OPEN_MIN = 9 * 60 // 540
        private const val MARKET_CLOSE_MIN = 15 * 60 + 30 // 930
    }

    fun execute(
        articleId: Long,
        stockCode: String? = null,
        windowMinutes: Int = DEFAULT_WINDOW_MIN,
    ): NewsImpactResponse {
        val article =
            articleRepository.findById(articleId)
                ?: throw DomainException.ArticleNotFound(articleId)

        // 뉴스 송출 시각 — KST 로 변환
        val publishedKstRaw =
            (article.publishedAt ?: article.createdAt)
                .atZone(SEOUL_ZONE)
                .toLocalDateTime()
                .withSecond(0)
                .withNano(0)

        // 장 외 시간(15:30 이후 또는 09:00 이전) 송출 → effective 시점을 직전 거래일 장 마감 30분 전(15:00) 으로 이동.
        // baseline = 14:00~15:00, impact = 15:00~15:30 으로 자연스럽게 분할됨.
        val publishedTotalMin = publishedKstRaw.hour * 60 + publishedKstRaw.minute
        val isAfterHours = publishedTotalMin !in MARKET_OPEN_MIN..MARKET_CLOSE_MIN
        val publishedKst =
            if (isAfterHours) {
                val effectiveDate =
                    if (publishedTotalMin > MARKET_CLOSE_MIN) {
                        publishedKstRaw.toLocalDate()
                    } else {
                        publishedKstRaw.toLocalDate().minusDays(1)
                    }
                effectiveDate.atTime(15, 0)
            } else {
                publishedKstRaw
            }
        val afterHoursMessage =
            if (isAfterHours) {
                "장 외 시간 송출 — 직전 거래일 장 마감 ±30분 분봉으로 대체 표시 (실제 송출: $publishedKstRaw KST)"
            } else {
                null
            }

        // 분석 대상 종목 결정
        val targetStockCode =
            stockCode ?: resolveStockCodeFromTags(articleId)
                ?: throw IllegalArgumentException(
                    "기사에 매칭된 종목이 없습니다. stockCode 파라미터로 명시하거나 article_stock_tags 가 필요합니다.",
                )
        val stock =
            stockRepository.findByCode(targetStockCode.uppercase())
                ?: throw DomainException.StockNotFound(targetStockCode)

        // 분봉 인터벌 자동 결정 (송출 시각 ~ 현재 사이 일수)
        val daysSincePublish = Duration.between(publishedKst, LocalDateTime.now(SEOUL_ZONE)).toDays()
        val interval = if (daysSincePublish <= MIN_1_MAX_DAYS) IntradayInterval.MIN_1 else IntradayInterval.MIN_5

        // 장 외 시간 effective 시점(15:00) 기준 — baseline 60분 + 마감까지 30분.
        val windowFrom = publishedKst.minusMinutes(windowMinutes.toLong())
        val windowTo =
            if (isAfterHours) {
                publishedKst.plusMinutes(30)
            } else {
                publishedKst.plusMinutes(windowMinutes.toLong())
            }

        // 캐시 hit 여부 사전 판단 — ensureRange 호출 전후 row 수 비교
        val beforeCount =
            intradayRepository
                .findByCodeAndIntervalAndTimeRange(targetStockCode, interval, windowFrom, windowTo)
                .size
        val candles =
            collectIntradayUseCase.ensureRange(
                stockCode = targetStockCode,
                market = Market.valueOf(stock.market.name),
                interval = interval,
                from = windowFrom,
                to = windowTo,
            )
        val cacheHit = beforeCount == candles.size && candles.isNotEmpty()

        if (candles.isEmpty()) {
            return NewsImpactResponse(
                articleId = articleId,
                stockCode = targetStockCode,
                stockName = stock.name,
                market = stock.market.name,
                publishedAt = publishedKst,
                interval = interval.name,
                windowMinutes = windowMinutes,
                candles = emptyList(),
                baseline = BaselineMetrics(0.0, 0.0, 0),
                impact = ImpactMetrics(0.0, 0.0, 0.0, 0L, -1),
                cacheHit = false,
                message = "해당 시간대 분봉 데이터가 없습니다 (장 외 시간 또는 Yahoo 미제공).",
            )
        }

        val before = candles.filter { it.tradeTime.isBefore(publishedKst) }
        val after = candles.filter { !it.tradeTime.isBefore(publishedKst) }

        val baseline = computeBaseline(before)
        val impact = computeImpact(after, baseline, publishedKst)

        val candleDtos =
            candles.map {
                IntradayCandle(
                    time = it.tradeTime,
                    open = it.openPrice,
                    high = it.highPrice,
                    low = it.lowPrice,
                    close = it.closePrice,
                    volume = it.volume,
                    afterPublish = !it.tradeTime.isBefore(publishedKst),
                )
            }

        return NewsImpactResponse(
            articleId = articleId,
            stockCode = targetStockCode,
            stockName = stock.name,
            market = stock.market.name,
            publishedAt = publishedKst,
            interval = interval.name,
            windowMinutes = windowMinutes,
            candles = candleDtos,
            baseline = baseline,
            impact = impact,
            cacheHit = cacheHit,
            message = afterHoursMessage,
        )
    }

    private fun resolveStockCodeFromTags(articleId: Long): String? {
        val tags = stockTagRepository.findByArticleId(articleId)
        if (tags.isEmpty()) return null
        // relevance 가장 높은 태그 우선
        val best = tags.maxByOrNull { it.relevance } ?: return null
        return stockRepository.findById(best.stockId)?.code
    }

    private fun computeBaseline(before: List<StockIntradayPrice>): BaselineMetrics {
        if (before.isEmpty()) return BaselineMetrics(0.0, 0.0, 0)
        val avgVol = before.map { it.volume }.average()
        val avgClose = before.map { it.closePrice }.average()
        return BaselineMetrics(avgVolume = avgVol, avgClose = avgClose, sampleSize = before.size)
    }

    private fun computeImpact(
        after: List<StockIntradayPrice>,
        baseline: BaselineMetrics,
        publishedAt: LocalDateTime,
    ): ImpactMetrics {
        if (after.isEmpty()) return ImpactMetrics(0.0, 0.0, 0.0, 0L, -1)

        val avgVolAfter = after.map { it.volume }.average()
        val maxVolAfter = after.maxOf { it.volume }
        val peakCandle = after.maxByOrNull { it.volume }
        val peakMinutesAfter =
            peakCandle?.let {
                Duration.between(publishedAt, it.tradeTime).toMinutes().toInt()
            } ?: -1

        val spike = if (baseline.avgVolume > 0) avgVolAfter / baseline.avgVolume else 0.0

        val first = after.first()
        val last = after.last()
        val priceChange =
            if (first.openPrice > 0) {
                (last.closePrice - first.openPrice).toDouble() / first.openPrice * 100
            } else {
                0.0
            }

        return ImpactMetrics(
            volumeSpikeRatio = spike,
            priceChangePct = round2(priceChange),
            avgVolumeAfter = avgVolAfter,
            maxVolumeAfter = maxVolAfter,
            peakMinutesAfter = peakMinutesAfter,
        )
    }

    private fun round2(v: Double): Double = (v * 100).let { kotlin.math.round(it) } / 100.0

    @Suppress("unused")
    private fun signOf(d: Double): Int =
        if (abs(d) < 0.001) {
            0
        } else if (d > 0) {
            1
        } else {
            -1
        }
}
