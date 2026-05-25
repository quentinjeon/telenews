package com.telenews.application.stock.usecase

import com.telenews.application.stock.dto.StockPeriod
import com.telenews.application.stock.dto.StockPriceDto
import com.telenews.application.stock.dto.StockPriceResponse
import com.telenews.application.stock.dto.StockSummary
import com.telenews.domain.common.DomainException
import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.stock.StockRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/**
 * 종목 주가 조회 UseCase
 * - 캔들 차트용 OHLCV 데이터 조회
 * - 기간 선택 + 커스텀 날짜 범위 지원
 */
@Service
@Transactional(readOnly = true)
class GetStockPricesUseCase(
    private val stockRepository: StockRepository,
    private val stockPriceRepository: StockPriceRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 기간별 주가 데이터 조회
     *
     * @param stockCode 종목코드 (예: "005930", "TSLA")
     * @param period    기간 (1D, 5D, 1M, 6M, YTD, 1Y)
     * @param dateFrom  커스텀 시작일 (period 대신 사용)
     * @param dateTo    커스텀 종료일
     */
    fun execute(
        stockCode: String,
        period: String = "1M",
        dateFrom: LocalDate? = null,
        dateTo: LocalDate? = null,
    ): StockPriceResponse {
        val normalizedCode = stockCode.trim().uppercase()
        val stock =
            stockRepository.findByCode(normalizedCode)
                ?: throw DomainException.StockNotFound(normalizedCode)

        val stockPeriod = StockPeriod.fromString(period)
        val endDate = dateTo ?: LocalDate.now()
        val startDate = dateFrom ?: stockPeriod.startDate(endDate)

        log.debug("주가 조회: code={}, period={}, range=[{}~{}]", normalizedCode, stockPeriod.label, startDate, endDate)

        val prices = stockPriceRepository.findByCodeAndDateRange(normalizedCode, startDate, endDate)
        val priceDtos = prices.map { StockPriceDto.from(it) }

        return StockPriceResponse(
            stock = StockSummary.from(stock),
            prices = priceDtos,
            latestPrice = priceDtos.lastOrNull(),
            periodLabel = stockPeriod.labelKr,
        )
    }
}
