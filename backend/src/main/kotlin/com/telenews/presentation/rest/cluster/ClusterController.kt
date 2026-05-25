package com.telenews.presentation.rest.cluster

import com.telenews.application.cluster.dto.ClusterDetailResponse
import com.telenews.application.cluster.dto.ClusterIntradayResponse
import com.telenews.application.cluster.dto.TrendingClusterResponse
import com.telenews.application.cluster.service.ClusterRankingWeightsProvider
import com.telenews.application.cluster.usecase.GetAdvancedTrendingClustersUseCase
import com.telenews.application.cluster.usecase.GetClusterIntradayUseCase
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
    private val getAdvancedTrendingClustersUseCase: GetAdvancedTrendingClustersUseCase,
    private val manageClusterUseCase: ManageClusterUseCase,
    private val weightsProvider: ClusterRankingWeightsProvider,
    private val getClusterIntradayUseCase: GetClusterIntradayUseCase,
) {
    /**
     * 트렌딩 클러스터 목록
     * - category 미지정 시 전체 카테고리에서 인기 클러스터
     * - 카테고리 지정 시 해당 카테고리 한정
     * - algorithm=advanced 또는 CLUSTER_RANK_ENABLED=true 면 새 알고리즘(Velocity+CTR+Stock+MMR+Exploration)
     */
    @GetMapping("/trending")
    fun getTrending(
        @RequestParam(required = false) category: ArticleCategory?,
        @RequestParam(required = false, defaultValue = "12") windowHours: Long,
        @RequestParam(required = false, defaultValue = "2") minMembers: Int,
        @RequestParam(required = false, defaultValue = "10") limit: Int,
        @RequestParam(required = false) algorithm: String?,
    ): ApiResponse<List<TrendingClusterResponse>> {
        val useAdvanced =
            when (algorithm?.lowercase()) {
                "advanced" -> true
                "legacy" -> false
                else -> weightsProvider.current().enabled
            }
        val safeLimit = limit.coerceIn(1, 50)
        val data =
            if (useAdvanced) {
                getAdvancedTrendingClustersUseCase.getTrending(
                    category = category,
                    windowHours = windowHours,
                    minMembers = minMembers,
                    limit = safeLimit,
                )
            } else {
                getTrendingClustersUseCase.getTrending(
                    category = category,
                    windowHours = windowHours,
                    minMembers = minMembers,
                    limit = safeLimit,
                )
            }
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
        val data =
            getTrendingClustersUseCase.getTrendingByAllCategories(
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
    fun getDetail(
        @PathVariable id: Long,
    ): ApiResponse<ClusterDetailResponse> {
        val detail =
            manageClusterUseCase.getClusterDetail(id)
                ?: return ApiResponse.error("CLUSTER_NOT_FOUND", "클러스터를 찾을 수 없습니다")
        return ApiResponse.success(detail)
    }

    /**
     * 클러스터 분봉 임팩트 — 멤버별 (종목코드, 발행시각, 캔들, 메트릭) + 클러스터 단위 집계.
     * Area 7 프론트엔드 시각화 (분봉 차트, 거래량 히트맵) 용.
     */
    @GetMapping("/{id}/intraday")
    fun getIntraday(
        @PathVariable id: Long,
    ): ApiResponse<ClusterIntradayResponse> {
        val data =
            getClusterIntradayUseCase.execute(id)
                ?: return ApiResponse.error("CLUSTER_NOT_FOUND", "클러스터를 찾을 수 없습니다")
        return ApiResponse.success(data)
    }
}
