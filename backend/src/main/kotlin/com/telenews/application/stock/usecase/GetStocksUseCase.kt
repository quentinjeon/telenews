package com.telenews.application.stock.usecase

import com.telenews.application.article.dto.ArticleResponse
import com.telenews.application.stock.dto.StockDetailResponse
import com.telenews.application.stock.dto.StockResponse
import com.telenews.application.stock.dto.StockTimelineResponse
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.common.DomainException
import com.telenews.domain.stock.Market
import com.telenews.domain.stock.StockRepository
import com.telenews.domain.stock.StockTagRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 종목 조회 UseCase
 * - 종목 목록/검색/상세 + 종목별 관련 기사 타임라인
 */
@Service
@Transactional(readOnly = true)
class GetStocksUseCase(
    private val stockRepository: StockRepository,
    private val stockTagRepository: StockTagRepository,
    private val articleRepository: ArticleRepository,
    private val channelRepository: ChannelRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 활성 종목 목록 조회
     */
    fun getAllActiveStocks(): List<StockResponse> = stockRepository.findAllActive().map { StockResponse.from(it) }

    /**
     * 종목 검색 (종목명 포함 검색)
     */
    fun searchStocks(query: String): List<StockResponse> = stockRepository.findByNameContaining(query).map { StockResponse.from(it) }

    /**
     * Market 필터로 활성 종목 조회 (KOSPI / KOSDAQ / NYSE / NASDAQ / KONEX)
     * @param market enum name 또는 null (null이면 전체)
     */
    fun getStocksByMarket(market: String?): List<StockResponse> {
        if (market.isNullOrBlank()) return getAllActiveStocks()
        val parsed =
            runCatching { Market.valueOf(market.uppercase()) }.getOrNull()
                ?: return emptyList()
        return stockRepository
            .findByMarket(parsed)
            .filter { it.isActive }
            .map { StockResponse.from(it) }
    }

    /**
     * 종목 상세 조회
     */
    fun getStockByCode(code: String): StockDetailResponse {
        val stock =
            stockRepository.findByCode(code.uppercase())
                ?: throw DomainException.StockNotFound(code)

        // 종목에 태깅된 기사 조회
        val stockTags = stockTagRepository.findByStockId(stock.id!!)
        val articleIds = stockTags.map { it.articleId }.distinct()

        // 관련 기사 조회 (최근 50건)
        val articles =
            articleIds
                .take(50)
                .mapNotNull { articleId ->
                    articleRepository.findById(articleId)
                }.filter {
                    it.status != com.telenews.domain.article.ArticleStatus.DRAFT &&
                        it.status != com.telenews.domain.article.ArticleStatus.REJECTED
                }.sortedByDescending { it.publishedAt ?: it.createdAt }

        val channelMap = channelRepository.findAll().associateBy { it.id ?: 0 }
        val articleResponses =
            articles.map { article ->
                val relevance = stockTags.find { it.articleId == article.id }?.relevance ?: 0.5
                ArticleResponse.from(article, channel = channelMap[article.channelId]) to relevance
            }

        return StockDetailResponse.from(stock, articleResponses)
    }

    /**
     * 종목별 기사 타임라인 조회
     * - 뉴스, 공시, 리서치가 시간순으로 정렬
     */
    fun getStockTimeline(
        code: String,
        page: Int = 0,
        size: Int = 20,
    ): StockTimelineResponse {
        val stock =
            stockRepository.findByCode(code.uppercase())
                ?: throw DomainException.StockNotFound(code)

        val stockTags = stockTagRepository.findByStockId(stock.id!!)
        val articleIds = stockTags.map { it.articleId }.distinct()

        val allArticles =
            articleIds
                .mapNotNull { articleId ->
                    articleRepository.findById(articleId)
                }.filter {
                    it.status != com.telenews.domain.article.ArticleStatus.DRAFT &&
                        it.status != com.telenews.domain.article.ArticleStatus.REJECTED
                }.sortedByDescending { it.publishedAt ?: it.createdAt }

        // 수동 페이지네이션
        val totalElements = allArticles.size
        val totalPages = (totalElements + size - 1) / size
        val start = (page * size).coerceAtMost(totalElements)
        val end = ((page + 1) * size).coerceAtMost(totalElements)
        val pagedArticles = allArticles.subList(start, end)

        val channelMap = channelRepository.findAll().associateBy { it.id ?: 0 }
        val articleResponses =
            pagedArticles.map {
                ArticleResponse.from(it, channel = channelMap[it.channelId])
            }

        return StockTimelineResponse(
            stock = StockResponse.from(stock),
            articles = articleResponses,
            totalElements = totalElements.toLong(),
            totalPages = totalPages,
            currentPage = page,
            size = size,
        )
    }
}
