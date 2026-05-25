package com.telenews.application.classification.usecase

import com.telenews.application.embedding.port.EmbeddingPort
import com.telenews.domain.classification.CategoryAnchor
import com.telenews.domain.classification.CategoryAnchorRepository
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 카테고리 anchor 텍스트를 bge-m3로 임베딩하여 anchor_embedding 갱신
 * - 신규 anchor 또는 텍스트 수정 시 호출
 * - 부팅 시 PENDING 상태 anchor 자동 임베딩 (스케줄러)
 */
@Service
class EmbedCategoryAnchorsUseCase(
    private val anchorRepository: CategoryAnchorRepository,
    private val embeddingPort: EmbeddingPort,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun execute(forceAll: Boolean = false): Result {
        val targets: List<CategoryAnchor> =
            if (forceAll) {
                anchorRepository.findAllActive()
            } else {
                anchorRepository.findPendingEmbedding()
            }
        if (targets.isEmpty()) return Result(0, 0, 0)

        log.info("===== 카테고리 anchor 임베딩 시작: {}건 =====", targets.size)

        var succeeded = 0
        var failed = 0
        runBlocking {
            for (anchor in targets) {
                try {
                    val vector = embeddingPort.embed(anchor.anchorText)
                    val updated = anchor.applyEmbedding(vector)
                    anchorRepository.save(updated)
                    succeeded++
                    log.info("anchor 임베딩 완료: category={}", anchor.category)
                } catch (e: Exception) {
                    log.warn("anchor 임베딩 실패: category={}, msg={}", anchor.category, e.message)
                    anchorRepository.save(anchor.markFailed())
                    failed++
                }
            }
        }

        log.info("===== 카테고리 anchor 임베딩 완료: 성공={}, 실패={} =====", succeeded, failed)
        return Result(targets.size, succeeded, failed)
    }

    data class Result(
        val total: Int,
        val succeeded: Int,
        val failed: Int,
    )
}
