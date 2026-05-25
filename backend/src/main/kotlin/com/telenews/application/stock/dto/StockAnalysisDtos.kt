package com.telenews.application.stock.dto

import com.telenews.domain.article.Article
import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.ResearchDetail
import com.telenews.domain.article.Sentiment
import com.telenews.domain.stock.Stock
import com.telenews.domain.stock.StockNewsDailySummary
import com.telenews.domain.stock.StockPrice
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

// --- Period Enum ---

/**
 * 차트 기간 선택 Enum
 * - 프론트엔드 ChartPeriod와 1:1 대응
 * - startDate()로 기간 시작일 계산
 */
enum class StockPeriod(
    val label: String,
    val labelKr: String,
) {
    ONE_DAY("1D", "1일"),
    FIVE_DAYS("5D", "5일"),
    ONE_MONTH("1M", "1개월"),
    SIX_MONTHS("6M", "6개월"),
    YEAR_TO_DATE("YTD", "연초대비"),
    ONE_YEAR("1Y", "1년"),
    ;

    /**
     * 종료일 기준 시작일 계산
     */
    fun startDate(endDate: LocalDate): LocalDate =
        when (this) {
            ONE_DAY -> endDate
            FIVE_DAYS -> endDate.minusDays(4)
            ONE_MONTH -> endDate.minusMonths(1)
            SIX_MONTHS -> endDate.minusMonths(6)
            YEAR_TO_DATE -> LocalDate.of(endDate.year, 1, 1)
            ONE_YEAR -> endDate.minusYears(1)
        }

    companion object {
        fun fromString(value: String): StockPeriod = entries.find { it.label.equals(value, ignoreCase = true) } ?: ONE_MONTH
    }
}

// --- Common DTOs ---

data class StockSummary(
    val code: String,
    val name: String,
    val market: String,
    val marketDisplayName: String,
    val latestPrice: Long? = null,
    val changePct: BigDecimal? = null,
) {
    companion object {
        fun from(
            stock: Stock,
            latestPrice: Long? = null,
            changePct: BigDecimal? = null,
        ): StockSummary =
            StockSummary(
                code = stock.code,
                name = stock.name,
                market = stock.market.name,
                marketDisplayName = stock.market.displayName,
                latestPrice = latestPrice,
                changePct = changePct,
            )
    }
}

// --- Stock Prices API DTOs ---

data class StockPriceDto(
    val date: String,
    val open: Long,
    val high: Long,
    val low: Long,
    val close: Long,
    val volume: Long,
    val changePct: BigDecimal?,
) {
    companion object {
        fun from(stockPrice: StockPrice): StockPriceDto =
            StockPriceDto(
                date = stockPrice.tradeDate.format(DateTimeFormatter.ISO_DATE),
                open = stockPrice.openPrice,
                high = stockPrice.highPrice,
                low = stockPrice.lowPrice,
                close = stockPrice.closePrice,
                volume = stockPrice.volume,
                changePct = stockPrice.changePct,
            )
    }
}

data class StockPriceResponse(
    val stock: StockSummary,
    val prices: List<StockPriceDto>,
    val latestPrice: StockPriceDto?,
    val periodLabel: String,
)

// --- Stock News By Date API DTOs ---

data class StockDateArticle(
    val id: Long,
    val contentType: String,
    val contentTypeDisplayName: String,
    val title: String,
    val summary: String,
    val originalUrl: String?,
    val importanceScore: Double,
    val sentiment: String,
    val sentimentDisplayName: String,
    val relevanceScore: Double,
    val publishedAt: String?,
    val sourceName: String,
    val disclosureDetail: DisclosureDetailDto? = null,
    val researchDetail: ResearchDetailDto? = null,
) {
    companion object {
        private val KOREA_ZONE = ZoneId.of("Asia/Seoul")

        fun from(
            article: Article,
            relevanceScore: Double,
            disclosureDetail: DisclosureDetail? = null,
            researchDetail: ResearchDetail? = null,
        ): StockDateArticle =
            StockDateArticle(
                id = article.id ?: 0,
                contentType = article.contentType.name,
                contentTypeDisplayName = article.contentType.displayName,
                title = article.title,
                summary = article.summary,
                originalUrl = article.originalUrl,
                importanceScore = article.importanceScore,
                sentiment = article.sentiment.name,
                sentimentDisplayName = article.sentiment.displayName,
                relevanceScore = relevanceScore,
                publishedAt =
                    article.publishedAt
                        ?.atZone(KOREA_ZONE)
                        ?.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                        ?: article.createdAt
                            .atZone(KOREA_ZONE)
                            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                sourceName = article.sourceType.displayName,
                disclosureDetail = disclosureDetail?.let { DisclosureDetailDto.from(it) },
                researchDetail = researchDetail?.let { ResearchDetailDto.from(it) },
            )
    }
}

