package com.telenews.presentation.rest.stock

import com.telenews.application.stock.dto.StockDetailResponse
import com.telenews.application.stock.dto.StockResponse
import com.telenews.application.stock.dto.StockTimelineResponse
import com.telenews.application.stock.usecase.GetStocksUseCase
import com.telenews.presentation.common.ApiResponse
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * 종목 API 컨트롤러 (공개)
 * - 종목 목록 / 검색 / 상세 / 타임라인
 */
@RestController
@RequestMapping("/api/v1/stocks")
class StockController(
    private val getStocksUseCase: GetStocksUseCase,
) {

    /**
     * 종목 목록 조회
     * GET /api/v1/stocks?query=삼성
     */
    @GetMapping
    fun getStocks(
        @RequestParam(required = false) query: String?,
    ): ResponseEntity<ApiResponse<List<StockResponse>>> {
        val stocks = if (query.isNullOrBlank()) {
            getStocksUseCase.getAllActiveStocks()
        } else {
            getStocksUseCase.searchStocks(query)
        }
        return ResponseEntity.ok(ApiResponse.success(stocks))
    }

    /**
     * 종목 상세 조회 (관련 기사 포함)
     * GET /api/v1/stocks/{code}
     */
    @GetMapping("/{code}")
    fun getStockDetail(
        @PathVariable code: String,
    ): ResponseEntity<ApiResponse<StockDetailResponse>> {
        val detail = getStocksUseCase.getStockByCode(code)
        return ResponseEntity.ok(ApiResponse.success(detail))
    }

    /**
     * 종목별 기사 타임라인
     * GET /api/v1/stocks/{code}/timeline?page=0&size=20
     */
    @GetMapping("/{code}/timeline")
    fun getStockTimeline(
        @PathVariable code: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<ApiResponse<StockTimelineResponse>> {
        val timeline = getStocksUseCase.getStockTimeline(code, page, size)
        return ResponseEntity.ok(ApiResponse.success(timeline))
    }
}
