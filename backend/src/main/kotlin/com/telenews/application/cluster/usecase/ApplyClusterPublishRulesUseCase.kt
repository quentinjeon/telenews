package com.telenews.application.cluster.usecase

import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.cluster.ClusterStatus
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 클러스터 자동 발행 정책 적용 UseCase
 *
 * 정책 (PRD 4.5):
 * - 다중 멤버 클러스터: 멤버 ≥ 3, 신뢰 매체 1개, 평균 중요도 ≥ 0.5, 카테고리 화이트리스트
 * - 단일 멤버 클러스터: 신뢰 매체 + 중요도 ≥ 0.7
 *
 * 처리:
 * - PENDING_REVIEW 클러스터 평가 → 조건 충족 시 AUTO_PUBLISHED 전환
 * - 대표 기사도 동시에 AUTO_PUBLISHED 전환
 * - 멤버 기사들도 함께 발행 처리 (피드 노출)
 */
@Service
class ApplyClusterPublishRulesUseCase(
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val articleRepository: ArticleRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    data class Result(
        val evaluated: Int,
        val autoPublished: Int,
        val skipped: Int,
        val articlesPublished: Int,
    )

    @Transactional
    fun applyRules(batchSize: Int = 100): Result {
        // 활성 클러스터 (12시간 윈도우 + PENDING_REVIEW) 가져옴
        val since = Instant.now().minusSeconds(12 * 3600)
        val clusters =
            clusterRepository
                .findActiveClusters(ContentType.NEWS, since)
                .take(batchSize)

        if (clusters.isEmpty()) {
            log.info("자동발행 후보 클러스터 없음 (12시간 윈도우 + PENDING_REVIEW + NEWS)")
            return Result(0, 0, 0, 0)
        }

        var autoPublished = 0
        var skipped = 0
        var articlesPublished = 0
        // 스킵 사유 카운터 (운영 진단용 — 어디서 막히는지 즉시 식별)
        val skipReasons =
            mutableMapOf(
                "non_whitelist_category" to 0,
                "non_pending_status" to 0,
                "members_below_threshold" to 0,
                "no_trusted_source" to 0,
                "low_avg_importance" to 0,
                "single_member_low_importance" to 0,
            )

        for (cluster in clusters) {
            try {
                if (!cluster.isEligibleForAutoPublish()) {
                    skipped++
                    val reason = diagnoseSkipReason(cluster)
                    skipReasons[reason] = (skipReasons[reason] ?: 0) + 1
                    continue
                }
                val updated = cluster.autoPublish()
                clusterRepository.save(updated)
                autoPublished++

                // 멤버 기사들 일괄 발행
                val publishedCount = publishClusterArticles(updated)
                articlesPublished += publishedCount

                log.info(
                    "클러스터 자동 발행: clusterId={}, label={}, members={}, articles_published={}",
                    cluster.id,
                    cluster.label?.take(40),
                    cluster.memberCount,
                    publishedCount,
                )
            } catch (e: Exception) {
                log.error("클러스터 자동 발행 실패: clusterId={}, error={}", cluster.id, e.message, e)
                skipped++
            }
        }

        log.info(
            "클러스터 자동 발행 결과 — 평가={}, 자동발행={}, 스킵={}, 기사발행={}",
            clusters.size,
            autoPublished,
            skipped,
            articlesPublished,
        )
        if (skipped > 0) {
            log.info("클러스터 스킵 사유 분포 — {}", skipReasons.filter { it.value > 0 })
        }
        return Result(
            evaluated = clusters.size,
            autoPublished = autoPublished,
            skipped = skipped,
            articlesPublished = articlesPublished,
        )
    }

    /**
     * isEligibleForAutoPublish() == false 인 클러스터의 구체적 원인 진단.
     * 도메인 객체에 동일 로직이 캡슐화돼 있어 여기서는 *동일 조건을 다시 평가*하여 사유만 분류한다.
     */
    private fun diagnoseSkipReason(cluster: ArticleCluster): String {
        if (!cluster.category.isAutoPublishWhitelist()) return "non_whitelist_category"
        if (cluster.status != ClusterStatus.PENDING_REVIEW) return "non_pending_status"
        val multiMemberOk =
            cluster.memberCount >= ArticleCluster.MIN_MEMBERS_FOR_AUTO &&
                cluster.hasTrustedSource &&
                cluster.avgImportance >= ArticleCluster.MIN_AVG_IMPORTANCE
        val singleMemberOk =
            cluster.memberCount == 1 &&
                cluster.hasTrustedSource &&
                cluster.avgImportance >= ArticleCluster.SINGLE_MEMBER_IMPORTANCE_THRESHOLD
        if (multiMemberOk || singleMemberOk) return "non_pending_status" // 안전 폴백
        return when {
            !cluster.hasTrustedSource -> "no_trusted_source"
            cluster.memberCount < ArticleCluster.MIN_MEMBERS_FOR_AUTO &&
                cluster.avgImportance < ArticleCluster.SINGLE_MEMBER_IMPORTANCE_THRESHOLD ->
                "single_member_low_importance"
            cluster.memberCount < ArticleCluster.MIN_MEMBERS_FOR_AUTO -> "members_below_threshold"
            cluster.avgImportance < ArticleCluster.MIN_AVG_IMPORTANCE -> "low_avg_importance"
            else -> "members_below_threshold"
        }
    }

    /**
     * 클러스터 멤버 기사 일괄 발행
     * - 대표 기사 + 모든 멤버를 AUTO_PUBLISHED로 전환
     * - 이미 PUBLISHED/AUTO_PUBLISHED 상태인 기사는 스킵
     */
    private fun publishClusterArticles(cluster: ArticleCluster): Int {
        val clusterId = cluster.id ?: return 0
        val members = memberRepository.findByClusterId(clusterId)
        var published = 0

        for (member in members) {
            val article = articleRepository.findById(member.articleId) ?: continue
            if (article.status.isPublished()) continue
            if (!article.status.canAutoPublish()) continue

            try {
                val publishedArticle = article.autoPublishNews()
                articleRepository.save(publishedArticle)
                published++
            } catch (e: Exception) {
                log.warn("기사 자동발행 실패: articleId={}, error={}", article.id, e.message)
            }
        }
        return published
    }

    /**
     * 12시간 이상 신규 멤버 없는 PENDING_REVIEW 클러스터 → ARCHIVED
     */
    @Transactional
    fun archiveInactiveClusters(limit: Int = 100): Int {
        val cutoff = Instant.now().minusSeconds(ArticleCluster.ARCHIVE_AFTER_INACTIVE_HOURS * 3600)
        val inactive = clusterRepository.findInactiveClusters(cutoff, limit)
        var archived = 0
        for (cluster in inactive) {
            try {
                clusterRepository.save(cluster.archive())
                archived++
            } catch (e: Exception) {
                log.error("클러스터 보관 실패: clusterId={}", cluster.id, e)
            }
        }
        if (archived > 0) log.info("클러스터 보관 완료: {}건", archived)
        return archived
    }
}
