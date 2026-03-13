package com.telenews.presentation.rest.admin

import com.telenews.application.scraper.usecase.CollectRssFeedsUseCase
import com.telenews.application.scraper.usecase.CollectionResult
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * 관리자용 RSS 수집 제어 API
 */
@Tag(name = "Admin - RSS Collection", description = "관리자용 RSS 피드 수집 관리 API")
@RestController
@RequestMapping("/api/v1/admin/rss")
class AdminRssController(
    private val collectRssFeedsUseCase: CollectRssFeedsUseCase,
) {

    @Operation(summary = "수동 RSS 피드 수집 실행", description = "모든 활성 RSS 소스에서 즉시 피드를 수집합니다.")
    @PostMapping("/collect")
    fun triggerCollection(): ResponseEntity<ApiResponse<CollectionResult>> {
        val result = collectRssFeedsUseCase.collectFromAllActiveSources()
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
