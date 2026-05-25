package com.telenews.application.instrument.service

import com.telenews.domain.instrument.MatchMethod
import com.telenews.domain.stock.StockTag
import com.telenews.domain.stock.StockTagRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * article_stock_tags 공통 저장 서비스 (Lane A/B/C 공통)
 * - top-N=5 relevance 필터
 * - stockId 기준 dedup (max relevance 유지)
 * - 멱등 UPSERT: (articleId, stockId) 존재 시 delete 후 save
 */
@Service
class PersistArticleInstrumentsService(
    private val stockTagRepository: StockTagRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun saveAll(
        articleId: Long,
        validated: List<ValidatedStockTag>,
    ): List<StockTag> {
        if (validated.isEmpty()) return emptyList()

        val deduped =
            validated
                .groupBy { it.stockId }
                .map { (_, group) -> group.maxBy { it.relevance } }

        val topN =
            deduped
                .sortedByDescending { it.relevance }
                .take(MAX_TAGS_PER_ARTICLE)

        val tags =
            topN.map { v ->
                if (stockTagRepository.existsByArticleIdAndStockId(articleId, v.stockId)) {
                    stockTagRepository.deleteByArticleIdAndStockId(articleId, v.stockId)
                }
                StockTag.create(
                    articleId = articleId,
                    stockId = v.stockId,
                    relevance = v.relevance,
                    confidence = v.confidence,
                    matchMethod = v.matchMethod,
                )
            }

        val saved = stockTagRepository.saveAll(tags)
        log.debug(
            "article_stock_tags 저장 완료 [articleId={}]: 입력={}, 저장={}",
            articleId,
            validated.size,
            saved.size,
        )
        return saved
    }

    companion object {
        const val MAX_TAGS_PER_ARTICLE = 5
    }
}

data class ValidatedStockTag(
    val stockId: Long,
    val relevance: Double,
    val confidence: Double,
    val matchMethod: MatchMethod,
)
