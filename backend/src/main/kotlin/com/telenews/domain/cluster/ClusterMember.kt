package com.telenews.domain.cluster

import java.time.Instant

/**
 * 도메인 엔티티: 클러스터 멤버
 * - 어떤 기사가 어떤 클러스터에 어떤 유사도로 속하는지
 */
data class ClusterMember(
    val id: Long? = null,
    val clusterId: Long,
    val articleId: Long,
    val similarity: Double,
    val isRepresentative: Boolean = false,
    val joinedAt: Instant = Instant.now(),
) {
    companion object {
        fun create(
            clusterId: Long,
            articleId: Long,
            similarity: Double,
            isRepresentative: Boolean = false,
        ): ClusterMember =
            ClusterMember(
                clusterId = clusterId,
                articleId = articleId,
                similarity = similarity.coerceIn(0.0, 1.0),
                isRepresentative = isRepresentative,
            )
    }
}
