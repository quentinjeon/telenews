package com.telenews.application.content.port

import com.telenews.application.content.port.ContentRefinerPort.RefinedContext
import com.telenews.domain.content.ContentJobSource
import com.telenews.domain.content.OutputFormat

/**
 * Port: Prompt Layer 2 — 포맷 생성 레이어
 * - refined_context를 받아 목적별 포맷의 최종 콘텐츠 생성
 */
interface ContentGeneratorPort {

    /**
     * 정제된 인사이트를 목적 포맷으로 변환
     * @param refinedContext Layer 1 출력 (정제된 인사이트)
     * @param outputFormat 출력 포맷 (TWITTER / BLOG 등)
     * @param promptOverride 사용자가 위저드에서 1회성 적용한 system 프롬프트 (null/blank 면 DB 활성 프롬프트 사용)
     * @param sources Layer 1 입력에 사용된 소스 스냅샷 (원문 발췌 증강용)
     * @return 생성된 콘텐츠
     */
    suspend fun generate(
        refinedContext: RefinedContext,
        outputFormat: OutputFormat,
        promptOverride: String? = null,
        sources: List<ContentJobSource> = emptyList(),
    ): GeneratedContentResult

    data class GeneratedContentResult(
        /** 포맷에 맞게 조합된 전체 콘텐츠 본문 */
        val contentBody: String,
        /** 포맷별 메타 정보 (tweet_count, seo_keywords 등) */
        val contentMeta: Map<String, Any>?,
        /** AI 자체 품질 평가 점수 (0.0~1.0) */
        val qualityScore: Double?,
        /** 경고 목록 (280자 초과 트윗, 분량 부족 등) */
        val warnings: List<String> = emptyList(),
    )
}
