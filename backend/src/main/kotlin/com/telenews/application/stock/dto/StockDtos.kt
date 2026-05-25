package com.telenews.application.stock.dto

import com.telenews.application.article.dto.ArticleResponse
import com.telenews.domain.stock.Stock
import java.time.Instant

/**
 * 종목 응답 DTO
 */
data class StockResponse(
    val id: Long,
    val code: String,
    val name: String,
    val market: String,
    val marketDisplayName: String,
    val sector: String?,
    val dartCorpCode: String?,
    val isActive: Boolean,
    val createdAt: Instant,
) {
    companion object {
        fun from(stock: Stock): StockResponse =
            StockResponse(
                id = stock.id ?: 0,
                code = stock.code,
                name = stock.name,
                market = stock.market.name,
                marketDisplayName = stock.market.displayName,
                sector = stock.sector,
                dartCorpCode = stock.dartCorpCode,
                isActive = stock.isActive,
                createdAt = stock.createdAt,
            )
    }
}

/**
 * 종목 상세 응답 DTO (관련 기사 포함)
 */
data class StockDetailResponse(
    val stock: StockResponse,
    val relatedArticles: List<StockArticleResponse>,
    val totalArticleCount: Int,
    val contentTypeCounts: Map<String, Int>,
) {
    companion object {
        fun from(
            stock: Stock,
            articlesWithRelevance: List<Pair<ArticleResponse, Double>>,
        ): StockDetailResponse {
            val articles =
                articlesWithRelevance.map { (article, relevance) ->
                    StockArticleResponse(
                        article = article,
                        relevanceScore = relevance,
                    )
                }

            val contentTypeCounts =
                articles
                    .groupBy { it.article.contentType }
                    .mapValues { it.value.size }

            return StockDetailResponse(
                stock = StockResponse.from(stock),
                relatedArticles = articles,
                totalArticleCount = articles.size,
                contentTypeCounts = contentTypeCounts,
            )
        }
    }
}

/**
 * 종목 관련 기사 응답 DTO (관련도 포함)
 */
data class StockArticleResponse(
    val article: ArticleResponse,
    val relevanceScore: Double,
)

/**
 * 종목과 연결된 클러스터 응답 DTO (Lane D 집계)
 */
data class StockClusterResponse(
    val clusterId: Long,
    val label: String?,
    val representativeArticleId: Long,
    val representativeTitle: String?,
    val relevanceScore: Double,
    val rawScore: Double,
    val articleCount: Int,
    val memberCount: Int,
    val computedAt: Instant,
)

/**
 * 종목별 기사 타임라인 응답 DTO
 */
data class StockTimelineResponse(
    val stock: StockResponse,
    val articles: List<ArticleResponse>,
    val totalElements: Long,
    val totalPages: Int,
    val currentPage: Int,
    val size: Int,
)
