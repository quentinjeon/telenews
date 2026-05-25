package com.telenews.application.cluster.usecase

import com.telenews.domain.embedding.EmbeddingStatus
import com.telenews.infrastructure.persistence.article.ArticleJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 클러스터링 후보 윈도우 밖(기본 7일 초과) 미할당 NEWS 기사를 SKIPPED 로 표시
 *
 * - embedding_status=COMPLETED, cluster_id=NULL 이지만 너무 오래된 기사는
 *   AssignArticleToClusterUseCase 의 12시간 활성 클러스터 윈도우와 맞지 않아
 *   의미 없는 1건짜리 클러스터만 양산됨 (2026-05-18 사례).
 * - SKIPPED 로 표시하면 임베딩 재생성·클러스터링 배치 대상에서 제외.
 */
@Service
class ExcludeStaleUnclusteredArticlesUseCase(
    private val articleJpaRepository: ArticleJpaRepository,
    @Value("\${clustering.candidate-window-hours:168}")
    private val candidateWindowHours: Long,
    @Value("\${clustering.stale-cleanup.batch-size:2000}")
    private val batchSize: Int,
    @Value("\${clustering.stale-cleanup.max-batches-per-run:10}")
    private val maxBatchesPerRun: Int,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class Result(
        val excluded: Int,
    )

    @Transactional
    fun execute(): Result {
        val cutoff = Instant.now().minusSeconds(candidateWindowHours * 3600)
        var totalExcluded = 0
        repeat(maxBatchesPerRun) { batch ->
            val updated =
                articleJpaRepository.markStaleUnclusteredAsSkipped(
                    cutoff = cutoff,
                    status = EmbeddingStatus.SKIPPED.name,
                    limit = batchSize,
                )
            if (updated == 0) return@repeat
            totalExcluded += updated
            log.info(
                "오래된 미클러스터 기사 SKIPPED 처리: batch={}, updated={}, cutoff={}",
                batch + 1,
                updated,
                cutoff,
            )
        }
        if (totalExcluded > 0) {
            log.info("오래된 미클러스터 기사 정리 완료: 총 {}건 SKIPPED (cutoff={})", totalExcluded, cutoff)
        }
        return Result(totalExcluded)
    }
}
