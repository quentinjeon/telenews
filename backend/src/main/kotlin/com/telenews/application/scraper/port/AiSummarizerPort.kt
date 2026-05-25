package com.telenews.application.scraper.port

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.Sentiment

/**
 * AI 요약 포트 (출력 어댑터 인터페이스)
 * - OpenAI GPT-4o-mini 등을 연결
 * - content_type별 프롬프트 분기 지원
 */
interface AiSummarizerPort {
    /**
     * 텍스트를 요약하고 메타데이터를 추출
     * - 기본 뉴스 프롬프트 사용
     */
    suspend fun summarize(content: String): SummarizationResult

    /**
     * content_type별 전용 프롬프트로 요약
     * - NEWS: 표준 뉴스 요약
     * - DISCLOSURE: 공시 전용 (법적 용어 변환, 종목 자동 추출)
     * - RESEARCH: 리서치 전용 (투자의견, 목표가 추출)
     */
    suspend fun summarize(
        content: String,
        contentType: ContentType,
    ): SummarizationResult

    /**
     * AI 서비스 상태 확인
     */
    suspend fun isAvailable(): Boolean
}

/**
 * AI 요약 결과 VO (통합 콘텐츠 모델)
 */
data class SummarizationResult(
    val title: String,
    val summary: String,
    val keywords: List<String>,
    val category: ArticleCategory,
    val importanceScore: Double,
    val sentiment: Sentiment,
    // ⭐ 공시 전용 필드
    val disclosureType: String? = null,
    // ⭐ 리서치 전용 필드
    val targetPrice: Long? = null,
    val investmentOpinion: String? = null,
    // ⭐ 종목 태그 (공시/리서치에서 자동 추출)
    val stockTags: List<StockTagResult> = emptyList(),
)

/**
 * AI가 추출한 종목 태그 정보
 */
data class StockTagResult(
    val stockCode: String,
    val stockName: String,
    val relevanceScore: Double = 0.5,
)
