package com.telenews.application.article.dto

import java.time.LocalDateTime

/**
 * 뉴스 송출 시점 ± 윈도우 분봉 임팩트 분석 응답.
 */
data class NewsImpactResponse(
    val articleId: Long,
    val stockCode: String,
    val stockName: String,
    val market: String,
    val publishedAt: LocalDateTime,
    val interval: String, // MIN_1 / MIN_5
    val windowMinutes: Int,
    val candles: List<IntradayCandle>,
    val baseline: BaselineMetrics,
    val impact: ImpactMetrics,
    val cacheHit: Boolean,
    val message: String? = null,
)

data class IntradayCandle(
    val time: LocalDateTime,
    val open: Long,
    val high: Long,
    val low: Long,
    val close: Long,
    val volume: Long,
    /** publishedAt 이전(false) / 이후(true) */
    val afterPublish: Boolean,
)

data class BaselineMetrics(
    val avgVolume: Double,
    val avgClose: Double,
    val sampleSize: Int,
)

data class ImpactMetrics(
    /** 임팩트 윈도우(이후) 총 거래량 vs 기준 평균 × 윈도우 분봉 수 */
    val volumeSpikeRatio: Double,
    /** 임팩트 윈도우 첫 분봉 open → 마지막 분봉 close 변화율 (%) */
    val priceChangePct: Double,
    /** 임팩트 윈도우 평균 거래량 */
    val avgVolumeAfter: Double,
    /** 임팩트 윈도우 최대 거래량 단일 분봉 */
    val maxVolumeAfter: Long,
    /** 분 단위로 가장 큰 spike 가 발생한 분봉의 published_at 이후 분 (없으면 -1) */
    val peakMinutesAfter: Int,
)
