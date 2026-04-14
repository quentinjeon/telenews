package com.telenews.presentation.rest.stock

import com.telenews.application.stock.dto.NewsDensityResponse
import com.telenews.application.stock.dto.StockNewsByDateResponse
import com.telenews.application.stock.dto.StockPriceResponse
import com.telenews.application.stock.usecase.GetNewsDensityUseCase
import com.telenews.application.stock.usecase.GetStockNewsByDateUseCase
import com.telenews.application.stock.usecase.GetStockPricesUseCase
import com.telenews.domain.article.ContentType
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.time.LocalDate

/**
 * 종목 차트 × 뉴스 분석 API
 * - 캔들 차트 주가 데이터 (OHLCV)
 * - 캔들 클릭 → 해당 날짜 뉴스/공시/리서치
 * - 뉴스 밀도 데이터 (차트 마커용)
 */
@Tag(name = "Stock Analysis", description = "종목 차트 × 뉴스 분석 API")
@RestController
@RequestMapping("/api/v1/stocks")
class StockAnalysisController(
    private val getStockPricesUseCase: GetStockPricesUseCase,
    private val getStockNewsByDateUseCase: GetStockNewsByDateUseCase,
    private val getNewsDensityUseCase: GetNewsDensityUseCase,
) {

    /**
     * 캔들 차트 데이터 (OHLCV)
     * GET /api/v1/stocks/{code}/prices?period=1M
     */
    @Operation(summary = "종목 주가 데이터 조회 (캔들 차트용 OHLCV)")
    @GetMapping("/{code}/prices")
    fun getStockPrices(
        @PathVariable
        @Parameter(description = "종목코드 (예: 005930, TSLA)", required = true)
        code: String,

        @RequestParam(defaultValue = "1M")
        @Parameter(description = "기간: 1D, 5D, 1M, 6M, YTD, 1Y")
        period: String,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(description = "커스텀 시작일 (yyyy-MM-dd)")
        dateFrom: LocalDate?,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(description = "커스텀 종료일 (yyyy-MM-dd)")
        dateTo: LocalDate?,
    ): ResponseEntity<ApiResponse<StockPriceResponse>> {
        val result = getStockPricesUseCase.execute(code, period, dateFrom, dateTo)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    /**
     * 캔들 클릭 → 해당 날짜 종목 관련 뉴스 (핵심 API)
     * GET /api/v1/stocks/{code}/news-by-date?date=2026-03-10
     */
    @Operation(summary = "특정 날짜 종목 관련 뉴스/공시/리서치 조회 (캔들 클릭)")
    @GetMapping("/{code}/news-by-date")
    fun getStockNewsByDate(
        @PathVariable
        @Parameter(description = "종목코드", required = true)
        code: String,

        @RequestParam
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(description = "조회 날짜 (yyyy-MM-dd)", required = true)
        date: LocalDate,

        @RequestParam(required = false)
        @Parameter(description = "콘텐츠 유형 필터: NEWS, DISCLOSURE, RESEARCH")
        contentType: ContentType?,

        @RequestParam(defaultValue = "20")
        @Parameter(description = "최대 결과 수")
        size: Int,
    ): ResponseEntity<ApiResponse<StockNewsByDateResponse>> {
        val result = getStockNewsByDateUseCase.execute(code, date, contentType, size)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    /**
     * 뉴스 밀도 데이터 (차트 마커/히트맵용)
     * GET /api/v1/stocks/{code}/news-density?period=1M
     */
    @Operation(summary = "종목 뉴스 밀도 데이터 조회 (차트 마커용)")
    @GetMapping("/{code}/news-density")
    fun getNewsDensity(
        @PathVariable
        @Parameter(description = "종목코드", required = true)
        code: String,

        @RequestParam(defaultValue = "1M")
        @Parameter(description = "기간: 1M, 6M, YTD, 1Y")
        period: String,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(description = "커스텀 시작일")
        dateFrom: LocalDate?,

        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        @Parameter(description = "커스텀 종료일")
        dateTo: LocalDate?,
    ): ResponseEntity<ApiResponse<NewsDensityResponse>> {
        val result = getNewsDensityUseCase.execute(code, period, dateFrom, dateTo)
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
