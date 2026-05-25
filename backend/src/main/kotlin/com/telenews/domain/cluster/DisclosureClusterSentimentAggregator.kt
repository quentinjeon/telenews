package com.telenews.domain.cluster

import com.telenews.domain.article.DisclosureDetail

/**
 * 공시 클러스터의 멤버별 (impactLevel, impactDirection) 시그널을 클러스터 대표 시그널로 집계.
 *
 * 사용처: 트렌딩 클러스터 카드의 "공시 감성 배지" — 사용자가 한눈에
 * "이 공시 묶음이 호재/악재/중립인지"를 직관적으로 파악하도록.
 *
 * ## 집계 정책
 *
 * ### Direction (UP / DOWN / NEUTRAL)
 * 가중 다수결. 멤버 공시별 importance × disclosureType 가중치로 신호를 합산하고,
 * 순신호의 부호로 결정. 절대값이 임계값 미만이면 NEUTRAL.
 *
 *   netSignal = Σ (UP_weight) - Σ (DOWN_weight)
 *   |netSignal| < NEUTRAL_BAND → NEUTRAL
 *
 * ### Level (HIGH / MEDIUM / LOW)
 * 가장 높은 멤버 레벨이 클러스터 레벨이 됨 (덜 보수적 — "1건이라도 HIGH면 클러스터는 HIGH").
 * 편집장 직관: "5건 LOW + 1건 HIGH 묶음"은 1건 HIGH가 더 중요한 신호.
 *
 * ## 참고
 * - DisclosureDetail.impactLevel/impactDirection 의 raw 값은 DartCollectorPort.classifyDisclosureType()
 *   결과를 DisclosureTypeWeights 가 매핑한 것.
 * - 이 집계기는 NEWS 클러스터에는 사용하지 않음 (멤버에 disclosureDetail 이 없으면 null 반환).
 */
object DisclosureClusterSentimentAggregator {
    /** |netSignal| 이 이 미만이면 NEUTRAL 로 강등 — 노이즈 흡수 */
    const val NEUTRAL_BAND: Double = 0.5

    enum class Direction { UP, DOWN, NEUTRAL }

    enum class Level(
        val severity: Int,
    ) {
        LOW(1),
        MEDIUM(2),
        HIGH(3),
    }

    data class MemberSignal(
        val detail: DisclosureDetail,
        /** 멤버 가중치 = articleImportance × disclosureType weight */
        val weight: Double,
    )

    data class Aggregated(
        val level: Level,
        val direction: Direction,
        val sampleSize: Int,
        val netSignal: Double,
    )

    /**
     * @param signals 멤버 공시들의 (detail, weight) 묶음
     * @return 데이터 부족(disclosure detail 없음) 시 null
     */
    fun aggregate(signals: List<MemberSignal>): Aggregated? {
        if (signals.isEmpty()) return null

        // direction 가중 다수결
        var netSignal = 0.0
        for (s in signals) {
            val w = s.weight
            when (s.detail.impactDirection?.uppercase()) {
                "UP" -> netSignal += w
                "DOWN" -> netSignal -= w
                else -> { /* NEUTRAL 또는 null — 무기여 */ }
            }
        }

        val direction =
            when {
                netSignal >= NEUTRAL_BAND -> Direction.UP
                netSignal <= -NEUTRAL_BAND -> Direction.DOWN
                else -> Direction.NEUTRAL
            }

        // level — 멤버 중 가장 높은 레벨(severity 최대)이 클러스터 레벨
        val level =
            signals
                .mapNotNull { parseLevel(it.detail.impactLevel) }
                .maxByOrNull { it.severity }
                ?: Level.LOW

        return Aggregated(
            level = level,
            direction = direction,
            sampleSize = signals.size,
            netSignal = netSignal,
        )
    }

    private fun parseLevel(raw: String?): Level? {
        if (raw.isNullOrBlank()) return null
        return when (raw.uppercase()) {
            "HIGH" -> Level.HIGH
            "MEDIUM" -> Level.MEDIUM
            "LOW" -> Level.LOW
            else -> null
        }
    }
}
