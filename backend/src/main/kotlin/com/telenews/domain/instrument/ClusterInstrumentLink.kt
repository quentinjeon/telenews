package com.telenews.domain.instrument

import java.time.Instant

/**
 * 도메인 엔티티: 클러스터-종목 집계 링크 (cluster_instrument_links)
 * PRD §7.4 Lane D — 멤버 기사들의 (similarity × relevance × confidence × importance) 가중 합으로 산출.
 */
data class ClusterInstrumentLink(
    val clusterId: Long,
    val stockId: Long,
    val relevanceScore: Double,
    val rawScore: Double,
    val articleCount: Int,
    val topSimilarity: Double? = null,
    val matchMethod: MatchMethod = MatchMethod.CLUSTER_AGGREGATE,
    val computedAt: Instant = Instant.now(),
    val updatedAt: Instant? = null,
) {
    init {
        require(relevanceScore in 0.0..1.0) { "relevanceScore는 0.0~1.0 범위여야 합니다" }
        require(rawScore >= 0.0) { "rawScore는 음수일 수 없습니다" }
        require(articleCount >= 0) { "articleCount는 음수일 수 없습니다" }
    }
}
