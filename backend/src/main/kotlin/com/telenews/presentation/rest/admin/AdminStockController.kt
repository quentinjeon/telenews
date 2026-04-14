package com.telenews.presentation.rest.admin

import com.telenews.application.stock.usecase.CollectStockPricesUseCase
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@Tag(name = "Admin - Stock", description = "종목 주가 수동 수집 API")
@RestController
@RequestMapping("/api/v1/admin/stocks")
class AdminStockController(
    private val collectStockPricesUseCase: CollectStockPricesUseCase,
) {
    @Operation(summary = "전체 종목 주가 수동 수집 (최근 N일)")
    @PostMapping("/prices/collect")
    fun collectAllPrices(
        @RequestParam(defaultValue = "30") daysBack: Int,
    ): ResponseEntity<ApiResponse<CollectStockPricesUseCase.CollectionResult>> {
        val result = collectStockPricesUseCase.collectAll(daysBack = daysBack.coerceIn(1, 365))
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "특정 종목 주가 수동 수집")
    @PostMapping("/prices/collect/{stockCode}")
    fun collectByCode(
        @PathVariable stockCode: String,
        @RequestParam(defaultValue = "365") daysBack: Int,
    ): ResponseEntity<ApiResponse<CollectStockPricesUseCase.StockCollectionResult>> {
        val result = collectStockPricesUseCase.collectByCode(stockCode, daysBack = daysBack.coerceIn(1, 730))
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
