package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.dto.ClusterIntradayImpactResponse
import com.telenews.application.cluster.dto.ClusterIntradayResponse
import com.telenews.application.cluster.dto.ClusterMemberIntradayResponse
import com.telenews.application.cluster.dto.IntradayCandlePoint
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.stock.IntradayInterval
import com.telenews.domain.stock.StockIntradayPriceRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * 클러스터 멤버별 분봉 임팩트 응답 빌더 (Area 7 — 프론트엔드 시각화 데이터).
 *
 * - DB 캐시 분봉만 사용 (외부 API 호출 없음). 캔들 없는 멤버는 빈 캔들 리스트로 응답.
 * - 클러스터 단위 집계(intradayImpact)는 이미 저장된 컬럼을 그대로 노출.
 */
@Service
class GetClusterIntradayUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
    private val disclosureDetailRepository: DisclosureDetailRepository,
    private val intradayRepository: StockIntradayPriceRepository,
    @Value("\${clustering.intraday.window-minutes:30}")
    private val windowMinutes: Int,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional(readOnly = true)
    fun execute(clusterId: Long): ClusterIntradayResponse? {
        val cluster = clusterRepository.findById(clusterId) ?: return null
        val members = memberRepository.findByClusterId(clusterId)
        if (members.isEmpty()) {
            return ClusterIntradayResponse(
                clusterId = clusterId,
                impact = ClusterIntradayImpactResponse.from(cluster.intradayImpact),
                members = emptyList(),
            )
        }

        val articleIds = members.map { it.articleId }
        val articles = articleRepository.findByIds(articleIds).associateBy { it.id }
        val details = disclosureDetailRepository.findByArticleIds(articleIds).associateBy { it.articleId }

        val memberResponses =
            articleIds.mapNotNull { aid ->
                val article = articles[aid] ?: return@mapNotNull null
                val detail = details[aid]
                val stockCode = detail?.stockCode?.takeIf { it.isNotBlank() } ?: return@mapNotNull null

                try {
                    buildMemberIntraday(
                        articleId = aid,
                        title = article.title,
                        publishedAt = article.publishedAt ?: article.createdAt,
                        detail = detail,
                        stockCode = stockCode,
                    )
                } catch (e: Exception) {
                    log.warn("멤버 분봉 응답 빌드 실패 [articleId={}]: {}", aid, e.message)
                    null
                }
            }

        return ClusterIntradayResponse(
            clusterId = clusterId,
            impact = ClusterIntradayImpactResponse.from(cluster.intradayImpact),
            members = memberResponses,
        )
    }

    private fun buildMemberIntraday(
        articleId: Long,
        title: String,
        publishedAt: java.time.Instant,
        detail: DisclosureDetail,
        stockCode: String,
    ): ClusterMemberIntradayResponse {
        val publishedKstRaw =
            publishedAt
                .atZone(SEOUL_ZONE)
                .toLocalDateTime()
                .withSecond(0)
                .withNano(0)

        val publishedKst = effectiveMarketTime(publishedKstRaw)

        val daysSincePublish = Duration.between(publishedKst, LocalDateTime.now(SEOUL_ZONE)).toDays()
        val interval = if (daysSincePublish <= MIN_1_MAX_DAYS) IntradayInterval.MIN_1 else IntradayInterval.MIN_5

        val from = publishedKst.minusMinutes(windowMinutes.toLong())
        val to = publishedKst.plusMinutes(windowMinutes.toLong())

        val candles =
            intradayRepository.findByCodeAndIntervalAndTimeRange(
                stockCode = stockCode,
                interval = interval,
                from = from,
                to = to,
            )

        val candlePoints =
            candles.map {
                IntradayCandlePoint(
                    time = it.tradeTime,
                    open = it.openPrice,
                    high = it.highPrice,
                    low = it.lowPrice,
                    close = it.closePrice,
                    volume = it.volume,
                    afterPublish = !it.tradeTime.isBefore(publishedKst),
                )
            }

        val before = candles.filter { it.tradeTime.isBefore(publishedKst) }
        val after = candles.filter { !it.tradeTime.isBefore(publishedKst) }
        val baseVol = if (before.isNotEmpty()) before.map { it.volume }.average() else 0.0
        val avgVolAfter = if (after.isNotEmpty()) after.map { it.volume }.average() else 0.0
        val volumeAmp = if (baseVol > 0) avgVolAfter / baseVol else 0.0
        val priceChange =
            if (after.isNotEmpty() && after.first().openPrice > 0) {
                (after.last().closePrice - after.first().openPrice).toDouble() / after.first().openPrice * 100
            } else {
                0.0
            }
        val peakCandle = after.maxByOrNull { it.volume }
        val peakMinute =
            peakCandle?.let {
                Duration.between(publishedKst, it.tradeTime).toMinutes().toInt()
            } ?: -1

        return ClusterMemberIntradayResponse(
            articleId = articleId,
            title = title,
            stockCode = stockCode,
            stockName = detail.stockName,
            disclosureType = detail.disclosureType,
            filingTime = publishedKst,
            candles = candlePoints,
            priceChangePct = round2(priceChange),
            volumeAmplification = round2(volumeAmp),
            peakVolumeMinute = peakMinute,
            baselineAvgVolume = round0(baseVol),
            avgVolumeAfter = round0(avgVolAfter),
            interval = interval.name,
        )
    }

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

    private fun round0(v: Double): Double = kotlin.math.round(v)

    companion object {
        private val SEOUL_ZONE = ZoneId.of("Asia/Seoul")
        private const val MARKET_OPEN_MIN = 9 * 60
        private const val MARKET_CLOSE_MIN = 15 * 60 + 30
        private const val MIN_1_MAX_DAYS = 6L
    }
}
