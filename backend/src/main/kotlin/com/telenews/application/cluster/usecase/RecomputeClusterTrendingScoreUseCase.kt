package com.telenews.application.cluster.usecase

import com.telenews.domain.cluster.ArticleClusterRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * 활성 클러스터의 trending_score 재계산
 * - 5분 주기 스케줄러에서 호출
 * - 시간 감쇠를 반영하기 위해 주기적 갱신 필요
 */
@Service
class RecomputeClusterTrendingScoreUseCase(
    private val clusterRepository: ArticleClusterRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun execute(
        lookbackHours: Long = 48L,
        batchSize: Int = 1000,
    ): Result {
        val since = Instant.now().minus(lookbackHours, ChronoUnit.HOURS)
        val clusters = clusterRepository.findActiveSince(since, batchSize)
        if (clusters.isEmpty()) {
            return Result(0, 0)
        }

        val now = Instant.now()
        var updated = 0
        clusters.forEach { cluster ->
            val newScore = cluster.computeTrendingScore(now)
            // 미세 변동은 무시하여 불필요한 업데이트 방지
            if (kotlin.math.abs(newScore - cluster.trendingScore) > MIN_DELTA) {
                clusterRepository.save(cluster.copy(trendingScore = newScore))
                updated++
            }
        }
        log.info("트렌딩 점수 재계산: 대상={}건, 업데이트={}건", clusters.size, updated)
        return Result(clusters.size, updated)
    }

    data class Result(
        val totalScanned: Int,
        val totalUpdated: Int,
    )

    companion object {
        private const val MIN_DELTA = 0.001
    }
}
