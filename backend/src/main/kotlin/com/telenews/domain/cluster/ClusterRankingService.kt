package com.telenews.domain.cluster

import kotlin.math.exp
import kotlin.math.ln

/**
 * 도메인 서비스 — 클러스터 advanced_score 계산
 *
 * 점수 = (memberW × memberNorm + velocityW × velocityNorm + ctrW × ctrNorm
 *        + stockW × stockNorm + trustW × trustBonus) × exp(-decay × hoursSinceUpdate)
 *
 * 모든 정규화 후 시그널은 [0, 1] 범위로 클램프.
 */
object ClusterRankingService {
    private const val MEMBER_LN_DIVISOR = 4.0 // ln(20+1) ≈ 3.04 정도까지 정규화
    private const val VELOCITY_DIVISOR = 10.0
    private const val CTR_DIVISOR = 500.0
    private const val STOCK_DIVISOR = 100.0

    fun computeAdvancedScore(
        signals: ClusterSignals,
        weights: ClusterRankingWeights,
    ): Double {
        val memberNorm = (ln((signals.memberCount + 1).toDouble()) / MEMBER_LN_DIVISOR).coerceIn(0.0, 1.0)

        val velocityCombined = signals.velocity1h.toDouble() + signals.velocity30m * 0.5
        val velocityNorm = (velocityCombined / VELOCITY_DIVISOR).coerceIn(0.0, 1.0)

        val ctrNorm = (signals.avgMemberView24h / CTR_DIVISOR).coerceIn(0.0, 1.0)
        val stockNorm = (signals.stockImpact / STOCK_DIVISOR).coerceIn(0.0, 1.0)

        val trustBonus =
            when {
                signals.hasTrustedSource && signals.sourceCount >= 3 -> 1.0
                signals.hasTrustedSource -> 0.7
                signals.sourceCount >= 3 -> 0.5
                else -> 0.0
            }

        var weightedSum =
            weights.memberWeight * memberNorm +
                weights.velocityWeight * velocityNorm +
                weights.ctrWeight * ctrNorm +
                weights.stockImpactWeight * stockNorm +
                weights.trustWeight * trustBonus

        // 분봉 임팩트 — toggle 켜져 있고 데이터 있을 때만 가중치 적용 (Area 2)
        if (weights.intradayEnabled) {
            signals.intradayImpactScore?.let { score ->
                weightedSum += weights.intradayImpactWeight * score.coerceIn(0.0, 1.0)
            }
        }

        val decay = exp(-weights.recencyDecay * signals.hoursSinceUpdate.coerceAtLeast(0.0))
        return weightedSum * decay
    }
}
