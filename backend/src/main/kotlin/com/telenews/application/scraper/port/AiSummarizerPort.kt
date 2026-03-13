package com.telenews.application.scraper.port

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.Sentiment

/**
 * AI 요약 포트 (출력 어댑터 인터페이스)
 * - OpenAI GPT-4o-mini 등을 연결
 */
interface AiSummarizerPort {

    /**
     * 텍스트를 요약하고 메타데이터를 추출
     */
    suspend fun summarize(content: String): SummarizationResult

    /**
     * AI 서비스 상태 확인
     */
    suspend fun isAvailable(): Boolean
}

/**
 * AI 요약 결과 VO
 */
data class SummarizationResult(
    val title: String,
    val summary: String,
    val keywords: List<String>,
    val category: ArticleCategory,
    val importanceScore: Double,
    val sentiment: Sentiment,
)
