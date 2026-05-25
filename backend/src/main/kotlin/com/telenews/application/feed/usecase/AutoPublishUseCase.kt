package com.telenews.application.feed.usecase

import com.telenews.application.cluster.usecase.ApplyClusterPublishRulesUseCase
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 뉴스 자동 발행 UseCase (Phase 4.8 — 클러스터 기반)
 *
 * **Phase 4.7까지(기존)**: SUMMARIZED 상태 RSS 기사를 무조건 AUTO_PUBLISHED 전환
 * **Phase 4.8(현재)**: 클러스터 단위로 자동 발행 정책 평가
 *
 * 흐름:
 * 1. SUMMARIZED → (임베딩 생성) → (클러스터 할당) → 대기
 * 2. ApplyClusterPublishRulesUseCase로 클러스터 임계 조건 평가
 * 3. 조건 충족 클러스터의 모든 멤버 기사 AUTO_PUBLISHED 전환
 * 4. 조건 미달 클러스터는 관리자 검토 큐 대기
 */
@Service
class AutoPublishUseCase(
    private val applyClusterPublishRulesUseCase: ApplyClusterPublishRulesUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        const val DEFAULT_BATCH_SIZE = 100
    }

    /**
     * 자동 발행 실행 (클러스터 기반)
     * - 결과의 published = 새로 자동 발행된 기사 수
     */
    @Transactional
    fun execute(batchSize: Int = DEFAULT_BATCH_SIZE): AutoPublishResult {
        val result = applyClusterPublishRulesUseCase.applyRules(batchSize)
        log.info(
            "클러스터 기반 자동 발행 — 평가={}, 자동발행 클러스터={}, 스킵={}, 발행 기사={}",
            result.evaluated,
            result.autoPublished,
            result.skipped,
            result.articlesPublished,
        )
        // 진단 힌트 — 0건 자동발행이 지속되면 보통 임베딩/클러스터 백로그 문제이다.
        if (result.evaluated == 0) {
            log.warn(
                "자동 발행 후보 0건 — 임베딩/클러스터링 백로그 확인 필요. " +
                    "(1) articles.embedding_status='PENDING' 비율 점검 " +
                    "(2) article_clusters status='PENDING_REVIEW' 개수 점검 " +
                    "(3) RSS NEWS_OUTLET 기사가 SUMMARIZED 상태로 충분히 쌓였는지 점검",
            )
        }
        return AutoPublishResult(
            published = result.articlesPublished,
            skipped = result.skipped,
            failed = 0,
            clustersEvaluated = result.evaluated,
            clustersAutoPublished = result.autoPublished,
        )
    }
}

data class AutoPublishResult(
    val published: Int,
    val skipped: Int,
    val failed: Int,
    val clustersEvaluated: Int = 0,
    val clustersAutoPublished: Int = 0,
    val total: Int = published + skipped + failed,
)
