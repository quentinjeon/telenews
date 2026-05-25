package com.telenews.application.content.port

import com.telenews.domain.content.ContentJobSource

/**
 * Port: Prompt Layer 1 — 정제 레이어
 * - 선택된 N개의 article 요약을 하나의 응축된 인사이트 JSON으로 변환
 */
interface ContentRefinerPort {
    /**
     * 소스 기사들을 정제하여 핵심 인사이트로 응축
     * @param sources 선택된 소스 기사 목록 (우선순위 순)
     * @return 정제된 인사이트 (refined_context JSON)
     */
    suspend fun refine(sources: List<ContentJobSource>): RefinedContext

    /**
     * Prompt Layer 1 출력 구조
     */
    data class RefinedContext(
        val coreMessage: String,
        val keyPoints: List<KeyPoint>,
        val marketImpact: String,
        val riskFactors: List<String>,
        val stockMentions: List<StockMention>,
        val overallSentiment: String,
        val overallImportance: Double,
        val suggestedTags: List<String>,
    ) {
        fun toMap(): Map<String, Any> =
            mapOf(
                "core_message" to coreMessage,
                "key_points" to keyPoints.map { mapOf("point" to it.point, "importance" to it.importance) },
                "market_impact" to marketImpact,
                "risk_factors" to riskFactors,
                "stock_mentions" to stockMentions.map { mapOf("code" to it.code, "name" to it.name, "context" to it.context) },
                "overall_sentiment" to overallSentiment,
                "overall_importance" to overallImportance,
                "suggested_tags" to suggestedTags,
            )
    }

    data class KeyPoint(
        val point: String,
        val sourceIndices: List<Int>,
        val importance: Double,
    )

    data class StockMention(
        val code: String,
        val name: String,
        val context: String,
    )
}
