package com.telenews.presentation.rest.admin

import com.telenews.application.theme.dto.*
import com.telenews.application.theme.usecase.ManageThemeUseCase
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * 어드민 테마 관리 REST API
 * - 테마 CRUD
 * - 소스-테마 매핑
 */
@Tag(name = "Admin - Themes", description = "어드민 테마/카테고리 관리 API")
@RestController
@RequestMapping("/api/v1/admin/themes")
class AdminThemeController(
    private val manageThemeUseCase: ManageThemeUseCase,
) {
    @Operation(summary = "전체 테마 목록 조회")
    @GetMapping
    fun getAllThemes(
        @RequestParam(required = false, defaultValue = "false") activeOnly: Boolean,
    ): ResponseEntity<ApiResponse<List<ThemeResponse>>> {
        val themes =
            if (activeOnly) {
                manageThemeUseCase.getActiveThemes()
            } else {
                manageThemeUseCase.getAllThemes()
            }
        return ResponseEntity.ok(ApiResponse.success(themes))
    }

    @Operation(summary = "테마 상세 조회")
    @GetMapping("/{id}")
    fun getTheme(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<ThemeResponse>> {
        val theme = manageThemeUseCase.getThemeById(id)
        return ResponseEntity.ok(ApiResponse.success(theme))
    }

    @Operation(summary = "테마 생성")
    @PostMapping
    fun createTheme(
        @RequestBody command: CreateThemeCommand,
    ): ResponseEntity<ApiResponse<ThemeResponse>> {
        val theme = manageThemeUseCase.createTheme(command)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(theme))
    }

    @Operation(summary = "테마 수정")
    @PutMapping("/{id}")
    fun updateTheme(
        @PathVariable id: Long,
        @RequestBody command: UpdateThemeCommand,
    ): ResponseEntity<ApiResponse<ThemeResponse>> {
        val theme = manageThemeUseCase.updateTheme(id, command)
        return ResponseEntity.ok(ApiResponse.success(theme))
    }

    @Operation(summary = "테마 활성/비활성 토글")
    @PatchMapping("/{id}/toggle")
    fun toggleTheme(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<ThemeResponse>> {
        val theme = manageThemeUseCase.toggleThemeActive(id)
        return ResponseEntity.ok(ApiResponse.success(theme))
    }

    @Operation(summary = "테마 삭제")
    @DeleteMapping("/{id}")
    fun deleteTheme(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<Nothing>> {
        manageThemeUseCase.deleteTheme(id)
        return ResponseEntity.noContent().build()
    }

    @Operation(summary = "소스에 매핑된 테마 조회")
    @GetMapping("/source/{sourceId}")
    fun getThemesBySource(
        @PathVariable sourceId: Long,
    ): ResponseEntity<ApiResponse<List<ThemeResponse>>> {
        val themes = manageThemeUseCase.getThemesBySourceId(sourceId)
        return ResponseEntity.ok(ApiResponse.success(themes))
    }

    @Operation(summary = "소스에 테마 할당 (기존 매핑 교체)")
    @PutMapping("/source/{sourceId}")
    fun assignThemesToSource(
        @PathVariable sourceId: Long,
        @RequestBody command: AssignThemeCommand,
    ): ResponseEntity<ApiResponse<Unit>> {
        manageThemeUseCase.assignThemesToSource(sourceId, command)
        return ResponseEntity.ok(ApiResponse.success(Unit))
    }
}
