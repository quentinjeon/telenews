package com.telenews.presentation.rest.admin.content

import com.telenews.application.content.dto.*
import com.telenews.application.content.usecase.CreateContentJobUseCase
import com.telenews.application.content.usecase.GetContentJobsUseCase
import com.telenews.application.content.usecase.PreviewSourcesUseCase
import com.telenews.application.content.usecase.SuggestJobTitleUseCase
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@Tag(name = "Admin - Content Jobs", description = "AI 콘텐츠 생성 작업 관리 API")
@RestController
@RequestMapping("/api/v1/admin/content-jobs")
class AdminContentJobController(
    private val createContentJobUseCase: CreateContentJobUseCase,
    private val getContentJobsUseCase: GetContentJobsUseCase,
    private val previewSourcesUseCase: PreviewSourcesUseCase,
    private val suggestJobTitleUseCase: SuggestJobTitleUseCase,
) {
    @Operation(summary = "콘텐츠 생성 작업 목록 조회")
    @GetMapping
    fun getJobs(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<ApiResponse<List<ContentJobResponse>>> {
        val jobs = getContentJobsUseCase.getJobs(page, size)
        return ResponseEntity.ok(ApiResponse.success(jobs))
    }

    @Operation(summary = "콘텐츠 생성 작업 상세 조회")
    @GetMapping("/{id}")
    fun getJobById(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<ContentJobResponse>> {
        val job = getContentJobsUseCase.getJobById(id)
        return ResponseEntity.ok(ApiResponse.success(job))
    }

    @Operation(summary = "작업 상태 폴링")
    @GetMapping("/{id}/status")
    fun getJobStatus(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<ContentJobStatusResponse>> {
        val status = getContentJobsUseCase.getJobStatus(id)
        return ResponseEntity.ok(ApiResponse.success(status))
    }

    @Operation(summary = "수동 선택 모드로 콘텐츠 생성 작업 시작")
    @PostMapping("/manual")
    fun createManualJob(
        @RequestBody request: CreateManualContentJobRequest,
        @RequestHeader("X-Admin-Id", defaultValue = "1") adminId: Long,
    ): ResponseEntity<ApiResponse<ContentJobCreatedResponse>> {
        val result = createContentJobUseCase.createManualJob(request, adminId)
        return ResponseEntity.accepted().body(ApiResponse.success(result))
    }

    @Operation(summary = "최신 N개 자동 선택 모드로 콘텐츠 생성 작업 시작")
    @PostMapping("/latest-n")
    fun createLatestNJob(
        @RequestBody request: CreateLatestNContentJobRequest,
        @RequestHeader("X-Admin-Id", defaultValue = "1") adminId: Long,
    ): ResponseEntity<ApiResponse<ContentJobCreatedResponse>> {
        val result = createContentJobUseCase.createLatestNJob(request, adminId)
        return ResponseEntity.accepted().body(ApiResponse.success(result))
    }

    @Operation(summary = "소스 후보 미리보기 (LATEST_N 모드)")
    @PostMapping("/preview-sources")
    fun previewSources(
        @RequestBody request: PreviewSourcesRequest,
    ): ResponseEntity<ApiResponse<PreviewSourcesResponse>> {
        val result = previewSourcesUseCase.previewSources(request)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "작업 제목 AI 추천 (소스 기반)")
    @PostMapping("/suggest-title")
    fun suggestTitle(
        @RequestBody request: SuggestJobTitleRequest,
    ): ResponseEntity<ApiResponse<SuggestJobTitleResponse>> {
        val result = suggestJobTitleUseCase.execute(request)
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
