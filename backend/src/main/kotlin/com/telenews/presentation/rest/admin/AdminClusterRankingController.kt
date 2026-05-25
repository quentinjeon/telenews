package com.telenews.presentation.rest.admin

import com.telenews.application.cluster.dto.TrendingClusterResponse
import com.telenews.application.cluster.usecase.PreviewAdvancedTrendingUseCase
import com.telenews.application.cluster.usecase.UpdateClusterFeedSettingsUseCase
import com.telenews.domain.article.ArticleCategory
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * 어드민 — 클러스터 트렌딩 랭킹 가중치 관리 + 미리보기
 */
@Tag(name = "Admin - Cluster Ranking", description = "클러스터 트렌딩 랭킹 가중치/미리보기")
@RestController
@RequestMapping("/api/v1/admin/clusters/ranking")
class AdminClusterRankingController(
    private val updateSettingsUseCase: UpdateClusterFeedSettingsUseCase,
    private val previewUseCase: PreviewAdvancedTrendingUseCase,
) {
    @Operation(summary = "랭킹 가중치/설정 조회")
    @GetMapping("/settings")
    fun getSettings(): ResponseEntity<ApiResponse<Map<String, String>>> =
        ResponseEntity.ok(ApiResponse.success(updateSettingsUseCase.getAll()))

    @Operation(summary = "랭킹 가중치/설정 갱신")
    @PutMapping("/settings")
    fun updateSettings(
        @RequestBody request: UpdateRankingSettingsRequest,
    ): ResponseEntity<ApiResponse<Map<String, String>>> {
        val updated = updateSettingsUseCase.update(request.settings)
        return ResponseEntity.ok(ApiResponse.success(updated))
    }

    @Operation(summary = "랭킹 미리보기 — 가상 가중치로 top-N 산출 (저장 없음)")
    @PostMapping("/preview")
    fun preview(
        @RequestBody request: PreviewRankingRequest,
    ): ResponseEntity<ApiResponse<List<TrendingClusterResponse>>> {
        val category =
            request.category?.let {
                runCatching { ArticleCategory.valueOf(it.uppercase()) }.getOrNull()
            }
        val data =
            previewUseCase.preview(
                weightsOverrideMap = request.weights,
                category = category,
                windowHours = request.windowHours ?: 12L,
                minMembers = request.minMembers ?: 1,
                limit = (request.limit ?: 12).coerceIn(1, 50),
            )
        return ResponseEntity.ok(ApiResponse.success(data))
    }
}

data class UpdateRankingSettingsRequest(
    val settings: Map<String, String>,
)

data class PreviewRankingRequest(
    val weights: Map<String, String>? = null,
    val category: String? = null,
    val windowHours: Long? = null,
    val minMembers: Int? = null,
    val limit: Int? = null,
)
