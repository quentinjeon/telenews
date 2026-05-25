package com.telenews.application.stock.usecase

import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.Sentiment
import com.telenews.domain.stock.StockNewsDailySummary
import com.telenews.domain.stock.StockNewsSummaryRepository
import com.telenews.domain.stock.StockRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/**
 * 뉴스 밀도 집계 유즈케이스
 * - 종목별·날짜별 뉴스/공시/리서치 건수를 stock_news_daily_summary에 캐시
 * - 스케줄러에서 주기적으로 호출 (30분)
 * - 캔들 차트 마커 표시용 사전 집계 데이터
 */
@Service
class AggregateNewsDensityUseCase(
    private val stockRepository: StockRepository,
    private val articleRepository: ArticleRepository,
    private val stockNewsSummaryRepository: StockNewsSummaryRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 전체 활성 종목에 대해 최근 N일간 뉴스 밀도 집계
     *
     * @param daysBack 집계 대상 기간 (기본 7일)
     */
    @Transactional
    fun aggregateAll(daysBack: Int = 7): AggregationResult {
        val stocks = stockRepository.findAllActive()
        val endDate = LocalDate.now()
        val startDate = endDate.minusDays(daysBack.toLong())
        var totalUpdated = 0
        var totalCreated = 0

        log.info("뉴스 밀도 집계 시작: 종목 {}개, 기간 [{}~{}]", stocks.size, startDate, endDate)

        for (stock in stocks) {
            val result = aggregateForStock(stock.code, startDate, endDate)
            totalUpdated += result.updated
            totalCreated += result.created
        }

        log.info("뉴스 밀도 집계 완료: 생성={}, 업데이트={}", totalCreated, totalUpdated)
        return AggregationResult(
            stockCount = stocks.size,
            created = totalCreated,
            updated = totalUpdated,
        )
    }

    /**
     * 특정 종목의 날짜 범위에 대해 뉴스 밀도 집계
     */
    @Transactional
    fun aggregateForStock(
        stockCode: String,
        startDate: LocalDate,
        endDate: LocalDate,
    ): StockAggregationResult {
        var created = 0
        var updated = 0
        var currentDate = startDate

        while (!currentDate.isAfter(endDate)) {
            val publishedStatuses = listOf(ArticleStatus.PUBLISHED, ArticleStatus.AUTO_PUBLISHED)

            // 해당 날짜 + 종목 관련 기사 조회
            val articles =
                articleRepository.findByStockCodeAndDate(
                    stockCode = stockCode,
                    date = currentDate,
                    statuses = publishedStatuses,
                    minRelevance = 0.3,
                )

            if (articles.isNotEmpty()) {
                val newsCount = articles.count { it.contentType == ContentType.NEWS }
                val disclosureCount = articles.count { it.contentType == ContentType.DISCLOSURE }
                val researchCount = articles.count { it.contentType == ContentType.RESEARCH }
                val positiveCount = articles.count { it.sentiment == Sentiment.POSITIVE }
                val negativeCount = articles.count { it.sentiment == Sentiment.NEGATIVE }
                val neutralCount = articles.count { it.sentiment == Sentiment.NEUTRAL }
                val maxImportance = articles.maxOfOrNull { it.importanceScore } ?: 0.0
                val hasHighDisclosure =
                    articles.any {
                        it.contentType == ContentType.DISCLOSURE && it.importanceScore >= 0.8
                    }

                // 상위 5개 키워드 추출
                val topKeywords =
                    articles
                        .flatMap { it.keywords }
                        .groupingBy { it }
                        .eachCount()
                        .entries
                        .sortedByDescending { it.value }
                        .take(5)
                        .map { it.key }

                val existing = stockNewsSummaryRepository.findByCodeAndDate(stockCode, currentDate)

                val summary =
                    StockNewsDailySummary(
                        id = existing?.id,
                        stockCode = stockCode,
                        summaryDate = currentDate,
                        newsCount = newsCount,
                        disclosureCount = disclosureCount,
                        researchCount = researchCount,
                        totalCount = articles.size,
                        positiveCount = positiveCount,
                        negativeCount = negativeCount,
                        neutralCount = neutralCount,
                        topKeywords = topKeywords,
                        maxImportance = maxImportance,
                        hasHighDisclosure = hasHighDisclosure,
                    )

                stockNewsSummaryRepository.save(summary)

                if (existing != null) updated++ else created++
            }

            currentDate = currentDate.plusDays(1)
        }

        return StockAggregationResult(created = created, updated = updated)
    }

    data class AggregationResult(
        val stockCount: Int,
        val created: Int,
        val updated: Int,
    )

    data class StockAggregationResult(
        val created: Int,
        val updated: Int,
    )
}
