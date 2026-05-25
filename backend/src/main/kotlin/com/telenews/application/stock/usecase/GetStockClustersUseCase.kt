package com.telenews.application.stock.usecase

import com.telenews.application.stock.dto.StockClusterResponse
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.common.DomainException
import com.telenews.domain.instrument.ClusterInstrumentLinkRepository
import com.telenews.domain.stock.StockRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 종목별 클러스터 조회 UseCase
 * - cluster_instrument_links 기반 (Lane D 집계 결과)
 */
@Service
@Transactional(readOnly = true)
class GetStockClustersUseCase(
    private val stockRepository: StockRepository,
    private val clusterInstrumentLinkRepository: ClusterInstrumentLinkRepository,
    private val articleClusterRepository: ArticleClusterRepository,
    private val articleRepository: ArticleRepository,
) {
    fun getByStockCode(
        code: String,
        limit: Int = 20,
    ): List<StockClusterResponse> {
        val stock =
            stockRepository.findByCode(code.uppercase())
                ?: throw DomainException.StockNotFound(code)
        val links = clusterInstrumentLinkRepository.findByStockId(stock.id!!, limit)
        return links.mapNotNull { link ->
            val cluster = articleClusterRepository.findById(link.clusterId) ?: return@mapNotNull null
            val representativeTitle = articleRepository.findById(cluster.representativeArticleId)?.title
            StockClusterResponse(
                clusterId = link.clusterId,
                label = cluster.label,
                representativeArticleId = cluster.representativeArticleId,
                representativeTitle = representativeTitle,
                relevanceScore = link.relevanceScore,
                rawScore = link.rawScore,
                articleCount = link.articleCount,
                memberCount = cluster.memberCount,
                computedAt = link.computedAt,
            )
        }
    }
}
