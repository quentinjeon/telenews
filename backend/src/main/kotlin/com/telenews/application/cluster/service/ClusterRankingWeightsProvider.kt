package com.telenews.application.cluster.service

import com.telenews.domain.cluster.ClusterFeedSettingRepository
import com.telenews.domain.cluster.ClusterRankingWeights
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

/**
 * 30초 in-memory 캐시로 cluster_feed_settings 가중치 노출
 * - 단일 admin writer 가정 → 캐시 무효화 명시 호출
 */
@Service
class ClusterRankingWeightsProvider(
    private val repo: ClusterFeedSettingRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val ttl = Duration.ofSeconds(30)
    private val cache = AtomicReference<Pair<Instant, ClusterRankingWeights>?>(null)

    fun current(): ClusterRankingWeights {
        val now = Instant.now()
        cache.get()?.let { (loadedAt, weights) ->
            if (Duration.between(loadedAt, now) < ttl) return weights
        }
        return reload()
    }

    fun invalidate() {
        cache.set(null)
    }

    private fun reload(): ClusterRankingWeights {
        val settings =
            try {
                repo.findAll().associate { it.key to it.value }
            } catch (e: Exception) {
                log.warn("cluster_feed_settings 조회 실패, 기본값 사용: {}", e.message)
                emptyMap()
            }
        val weights = ClusterRankingWeights.fromMap(settings)
        cache.set(Instant.now() to weights)
        return weights
    }
}
