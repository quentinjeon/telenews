package com.telenews.application.classification.dto

import com.telenews.domain.classification.CategoryAnchor
import com.telenews.domain.classification.CategoryScore
import java.time.Instant

data class CategoryAnchorResponse(
    val id: Long?,
    val category: String,
    val displayName: String,
    val anchorText: String,
    val embeddingStatus: String,
    val embeddedAt: Instant?,
    val keywordWeight: Double,
    val embeddingWeight: Double,
    val sourceWeight: Double,
    val aiWeight: Double,
    val isActive: Boolean,
    val updatedAt: Instant,
    val embeddingDimensions: Int?,
) {
    companion object {
        fun from(a: CategoryAnchor): CategoryAnchorResponse =
            CategoryAnchorResponse(
                id = a.id,
                category = a.category.name,
                displayName = a.displayName,
                anchorText = a.anchorText,
                embeddingStatus = a.embeddingStatus.name,
                embeddedAt = a.embeddedAt,
                keywordWeight = a.keywordWeight,
                embeddingWeight = a.embeddingWeight,
                sourceWeight = a.sourceWeight,
                aiWeight = a.aiWeight,
                isActive = a.isActive,
                updatedAt = a.updatedAt,
                embeddingDimensions = a.anchorEmbedding?.size,
            )
    }
}

data class UpdateAnchorRequest(
    val anchorText: String? = null,
    val keywordWeight: Double? = null,
    val embeddingWeight: Double? = null,
    val sourceWeight: Double? = null,
    val aiWeight: Double? = null,
    val isActive: Boolean? = null,
)

data class CategoryScoreResponse(
    val category: String,
    val displayName: String,
    val keywordScore: Double,
    val embeddingScore: Double,
    val sourceScore: Double,
    val aiScore: Double,
    val totalScore: Double,
    val rankPosition: Int,
) {
    companion object {
        fun from(s: CategoryScore): CategoryScoreResponse =
            CategoryScoreResponse(
                category = s.category.name,
                displayName = s.category.displayName,
                keywordScore = s.keywordScore,
                embeddingScore = s.embeddingScore,
                sourceScore = s.sourceScore,
                aiScore = s.aiScore,
                totalScore = s.totalScore,
                rankPosition = s.rankPosition,
            )
    }
}

data class HybridReclassifyResponse(
    val totalProcessed: Int,
    val classified: Int,
    val lowConfidenceOrOthers: Int,
    val skipped: Int,
)

data class HybridClassificationStatsResponse(
    val totalArticles: Long,
    val classifiedHybrid: Long,
    val classifiedRule: Long,
    val classifiedAi: Long,
    val notClassified: Long,
    val avgConfidence: Double,
    val categoryDistribution: List<CategoryStat>,
)

data class CategoryStat(
    val category: String,
    val displayName: String,
    val count: Long,
    val avgConfidence: Double,
    val percentage: Double,
)
