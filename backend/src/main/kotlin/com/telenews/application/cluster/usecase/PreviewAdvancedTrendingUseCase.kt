package com.telenews.application.cluster.usecase

import com.telenews.application.cluster.dto.TrendingClusterResponse
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.cluster.ClusterRankingWeights
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 어드민 미리보기 — 가상의 가중치를 적용해 top-N 결과를 산출 (저장 없음)
 */
@Service
class PreviewAdvancedTrendingUseCase(
    private val advancedUseCase: GetAdvancedTrendingClustersUseCase,
) {
    @Transactional(readOnly = true)
    fun preview(
        weightsOverrideMap: Map<String, String>?,
        category: ArticleCategory? = null,
        windowHours: Long = 12L,
        minMembers: Int = 1,
        limit: Int = 12,
    ): List<TrendingClusterResponse> {
        val weights =
            if (weightsOverrideMap.isNullOrEmpty()) {
                null
            } else {
                ClusterRankingWeights.fromMap(weightsOverrideMap).copy(enabled = true)
            }
        return advancedUseCase.getTrending(
            category = category,
            windowHours = windowHours,
            minMembers = minMembers,
            limit = limit,
            weightsOverride = weights,
        )
    }
}
