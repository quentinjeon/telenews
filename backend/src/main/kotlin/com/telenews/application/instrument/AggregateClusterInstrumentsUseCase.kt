package com.telenews.application.instrument

import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.instrument.ClusterInstrumentLink
import com.telenews.domain.instrument.ClusterInstrumentLinkRepository
import com.telenews.domain.instrument.MatchMethod
import com.telenews.domain.stock.StockTagRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * Lane D — 클러스터-종목 집계
 *
 * 클러스터 멤버 기사들의 article_stock_tags를 집계하여
 * cluster_instrument_links를 UPSERT.
 *
 * v1 알고리즘 (PRD §7.4 단순화):
 *   - 멤버 기사들의 article_stock_tags를 stockId로 group
 *   - raw_score = SUM(confidence × relevance)
 *   - relevance_score = clamp(raw_score / max_raw_score, 0~1)  (cluster 내 정규화)
 *   - article_count = 기여 기사 수
 *   - top_similarity = 멤버 max similarity (현재 미사용, null)
 *   - match_method = CLUSTER_AGGREGATE
 *
 * 최대 N=20 종목까지만 보존 (cluster당).
 */
@Service
class AggregateClusterInstrumentsUseCase(
    private val clusterMemberRepository: ClusterMemberRepository,
    private val stockTagRepository: StockTagRepository,
    private val clusterInstrumentLinkRepository: ClusterInstrumentLinkRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional
    fun aggregate(clusterId: Long): AggregateResult {
        val members = clusterMemberRepository.findByClusterId(clusterId)
        if (members.isEmpty()) {
            clusterInstrumentLinkRepository.deleteByClusterId(clusterId)
            return AggregateResult(clusterId = clusterId, linksWritten = 0, memberCount = 0)
        }
        val articleIds = members.map { it.articleId }
        val tags = stockTagRepository.findByArticleIds(articleIds)
        if (tags.isEmpty()) {
            clusterInstrumentLinkRepository.deleteByClusterId(clusterId)
            return AggregateResult(clusterId = clusterId, linksWritten = 0, memberCount = members.size)
        }

        val groupedByStock = tags.groupBy { it.stockId }
        val now = Instant.now()
        val rawScored =
            groupedByStock.map { (stockId, ts) ->
                val rawScore = ts.sumOf { it.confidence * it.relevance }
                val articleCount = ts.map { it.articleId }.distinct().size
                Triple(stockId, rawScore, articleCount)
            }
        val maxRaw = rawScored.maxOf { it.second }.coerceAtLeast(MIN_NORMALIZER)

        val links =
            rawScored
                .sortedByDescending { it.second }
                .take(MAX_LINKS_PER_CLUSTER)
                .map { (stockId, rawScore, articleCount) ->
                    ClusterInstrumentLink(
                        clusterId = clusterId,
                        stockId = stockId,
                        relevanceScore = (rawScore / maxRaw).coerceIn(0.0, 1.0),
                        rawScore = rawScore,
                        articleCount = articleCount,
                        topSimilarity = null,
                        matchMethod = MatchMethod.CLUSTER_AGGREGATE,
                        computedAt = now,
                        updatedAt = now,
                    )
                }

        clusterInstrumentLinkRepository.replaceAll(clusterId, links)
        log.debug(
            "Lane D 집계 완료 [clusterId={}]: members={}, tags={}, links={}",
            clusterId,
            members.size,
            tags.size,
            links.size,
        )
        return AggregateResult(clusterId = clusterId, linksWritten = links.size, memberCount = members.size)
    }

    companion object {
        private const val MAX_LINKS_PER_CLUSTER = 20
        private const val MIN_NORMALIZER = 1e-6
    }
}

data class AggregateResult(
    val clusterId: Long,
    val linksWritten: Int,
    val memberCount: Int,
)
