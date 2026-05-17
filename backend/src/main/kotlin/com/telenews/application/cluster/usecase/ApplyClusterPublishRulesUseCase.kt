package com.telenews.application.cluster.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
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
        val clusters = clusterRepository.findActiveClusters(ContentType.NEWS, since)
            .take(batchSize)

        if (clusters.isEmpty()) return Result(0, 0, 0, 0)

        var autoPublished = 0
        var skipped = 0
        var articlesPublished = 0

        for (cluster in clusters) {
            try {
                if (!cluster.isEligibleForAutoPublish()) {
                    skipped++
                    continue
                }
                val updated = cluster.autoPublish()
                clusterRepository.save(updated)
                autoPublished++

                // 멤버 기사들 일괄 발행
                val publishedCount = publishClusterArticles(updated)
                articlesPublished += publishedCount

                log.info("클러스터 자동 발행: clusterId={}, label={}, members={}, articles_published={}",
                    cluster.id, cluster.label?.take(40), cluster.memberCount, publishedCount)
            } catch (e: Exception) {
                log.error("클러스터 자동 발행 실패: clusterId={}, error={}", cluster.id, e.message, e)
                skipped++
            }
        }

        log.info("클러스터 자동 발행 결과 — 평가={}, 자동발행={}, 스킵={}, 기사발행={}",
            clusters.size, autoPublished, skipped, articlesPublished)
        return Result(
            evaluated = clusters.size,
            autoPublished = autoPublished,
            skipped = skipped,
            articlesPublished = articlesPublished,
        )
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
