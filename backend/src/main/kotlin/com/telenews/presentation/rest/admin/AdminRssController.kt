package com.telenews.presentation.rest.admin

import com.telenews.application.scraper.usecase.RssCollectionJob
import com.telenews.application.scraper.usecase.RssCollectionJobService
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * 관리자용 RSS 수집 제어 API (비동기 방식)
 *
 * - POST /collect  → 수집 작업 시작 (202 Accepted)
 * - GET  /collect/status → 현재 수집 상태 조회
 */
@Tag(name = "Admin - RSS Collection", description = "관리자용 RSS 피드 수집 관리 API")
@RestController
@RequestMapping("/api/v1/admin/rss")
class AdminRssController(
    private val rssCollectionJobService: RssCollectionJobService,
) {
    @Operation(
        summary = "비동기 RSS 피드 수집 실행",
        description =
            "모든 활성 RSS 소스에서 비동기로 피드를 수집합니다. " +
                "force=true이면 needsScraping() 필터를 무시하고 모든 활성 소스에서 강제 수집합니다. " +
                "이미 수집 중이면 409를 반환합니다.",
    )
    @PostMapping("/collect")
    fun triggerCollection(
        @RequestParam(defaultValue = "false") force: Boolean,
    ): ResponseEntity<ApiResponse<RssCollectionJob>> {
        val jobId =
            rssCollectionJobService.startCollection(forceCollect = force)
                ?: return ResponseEntity
                    .status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error("COLLECTION_ALREADY_RUNNING", "이미 RSS 수집이 진행 중입니다."))

        val job = rssCollectionJobService.getStatus()
        return ResponseEntity
            .status(HttpStatus.ACCEPTED)
            .body(ApiResponse.success(job))
    }

    @Operation(
        summary = "RSS 수집 상태 조회",
        description = "현재 진행 중인 RSS 수집 작업의 상태와 진행률을 조회합니다.",
    )
    @GetMapping("/collect/status")
    fun getCollectionStatus(): ResponseEntity<ApiResponse<RssCollectionJob>> {
        val job = rssCollectionJobService.getStatus()
        return ResponseEntity.ok(ApiResponse.success(job))
    }
}
