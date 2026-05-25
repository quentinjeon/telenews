package com.telenews.application.stock.usecase

import com.telenews.application.stock.dto.DailySummaryDto
import com.telenews.application.stock.dto.NewsDensityResponse
import com.telenews.application.stock.dto.StockPeriod
import com.telenews.application.stock.dto.StockSummary
import com.telenews.domain.article.Sentiment
import com.telenews.domain.common.DomainException
import com.telenews.domain.stock.StockNewsSummaryRepository
import com.telenews.domain.stock.StockRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/**
 * 뉴스 밀도 조회 UseCase (차트 마커용)
 * - stock_news_daily_summary 기반 기간별 일별 뉴스 밀도 데이터
 * - 캔들 차트 위 마커/히트맵 표시를 위한 사전 집계 데이터
 */
@Service
@Transactional(readOnly = true)
class GetNewsDensityUseCase(
    private val stockRepository: StockRepository,
    private val stockNewsSummaryRepository: StockNewsSummaryRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 기간별 뉴스 밀도 데이터 조회
     *
     * @param stockCode 종목코드
     * @param period    기간 (1M, 6M, YTD, 1Y)
     * @param dateFrom  커스텀 시작일
     * @param dateTo    커스텀 종료일
     */
    fun execute(
        stockCode: String,
        period: String = "1M",
        dateFrom: LocalDate? = null,
        dateTo: LocalDate? = null,
    ): NewsDensityResponse {
        val normalizedCode = stockCode.trim().uppercase()
        val stock =
            stockRepository.findByCode(normalizedCode)
                ?: throw DomainException.StockNotFound(normalizedCode)

        val stockPeriod = StockPeriod.fromString(period)
        val endDate = dateTo ?: LocalDate.now()
        val startDate = dateFrom ?: stockPeriod.startDate(endDate)

        log.debug("뉴스 밀도 조회: code={}, period={}, range=[{}~{}]", normalizedCode, stockPeriod.label, startDate, endDate)

        val summaries =
            stockNewsSummaryRepository.findByCodeAndDateRange(
                normalizedCode,
                startDate,
                endDate,
            )

        return NewsDensityResponse(
            stock = StockSummary.from(stock),
            dailySummaries =
                summaries.map {
                    DailySummaryDto.from(it, Sentiment.fromString(it.dominantSentiment()))
                },
        )
    }
}
