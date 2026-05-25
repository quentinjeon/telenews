package com.telenews.domain.cluster

/**
 * 클러스터 트렌딩 랭킹 가중치 및 정책 설정 (cluster_feed_settings 매핑)
 */
data class ClusterRankingWeights(
    val memberWeight: Double = 0.30,
    val velocityWeight: Double = 0.25,
    val ctrWeight: Double = 0.15,
    val stockImpactWeight: Double = 0.20,
    val trustWeight: Double = 0.10,
    val recencyDecay: Double = 0.087,
    val mmrLambda: Double = 0.7,
    val explorationSlotCount: Int = 2,
    val topNBeforeMmr: Int = 30,
    val enabled: Boolean = true,
    val intradayImpactWeight: Double = 0.20,
    val intradayPriceWeight: Double = 0.5,
    val intradayVolumeWeight: Double = 0.5,
    val intradayEnabled: Boolean = true,
) {
    companion object {
        const val KEY_MEMBER_WEIGHT = "CLUSTER_RANK_MEMBER_WEIGHT"
        const val KEY_VELOCITY_WEIGHT = "CLUSTER_RANK_VELOCITY_WEIGHT"
        const val KEY_CTR_WEIGHT = "CLUSTER_RANK_CTR_WEIGHT"
        const val KEY_STOCK_IMPACT_WEIGHT = "CLUSTER_RANK_STOCK_IMPACT_WEIGHT"
        const val KEY_TRUST_WEIGHT = "CLUSTER_RANK_TRUST_WEIGHT"
        const val KEY_RECENCY_DECAY = "CLUSTER_RANK_RECENCY_DECAY"
        const val KEY_MMR_LAMBDA = "CLUSTER_MMR_LAMBDA"
        const val KEY_EXPLORATION_SLOT_COUNT = "CLUSTER_EXPLORATION_SLOT_COUNT"
        const val KEY_TOPN_BEFORE_MMR = "CLUSTER_RANK_TOPN_BEFORE_MMR"
        const val KEY_ENABLED = "CLUSTER_RANK_ENABLED"
        const val KEY_INTRADAY_IMPACT_WEIGHT = "CLUSTER_RANK_INTRADAY_IMPACT_WEIGHT"
        const val KEY_INTRADAY_PRICE_WEIGHT = "CLUSTER_INTRADAY_PRICE_WEIGHT"
        const val KEY_INTRADAY_VOLUME_WEIGHT = "CLUSTER_INTRADAY_VOLUME_WEIGHT"
        const val KEY_INTRADAY_ENABLED = "CLUSTER_RANK_INTRADAY_ENABLED"

        val DEFAULT = ClusterRankingWeights()

        fun fromMap(settings: Map<String, String>): ClusterRankingWeights =
            ClusterRankingWeights(
                memberWeight = settings[KEY_MEMBER_WEIGHT]?.toDoubleOrNull() ?: DEFAULT.memberWeight,
                velocityWeight = settings[KEY_VELOCITY_WEIGHT]?.toDoubleOrNull() ?: DEFAULT.velocityWeight,
                ctrWeight = settings[KEY_CTR_WEIGHT]?.toDoubleOrNull() ?: DEFAULT.ctrWeight,
                stockImpactWeight = settings[KEY_STOCK_IMPACT_WEIGHT]?.toDoubleOrNull() ?: DEFAULT.stockImpactWeight,
                trustWeight = settings[KEY_TRUST_WEIGHT]?.toDoubleOrNull() ?: DEFAULT.trustWeight,
                recencyDecay = settings[KEY_RECENCY_DECAY]?.toDoubleOrNull() ?: DEFAULT.recencyDecay,
                mmrLambda = settings[KEY_MMR_LAMBDA]?.toDoubleOrNull() ?: DEFAULT.mmrLambda,
                explorationSlotCount = settings[KEY_EXPLORATION_SLOT_COUNT]?.toIntOrNull() ?: DEFAULT.explorationSlotCount,
                topNBeforeMmr = settings[KEY_TOPN_BEFORE_MMR]?.toIntOrNull() ?: DEFAULT.topNBeforeMmr,
                enabled = settings[KEY_ENABLED]?.toBooleanStrictOrNull() ?: DEFAULT.enabled,
                intradayImpactWeight = settings[KEY_INTRADAY_IMPACT_WEIGHT]?.toDoubleOrNull() ?: DEFAULT.intradayImpactWeight,
                intradayPriceWeight = settings[KEY_INTRADAY_PRICE_WEIGHT]?.toDoubleOrNull() ?: DEFAULT.intradayPriceWeight,
                intradayVolumeWeight = settings[KEY_INTRADAY_VOLUME_WEIGHT]?.toDoubleOrNull() ?: DEFAULT.intradayVolumeWeight,
                intradayEnabled = settings[KEY_INTRADAY_ENABLED]?.toBooleanStrictOrNull() ?: DEFAULT.intradayEnabled,
            )
    }

    fun toMap(): Map<String, String> =
        mapOf(
            KEY_MEMBER_WEIGHT to memberWeight.toString(),
            KEY_VELOCITY_WEIGHT to velocityWeight.toString(),
            KEY_CTR_WEIGHT to ctrWeight.toString(),
            KEY_STOCK_IMPACT_WEIGHT to stockImpactWeight.toString(),
            KEY_TRUST_WEIGHT to trustWeight.toString(),
            KEY_RECENCY_DECAY to recencyDecay.toString(),
            KEY_MMR_LAMBDA to mmrLambda.toString(),
            KEY_EXPLORATION_SLOT_COUNT to explorationSlotCount.toString(),
            KEY_TOPN_BEFORE_MMR to topNBeforeMmr.toString(),
            KEY_ENABLED to enabled.toString(),
            KEY_INTRADAY_IMPACT_WEIGHT to intradayImpactWeight.toString(),
            KEY_INTRADAY_PRICE_WEIGHT to intradayPriceWeight.toString(),
            KEY_INTRADAY_VOLUME_WEIGHT to intradayVolumeWeight.toString(),
            KEY_INTRADAY_ENABLED to intradayEnabled.toString(),
        )
}

/**
 * 한 클러스터에 대해 미리 계산된 시그널들 (advanced_score 입력)
 */
data class ClusterSignals(
    val memberCount: Int,
    val velocity1h: Int,
    val velocity30m: Int,
    val avgMemberView24h: Double,
    val stockImpact: Double,
    val hasTrustedSource: Boolean,
    val sourceCount: Int,
    val hoursSinceUpdate: Double,
    /** 0~1 정규화된 분봉 임팩트 점수. null = 데이터 없음 → 가중치 미적용 */
    val intradayImpactScore: Double? = null,
)

/**
 * 클러스터 가중치/설정 단일 키 도메인 모델
 */
data class ClusterFeedSetting(
    val key: String,
    val value: String,
    val description: String? = null,
)

interface ClusterFeedSettingRepository {
    fun findAll(): List<ClusterFeedSetting>

    fun findByKey(key: String): ClusterFeedSetting?

    fun upsert(setting: ClusterFeedSetting): ClusterFeedSetting

    fun upsertAll(settings: List<ClusterFeedSetting>): List<ClusterFeedSetting>
}
