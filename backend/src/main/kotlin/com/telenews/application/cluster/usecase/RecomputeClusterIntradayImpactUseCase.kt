package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.service.ClusterRankingWeightsProvider
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.article.DisclosureTypeWeights
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterIntradayImpact
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.StockIntradayPriceRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.min

/**
 * 클러스터 단위 분봉 임팩트 시그널 재계산.
 *
 * 멤버별 (stock_code, publishedAt) 윈도우 분봉을 DB 캐시에서만 조회 — 외부 API 호출 없음.
 * 데이터 미적재 멤버는 스킵, 1건도 데이터 없으면 클러스터는 NULL impact 로 표기.
 *
 * 가중평균: 멤버별 priceChange/volumeAmp 를 [DisclosureTypeWeights] 가중치로 결합.
 * (NEWS 클러스터는 disclosure_details 가 없으므로 stock_code 가 없고, 결과적으로 sampleSize=0 → NULL)
 *
 * Area 1 핵심 산출물. RecomputeClusterSignalsUseCase 가 직후 chained 호출.
 */
@Service
class RecomputeClusterIntradayImpactUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
    private val disclosureDetailRepository: DisclosureDetailRepository,
    private val intradayRepository: StockIntradayPriceRepository,
    private val weightsProvider: ClusterRankingWeightsProvider,
    @Value("\${clustering.intraday.window-minutes:30}")
    private val windowMinutes: Int,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun execute(
        lookbackHours: Long = DEFAULT_LOOKBACK_HOURS,
        batchSize: Int = DEFAULT_BATCH_SIZE,
    ): Result {
        val since = Instant.now().minus(lookbackHours, ChronoUnit.HOURS)
        val clusters = clusterRepository.findActiveSince(since, batchSize)
        if (clusters.isEmpty()) return Result(scanned = 0, updated = 0, nullified = 0)

        val weights = weightsProvider.current()

        var updated = 0
        var nullified = 0
        for (cluster in clusters) {
            val cid = cluster.id ?: continue
            try {
                val impact = computeForCluster(cluster, weights.intradayPriceWeight, weights.intradayVolumeWeight)
                if (impact != null) {
                    clusterRepository.save(cluster.withIntradayImpact(impact))
                    updated++
                } else if (cluster.intradayImpact != null) {
                    // 기존 임팩트가 있는데 이번 사이클엔 데이터 없음 → null 화하지 않고 유지 (stale 보존)
                    // (의도: 장 외 시간/주말에 정보가 사라지지 않도록)
                    // 필요시 stale 표시 로직은 별도 단계에서.
                } else {
                    nullified++
                }
            } catch (e: Exception) {
                log.warn("클러스터 분봉 임팩트 재계산 실패 [clusterId={}]: {}", cid, e.message)
            }
        }

        if (updated > 0 || nullified > 0) {
            log.info(
                "클러스터 분봉 임팩트 재계산: scanned={}, updated={}, no-data={}",
                clusters.size,
                updated,
                nullified,
            )
        }
        return Result(scanned = clusters.size, updated = updated, nullified = nullified)
    }

    /** 단일 클러스터 임팩트 계산 — 데이터 부족 시 null 반환. */
    fun computeForCluster(
        cluster: ArticleCluster,
        priceWeight: Double,
        volumeWeight: Double,
    ): ClusterIntradayImpact? {
        val cid = cluster.id ?: return null
        val members = memberRepository.findByClusterId(cid)
        if (members.isEmpty()) return null

        val articleIds = members.map { it.articleId }
        val articles = articleRepository.findByIds(articleIds).associateBy { it.id }
        val details = disclosureDetailRepository.findByArticleIds(articleIds).associateBy { it.articleId }

        val memberImpacts =
            articleIds.mapNotNull { aid ->
                val article = articles[aid] ?: return@mapNotNull null
                val detail = details[aid]
                val stockCode =
                    detail?.stockCode?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                computeMemberImpact(article, detail, stockCode)
            }

        if (memberImpacts.isEmpty()) return null

        val totalWeight = memberImpacts.sumOf { it.weight }
        if (totalWeight <= 0.0) return null

        val avgPriceChange = memberImpacts.sumOf { it.priceChangePct * it.weight } / totalWeight
        val avgVolumeAmp = memberImpacts.sumOf { it.volumeAmplification * it.weight } / totalWeight
        val peakMember = memberImpacts.maxByOrNull { it.volumeAmplification }
        val peakMinute = peakMember?.peakVolumeMinute ?: -1

        val priceImpactNorm = min(abs(avgPriceChange) / PRICE_SATURATION_PCT, 1.0)
        val volumeImpactNorm = min(ln(avgVolumeAmp + 1.0) / LN_VOLUME_DIVISOR, 1.0)
        val impactScore =
            (priceWeight * priceImpactNorm + volumeWeight * volumeImpactNorm)
                .coerceIn(0.0, 1.0)

        val direction = ClusterIntradayImpact.directionOf(avgPriceChange, avgVolumeAmp)

        return ClusterIntradayImpact(
            priceChangePct = round2(avgPriceChange),
            volumeAmplification = round2(avgVolumeAmp),
            peakVolumeMinute = peakMinute,
            impactDirection = direction,
            impactScore = round2(impactScore),
            memberSampleSize = memberImpacts.size,
            windowMinutes = windowMinutes,
            updatedAt = Instant.now(),
        )
    }

    private fun computeMemberImpact(
        article: Article,
        detail: DisclosureDetail,
        stockCode: String,
    ): MemberImpact? {
        val publishedKstRaw =
            (article.publishedAt ?: article.createdAt)
                .atZone(SEOUL_ZONE)
                .toLocalDateTime()
                .withSecond(0)
                .withNano(0)

        val publishedKst = effectiveMarketTime(publishedKstRaw)

        val daysSincePublish = Duration.between(publishedKst, LocalDateTime.now(SEOUL_ZONE)).toDays()
        val interval = if (daysSincePublish <= MIN_1_MAX_DAYS) IntradayInterval.MIN_1 else IntradayInterval.MIN_5

        val windowFrom = publishedKst.minusMinutes(windowMinutes.toLong())
        val windowTo = publishedKst.plusMinutes(windowMinutes.toLong())

        val candles =
            intradayRepository.findByCodeAndIntervalAndTimeRange(
                stockCode = stockCode,
                interval = interval,
                from = windowFrom,
                to = windowTo,
            )
        if (candles.isEmpty()) return null

        val before = candles.filter { it.tradeTime.isBefore(publishedKst) }
        val after = candles.filter { !it.tradeTime.isBefore(publishedKst) }
        if (after.isEmpty()) return null

        val baseVol = if (before.isNotEmpty()) before.map { it.volume }.average() else 0.0
        val avgVolAfter = after.map { it.volume }.average()
        val volumeAmp = if (baseVol > 0) avgVolAfter / baseVol else 0.0

        val first = after.first()
        val last = after.last()
        val priceChange =
            if (first.openPrice > 0) {
                (last.closePrice - first.openPrice).toDouble() / first.openPrice * 100
            } else {
                0.0
            }

        val peakCandle = after.maxByOrNull { it.volume }
        val peakMinute =
            peakCandle?.let {
                Duration.between(publishedKst, it.tradeTime).toMinutes().toInt()
            } ?: -1

        val typeWeight = DisclosureTypeWeights.weightFor(detail.disclosureType)
        return MemberImpact(
            priceChangePct = priceChange,
            volumeAmplification = volumeAmp,
            peakVolumeMinute = peakMinute,
            weight = typeWeight,
        )
    }

    /**
     * 장 외 시간 / 주말 송출 → 직전 거래일 장 마감 30분 전(15:00) 으로 매핑.
     * (GetNewsImpactUseCase 와 동일한 정책)
     */
    private fun effectiveMarketTime(publishedKst: LocalDateTime): LocalDateTime {
        val totalMin = publishedKst.hour * 60 + publishedKst.minute
        val isMarketHours = totalMin in MARKET_OPEN_MIN..MARKET_CLOSE_MIN
        val isWeekday = publishedKst.dayOfWeek.value in 1..5
        if (isMarketHours && isWeekday) return publishedKst

        val effectiveDate =
            when {
                !isWeekday -> {
                    var d = publishedKst.toLocalDate()
                    while (d.dayOfWeek.value > 5) d = d.minusDays(1)
                    d
                }
                totalMin > MARKET_CLOSE_MIN -> publishedKst.toLocalDate()
                else -> publishedKst.toLocalDate().minusDays(1)
            }
        return effectiveDate.atTime(15, 0)
    }

    private fun round2(v: Double): Double = (v * 100).let { kotlin.math.round(it) } / 100.0

    private data class MemberImpact(
        val priceChangePct: Double,
        val volumeAmplification: Double,
        val peakVolumeMinute: Int,
        val weight: Double,
    )

    data class Result(
        val scanned: Int,
        val updated: Int,
        val nullified: Int,
    )

    companion object {
        const val DEFAULT_LOOKBACK_HOURS = 48L
        const val DEFAULT_BATCH_SIZE = 1000

        /** priceChangePct 가 ±5% 면 만점 */
        const val PRICE_SATURATION_PCT = 5.0

        /** volume amplification 10배 ≈ 만점 — ln(10+1) ≈ 2.4 */
        val LN_VOLUME_DIVISOR: Double = ln(11.0)

        private val SEOUL_ZONE = ZoneId.of("Asia/Seoul")
        private const val MARKET_OPEN_MIN = 9 * 60 // 540
        private const val MARKET_CLOSE_MIN = 15 * 60 + 30 // 930
        private const val MIN_1_MAX_DAYS = 6L
    }
}
