package com.telenews.domain.cluster

import java.time.Instant

/**
 * 클러스터 단위 분봉 임팩트 지표.
 *
 * - 클러스터 멤버 공시들의 발행 시각 ±윈도우 분봉에서 가격/거래량 변화를 집계.
 * - 멤버별 임팩트를 [DisclosureTypeWeights] 가중치로 weighted average.
 * - 미산정(데이터 없음) → null 클러스터.
 *
 * `impactScore` 는 트렌딩 점수 통합에서 직접 쓰는 단일 정규화 입력:
 *   impactScore = priceImpactNorm × priceWeight + volumeImpactNorm × volumeWeight   (Area 2 가중치)
 *
 * 도메인은 컴포넌트 가공만 — 가중치 통합은 [ClusterRankingService] 가 담당.
 */
data class ClusterIntradayImpact(
    val priceChangePct: Double,
    val volumeAmplification: Double,
    val peakVolumeMinute: Int,
    val impactDirection: ImpactDirection,
    val impactScore: Double,
    val memberSampleSize: Int,
    val windowMinutes: Int,
    val updatedAt: Instant,
) {
    companion object {
        const val PRICE_NEUTRAL_THRESHOLD: Double = 1.0

        /**
         * 가격 변화율(%)과 거래량 증폭률로부터 방향 라벨 결정.
         * - |priceChangePct| < 1% AND volumeAmp < 2.0 → NEUTRAL
         * - priceChangePct ≥ 0 → UP, else DOWN
         */
        fun directionOf(
            priceChangePct: Double,
            volumeAmplification: Double,
        ): ImpactDirection {
            val isPriceFlat = kotlin.math.abs(priceChangePct) < PRICE_NEUTRAL_THRESHOLD
            val isVolumeFlat = volumeAmplification < 2.0
            if (isPriceFlat && isVolumeFlat) return ImpactDirection.NEUTRAL
            return if (priceChangePct >= 0) ImpactDirection.UP else ImpactDirection.DOWN
        }
    }
}

enum class ImpactDirection {
    UP,
    DOWN,
    NEUTRAL,
    ;

    companion object {
        fun fromString(value: String?): ImpactDirection? = value?.let { entries.find { d -> d.name.equals(it, ignoreCase = true) } }
    }
}