data class DisclosureDetailDto(
    val disclosureType: String?,
    val dartRceptNo: String?,
    val filingDate: String?,
    val reporterName: String?,
    val stockCode: String?,
    val stockName: String?,
    val impactLevel: String?,
    val impactDirection: String?,
) {
    companion object {
        fun from(detail: DisclosureDetail): DisclosureDetailDto =
            DisclosureDetailDto(
                disclosureType = detail.disclosureType,
                dartRceptNo = detail.dartRceptNo,
                filingDate = detail.filingDate?.format(DateTimeFormatter.ISO_DATE),
                reporterName = detail.reporterName,
                stockCode = detail.stockCode,
                stockName = detail.stockName,
                impactLevel = detail.impactLevel,
                impactDirection = detail.impactDirection,
            )
    }
}

data class ResearchDetailDto(
    val securitiesFirm: String?,
    val analystName: String?,
    val targetPrice: Long?,
    val investmentOpinion: String?,
    val reportDate: String?,
    val stockCode: String?,
    val stockName: String?,
) {
    companion object {
        fun from(detail: ResearchDetail): ResearchDetailDto =
            ResearchDetailDto(
                securitiesFirm = detail.securitiesFirm,
                analystName = detail.analystName,
                targetPrice = detail.targetPrice,
                investmentOpinion = detail.investmentOpinion,
                reportDate = detail.reportDate?.format(DateTimeFormatter.ISO_DATE),
                stockCode = detail.stockCode,
                stockName = detail.stockName,
            )
    }
}

data class StockNewsByDateResponse(
    val stock: StockSummary,
    val date: String,
    val articles: List<StockDateArticle>,
    val totalCount: Int,
    val priceInfo: StockPriceDto?,
)

// --- News Density API DTOs ---

data class DailySummaryDto(
    val date: String,
    val totalCount: Int,
    val newsCount: Int,
    val disclosureCount: Int,
    val researchCount: Int,
    val hasHighDisclosure: Boolean,
    val maxImportance: Double,
    val dominantSentiment: String,
    val dominantSentimentDisplayName: String,
) {
    companion object {
        fun from(
            summary: StockNewsDailySummary,
            dominantSentiment: Sentiment,
        ): DailySummaryDto =
            DailySummaryDto(
                date = summary.summaryDate.format(DateTimeFormatter.ISO_DATE),
                totalCount = summary.totalCount,
                newsCount = summary.newsCount,
                disclosureCount = summary.disclosureCount,
                researchCount = summary.researchCount,
                hasHighDisclosure = summary.hasHighDisclosure,
                maxImportance = summary.maxImportance,
                dominantSentiment = dominantSentiment.name,
                dominantSentimentDisplayName = dominantSentiment.displayName,
            )
    }
}

data class NewsDensityResponse(
    val stock: StockSummary,
    val dailySummaries: List<DailySummaryDto>,
)

// --- Stock Search API DTOs ---

data class StockSearchResult(
    val code: String,
    val name: String,
    val market: String,
    val marketDisplayName: String,
    val latestPrice: Long? = null,
    val changePct: BigDecimal? = null,
) {
    companion object {
        fun from(
            stock: Stock,
            latestPrice: Long? = null,
            changePct: BigDecimal? = null,
        ): StockSearchResult =
            StockSearchResult(
                code = stock.code,
                name = stock.name,
                market = stock.market.name,
                marketDisplayName = stock.market.displayName,
                latestPrice = latestPrice,
                changePct = changePct,
            )
    }
}
