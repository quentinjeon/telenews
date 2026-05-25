package com.telenews.presentation.rest.admin.content

import com.telenews.application.content.dto.*
import com.telenews.application.content.usecase.ApproveContentUseCase
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@Tag(name = "Admin - Generated Contents", description = "AI 생성 콘텐츠 관리 API")
@RestController
@RequestMapping("/api/v1/admin/generated-contents")
class AdminGeneratedContentController(
    private val approveContentUseCase: ApproveContentUseCase,
) {
    @Operation(summary = "생성 콘텐츠 목록 조회")
    @GetMapping
    fun getContents(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(required = false) status: String?,
    ): ResponseEntity<ApiResponse<List<GeneratedContentResponse>>> {
        val contents = approveContentUseCase.getContents(page, size, status)
        return ResponseEntity.ok(ApiResponse.success(contents))
    }

    @Operation(summary = "생성 콘텐츠 상세 조회")
    @GetMapping("/{id}")
    fun getContentById(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<GeneratedContentResponse>> {
        val content = approveContentUseCase.getContentById(id)
        return ResponseEntity.ok(ApiResponse.success(content))
    }

    /**
     * 콘텐츠 수정 — PUT + PATCH 양쪽 지원 (handoff §4.2 followup-content-edit-method 해소)
     *  - PUT: 전체 본문 교체 의미 (기존 클라이언트 호환 유지)
     *  - PATCH: 부분 수정 의미 (RESTful 명세에 맞춰 신규 노출 권장)
     * 두 메서드 모두 동일한 UseCase 호출.
     */
    @Operation(summary = "콘텐츠 수정 (관리자 편집) — PUT/PATCH 양쪽 허용")
    @RequestMapping(value = ["/{id}"], method = [RequestMethod.PUT, RequestMethod.PATCH])
    fun editContent(
        @PathVariable id: Long,
        @RequestBody body: EditBodyRequest,
    ): ResponseEntity<ApiResponse<GeneratedContentResponse>> {
        val result = approveContentUseCase.editContent(EditContentRequest(id, body.editedBody))
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "콘텐츠 Soft Delete — deleted_at 타임스탬프 기록 (하드 삭제 미제공)")
    @DeleteMapping("/{id}")
    fun softDeleteContent(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<GeneratedContentResponse>> {
        val result = approveContentUseCase.softDelete(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "콘텐츠 승인")
    @PostMapping("/{id}/approve")
    fun approve(
        @PathVariable id: Long,
        @RequestHeader("X-Admin-Id", defaultValue = "1") adminId: Long,
    ): ResponseEntity<ApiResponse<GeneratedContentResponse>> {
        val result = approveContentUseCase.approve(ApproveContentRequest(id, adminId))
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "콘텐츠 반려 (사유 필수)")
    @PostMapping("/{id}/reject")
    fun reject(
        @PathVariable id: Long,
        @RequestBody body: RejectBodyRequest,
    ): ResponseEntity<ApiResponse<GeneratedContentResponse>> {
        val result = approveContentUseCase.reject(RejectContentRequest(id, body.reason))
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}

data class EditBodyRequest(
    val editedBody: String,
)

data class RejectBodyRequest(
    val reason: String,
)
