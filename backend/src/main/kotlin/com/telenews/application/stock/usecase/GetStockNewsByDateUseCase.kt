package com.telenews.application.stock.usecase

import com.telenews.application.stock.dto.StockDateArticle
import com.telenews.application.stock.dto.StockNewsByDateResponse
import com.telenews.application.stock.dto.StockPriceDto
import com.telenews.application.stock.dto.StockSummary
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.article.ResearchDetailRepository
import com.telenews.domain.common.DomainException
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.stock.StockRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * 특정 날짜의 종목 관련 뉴스/공시 조회 유즈케이스
 * - 캔들 클릭 → 해당 날짜 기사 목록
 * - contentType 필터, 중요도 순 정렬
 */
@Service
@Transactional(readOnly = true)
class GetStockNewsByDateUseCase(
    private val articleRepository: ArticleRepository,
    private val stockRepository: StockRepository,
    private val stockPriceRepository: StockPriceRepository,
    private val disclosureDetailRepository: DisclosureDetailRepository,
    private val researchDetailRepository: ResearchDetailRepository,
) {
    fun execute(
        stockCode: String,
        date: LocalDate,
        contentType: ContentType? = null,
        size: Int = 20,
    ): StockNewsByDateResponse {
        val stock =
            stockRepository.findByCode(stockCode.uppercase())
                ?: throw DomainException.StockNotFound(stockCode)

        // 1. 해당 날짜 + 종목 관련 기사 조회 (중요도 순)
        val articles =
            articleRepository
                .findByStockCodeAndDate(
                    stockCode = stockCode.uppercase(),
                    date = date,
                    contentType = contentType,
                    statuses = listOf(ArticleStatus.PUBLISHED, ArticleStatus.AUTO_PUBLISHED),
                    minRelevance = 0.3,
                ).take(size)

        // 2. 공시/리서치 상세 정보 보강
        val stockDateArticles =
            articles.map { article ->
                val disclosureDetail =
                    if (article.contentType == ContentType.DISCLOSURE) {
                        article.id?.let { disclosureDetailRepository.findByArticleId(it) }
                    } else {
                        null
                    }

                val researchDetail =
                    if (article.contentType == ContentType.RESEARCH) {
                        article.id?.let { researchDetailRepository.findByArticleId(it) }
                    } else {
                        null
                    }

                StockDateArticle.from(
                    article = article,
                    relevanceScore = 0.5, // TODO: article_stock_tags에서 실제 relevance 조회
                    disclosureDetail = disclosureDetail,
                    researchDetail = researchDetail,
                )
            }

        // 3. 해당 날짜 주가 정보
        val priceInfo =
            stockPriceRepository
                .findByCodeAndDate(stockCode.uppercase(), date)
                ?.let { StockPriceDto.from(it) }

        return StockNewsByDateResponse(
            stock = StockSummary.from(stock, priceInfo?.close, priceInfo?.changePct),
            date = date.format(DateTimeFormatter.ISO_DATE),
            articles = stockDateArticles,
            totalCount = stockDateArticles.size,
            priceInfo = priceInfo,
        )
    }
}
