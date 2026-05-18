package com.telenews.presentation.rest.admin

import com.telenews.application.cluster.dto.ClusterDetailResponse
import com.telenews.application.cluster.dto.ClusterStatsResponse
import com.telenews.application.cluster.dto.ClusterSummaryResponse
import com.telenews.application.cluster.dto.PublishClusterRequest
import com.telenews.application.cluster.dto.RejectClusterRequest
import com.telenews.application.cluster.usecase.ApplyClusterPublishRulesUseCase
import com.telenews.application.cluster.usecase.AssignArticleToClusterUseCase
import com.telenews.application.cluster.usecase.ClusterPublishAllResult
import com.telenews.application.cluster.usecase.ManageClusterUseCase
import com.telenews.application.embedding.usecase.GenerateEmbeddingUseCase
import com.telenews.domain.article.ContentType
import com.telenews.domain.cluster.ClusterStatus
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.security.Principal

@Tag(name = "Admin - Cluster", description = "기사 클러스터 큐레이션 API (Phase 4.8)")
@RestController
@RequestMapping("/api/v1/admin/clusters")
class AdminClusterController(
    private val manageClusterUseCase: ManageClusterUseCase,
    private val assignArticleToClusterUseCase: AssignArticleToClusterUseCase,
    private val applyClusterPublishRulesUseCase: ApplyClusterPublishRulesUseCase,
    private val generateEmbeddingUseCase: GenerateEmbeddingUseCase,
) {

    @Operation(summary = "클러스터 목록 (상태/카테고리 필터)")
    @GetMapping
    fun getClusters(
        @RequestParam(required = false) status: String?,
        @RequestParam(required = false) contentType: String?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "lastUpdatedAt") sortBy: String,
        @RequestParam(defaultValue = "desc") sortDirection: String,
    ): ResponseEntity<ApiResponse<Page<ClusterSummaryResponse>>> {
        val direction = if (sortDirection.lowercase() == "asc") Sort.Direction.ASC else Sort.Direction.DESC
        val pageable = PageRequest.of(page, size, Sort.by(direction, sortBy))

        val statusEnum = status?.let { runCatching { ClusterStatus.valueOf(it.uppercase()) }.getOrNull() }
        val contentTypeEnum = contentType?.let { runCatching { ContentType.valueOf(it.uppercase()) }.getOrNull() }

        val result = manageClusterUseCase.getClusters(statusEnum, contentTypeEnum, pageable)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "클러스터 상세 (멤버 포함)")
    @GetMapping("/{id}")
    fun getClusterDetail(@PathVariable id: Long): ResponseEntity<ApiResponse<ClusterDetailResponse?>> {
        val detail = manageClusterUseCase.getClusterDetail(id)
            ?: return ResponseEntity.status(404).body(ApiResponse.error("Cluster not found", "CLUSTER_NOT_FOUND"))
        return ResponseEntity.ok(ApiResponse.success(detail))
    }

    @Operation(summary = "클러스터 통계")
    @GetMapping("/stats")
    fun getStats(): ResponseEntity<ApiResponse<ClusterStatsResponse>> {
        return ResponseEntity.ok(ApiResponse.success(manageClusterUseCase.getStats()))
    }

    @Operation(summary = "클러스터 발행 (관리자 수동 발행)")
    @PostMapping("/{id}/publish")
    fun publishCluster(
        @PathVariable id: Long,
        @RequestBody request: PublishClusterRequest,
        principal: Principal?,
    ): ResponseEntity<ApiResponse<ClusterSummaryResponse>> {
        val reviewer = principal?.name ?: request.reviewer
        val result = manageClusterUseCase.publishCluster(id, reviewer, request.note)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "클러스터 반려")
    @PostMapping("/{id}/reject")
    fun rejectCluster(
        @PathVariable id: Long,
        @RequestBody request: RejectClusterRequest,
        principal: Principal?,
    ): ResponseEntity<ApiResponse<ClusterSummaryResponse>> {
        val reviewer = principal?.name ?: request.reviewer
        val result = manageClusterUseCase.rejectCluster(id, reviewer, request.reason)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(
        summary = "PENDING_REVIEW 클러스터 전체 발행",
        description = "검토 대기 중인 모든 클러스터를 일괄 PUBLISHED 전환하고, 발행 가능한 멤버 기사들도 PUBLISHED 로 전환",
    )
    @PostMapping("/publish-all")
    fun publishAllPending(
        @RequestBody(required = false) request: PublishAllClustersRequest?,
        principal: Principal?,
    ): ResponseEntity<ApiResponse<ClusterPublishAllResult>> {
        val reviewer = principal?.name ?: request?.reviewer ?: "admin"
        val result = manageClusterUseCase.publishAllPending(reviewer, request?.note)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "임베딩 + 클러스터링 + 자동발행 일괄 수동 트리거")
    @PostMapping("/run-pipeline")
    fun runPipeline(
        @RequestParam(defaultValue = "20") embeddingBatch: Int,
        @RequestParam(defaultValue = "50") clusteringBatch: Int,
    ): ResponseEntity<ApiResponse<Map<String, Any>>> {
        val embedResult = generateEmbeddingUseCase.processPendingEmbeddings(embeddingBatch)
        val clusterResult = assignArticleToClusterUseCase.assignBatch(clusteringBatch)
        val publishResult = applyClusterPublishRulesUseCase.applyRules(100)

        val response = mapOf(
            "embedding" to mapOf(
                "total" to embedResult.total,
                "succeeded" to embedResult.succeeded,
                "failed" to embedResult.failed,
            ),
            "clustering" to mapOf(
                "total" to clusterResult.total,
                "absorbed" to clusterResult.absorbed,
                "createdNew" to clusterResult.createdNew,
                "skipped" to clusterResult.skipped,
            ),
            "publishing" to mapOf(
                "evaluated" to publishResult.evaluated,
                "autoPublished" to publishResult.autoPublished,
                "skipped" to publishResult.skipped,
                "articlesPublished" to publishResult.articlesPublished,
            ),
        )
        return ResponseEntity.ok(ApiResponse.success(response))
    }
}

data class PublishAllClustersRequest(
    val reviewer: String? = null,
    val note: String? = null,
)
