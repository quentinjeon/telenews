package com.telenews.presentation.rest.admin.prompt

import com.telenews.application.prompt.dto.*
import com.telenews.application.prompt.usecase.*
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.userdetails.UserDetails
import org.springframework.web.bind.annotation.*

@Tag(name = "Admin - Prompt Templates", description = "AI 프롬프트 템플릿 관리 API")
@RestController
@RequestMapping("/api/v1/admin/prompt-templates")
class AdminPromptTemplateController(
    private val getPromptTemplatesUseCase: GetPromptTemplatesUseCase,
    private val updatePromptTemplateUseCase: UpdatePromptTemplateUseCase,
    private val activatePromptVersionUseCase: ActivatePromptVersionUseCase,
    private val rollbackPromptVersionUseCase: RollbackPromptVersionUseCase,
    private val dryRunPromptUseCase: DryRunPromptUseCase,
) {
    @Operation(summary = "전체 템플릿 목록 조회 (키별 활성 버전)")
    @GetMapping
    fun getAllTemplates(): ResponseEntity<ApiResponse<List<PromptTemplateSummaryResponse>>> {
        val result = getPromptTemplatesUseCase.getAllActive()
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "특정 키의 활성 버전 상세 조회")
    @GetMapping("/{key}")
    fun getTemplate(
        @PathVariable key: String,
    ): ResponseEntity<ApiResponse<PromptTemplateDetailResponse>> {
        val result = getPromptTemplatesUseCase.getActiveByKey(key)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "버전 이력 목록 조회")
    @GetMapping("/{key}/versions")
    fun getVersions(
        @PathVariable key: String,
    ): ResponseEntity<ApiResponse<List<PromptTemplateDetailResponse>>> {
        val result = getPromptTemplatesUseCase.getVersionsByKey(key)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "특정 버전 상세 조회")
    @GetMapping("/{key}/versions/{version}")
    fun getVersionDetail(
        @PathVariable key: String,
        @PathVariable version: Int,
    ): ResponseEntity<ApiResponse<PromptTemplateDetailResponse>> {
        val result = getPromptTemplatesUseCase.getVersionDetail(key, version)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "프롬프트 수정 (새 버전 생성)")
    @PutMapping("/{key}")
    fun updateTemplate(
        @PathVariable key: String,
        @RequestBody request: UpdatePromptTemplateRequest,
        @AuthenticationPrincipal userDetails: UserDetails?,
    ): ResponseEntity<ApiResponse<PromptVersionCreatedResponse>> {
        val updatedBy = userDetails?.username ?: "admin"
        val result = updatePromptTemplateUseCase.update(key, request, updatedBy)
        return ResponseEntity.status(201).body(ApiResponse.success(result))
    }

    @Operation(summary = "특정 버전 활성화")
    @PostMapping("/{key}/activate/{version}")
    fun activateVersion(
        @PathVariable key: String,
        @PathVariable version: Int,
    ): ResponseEntity<ApiResponse<PromptVersionCreatedResponse>> {
        val result = activatePromptVersionUseCase.activate(key, version)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "특정 버전으로 롤백 (이력 보존)")
    @PostMapping("/{key}/rollback/{version}")
    fun rollbackVersion(
        @PathVariable key: String,
        @PathVariable version: Int,
        @AuthenticationPrincipal userDetails: UserDetails?,
    ): ResponseEntity<ApiResponse<PromptRollbackResponse>> {
        val rolledBackBy = userDetails?.username ?: "admin"
        val result = rollbackPromptVersionUseCase.rollback(key, version, rolledBackBy)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "드라이런 실행")
    @PostMapping("/{key}/dry-run")
    fun dryRun(
        @PathVariable key: String,
        @RequestBody request: DryRunRequest,
        @AuthenticationPrincipal userDetails: UserDetails?,
    ): ResponseEntity<ApiResponse<DryRunResponse>> {
        val createdBy = userDetails?.username ?: "admin"
        val result = dryRunPromptUseCase.dryRun(key, request, createdBy)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "드라이런 이력 조회")
    @GetMapping("/{key}/dry-run-logs")
    fun getDryRunLogs(
        @PathVariable key: String,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): ResponseEntity<ApiResponse<List<DryRunLogResponse>>> {
        val result = getPromptTemplatesUseCase.getDryRunLogs(key, page, size)
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
