package com.telenews.presentation.rest.cluster

import com.telenews.application.cluster.dto.ClusterDetailResponse
import com.telenews.application.cluster.dto.TrendingClusterResponse
import com.telenews.application.cluster.usecase.GetTrendingClustersUseCase
import com.telenews.application.cluster.usecase.ManageClusterUseCase
import com.telenews.domain.article.ArticleCategory
import com.telenews.presentation.common.ApiResponse
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

/**
 * 공개 클러스터 API
 * - 메인 피드에서 카테고리별 트렌딩 클러스터 조회
 * - 클러스터 상세 (멤버 기사) 조회
 */
@RestController
@RequestMapping("/api/v1/clusters")
class ClusterController(
    private val getTrendingClustersUseCase: GetTrendingClustersUseCase,
    private val manageClusterUseCase: ManageClusterUseCase,
) {

    /**
     * 트렌딩 클러스터 목록
     * - category 미지정 시 전체 카테고리에서 인기 클러스터
     * - 카테고리 지정 시 해당 카테고리 한정
     */
    @GetMapping("/trending")
    fun getTrending(
        @RequestParam(required = false) category: ArticleCategory?,
        @RequestParam(required = false, defaultValue = "12") windowHours: Long,
        @RequestParam(required = false, defaultValue = "2") minMembers: Int,
        @RequestParam(required = false, defaultValue = "10") limit: Int,
    ): ApiResponse<List<TrendingClusterResponse>> {
        val data = getTrendingClustersUseCase.getTrending(
            category = category,
            windowHours = windowHours,
            minMembers = minMembers,
            limit = limit.coerceIn(1, 50),
        )
        return ApiResponse.success(data)
    }

    /**
     * 카테고리별 트렌딩 묶음 — 메인 피드에서 한 번에 모든 섹션 로드 시 사용
     */
    @GetMapping("/trending/by-category")
    fun getTrendingByAllCategories(
        @RequestParam(required = false, defaultValue = "12") windowHours: Long,
        @RequestParam(required = false, defaultValue = "2") minMembers: Int,
        @RequestParam(required = false, defaultValue = "5") limitPerCategory: Int,
    ): ApiResponse<Map<ArticleCategory, List<TrendingClusterResponse>>> {
        val data = getTrendingClustersUseCase.getTrendingByAllCategories(
            windowHours = windowHours,
            minMembers = minMembers,
            limitPerCategory = limitPerCategory.coerceIn(1, 20),
        )
        return ApiResponse.success(data)
    }

    /**
     * 클러스터 상세 (멤버 기사 포함)
     */
    @GetMapping("/{id}")
    fun getDetail(@PathVariable id: Long): ApiResponse<ClusterDetailResponse> {
        val detail = manageClusterUseCase.getClusterDetail(id)
            ?: return ApiResponse.error("CLUSTER_NOT_FOUND", "클러스터를 찾을 수 없습니다")
        return ApiResponse.success(detail)
    }
}
