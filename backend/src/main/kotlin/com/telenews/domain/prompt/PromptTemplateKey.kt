package com.telenews.domain.prompt

/**
 * AI 프롬프트 템플릿 키
 *
 * 실행 흐름:
 *   [수집] → SUMMARIZE_* (Layer 0)
 *         → articles 테이블 저장
 *
 *   [콘텐츠 만들기] → REFINE_COMMON (Layer 1)
 *                 → GENERATE_* (Layer 2)
 *                 → generated_contents 테이블 저장 (DRAFT)
 *
 *   [발행] → ApproveContentUseCase: status DRAFT→APPROVED (AI 호출 없음)
 */
enum class PromptTemplateKey(
    val layer: PromptLayer,
) {
    // ── Layer 0: 수집 시 자동 요약 ──────────────────────────────────────
    /** RSS/텔레그램 뉴스 요약. 사용처: OpenAiSummarizerAdapter.getSystemPrompt(NEWS) */
    SUMMARIZE_NEWS(PromptLayer.LAYER_0),

    /** DART 공시 요약 (법적 용어 → 쉬운 표현). 사용처: OpenAiSummarizerAdapter.getSystemPrompt(DISCLOSURE) */
    SUMMARIZE_DISCLOSURE(PromptLayer.LAYER_0),

    /** 증권사 리서치 요약 (목표가·투자의견 추출). 사용처: OpenAiSummarizerAdapter.getSystemPrompt(RESEARCH) */
    SUMMARIZE_RESEARCH(PromptLayer.LAYER_0),

    // ── Layer 1: 콘텐츠 만들기 — 정제 ────────────────────────────────────
    /** N개 기사 요약 → 핵심 인사이트 JSON 응축. 사용처: OpenAiContentRefinerAdapter.refine() */
    REFINE_COMMON(PromptLayer.LAYER_1),

    /** 클러스터 멤버들 → 1줄 임팩트 헤드라인. 사용처: OllamaClusterHookAdapter.generate() */
    GENERATE_CLUSTER_HOOK(PromptLayer.LAYER_1),

    // ── Layer 2: 콘텐츠 만들기 — 포맷 생성 ───────────────────────────────
    /** 트위터 스레드 생성 (280자 제한). 사용처: OpenAiContentGeneratorAdapter.generate(TWITTER) */
    GENERATE_TWITTER(PromptLayer.LAYER_2),

    /** 블로그 포스트 생성 (마크다운). 사용처: OpenAiContentGeneratorAdapter.generate(BLOG) */
    GENERATE_BLOG(PromptLayer.LAYER_2),

    /** 뉴스레터 생성. 사용처: OpenAiContentGeneratorAdapter.generate(NEWSLETTER) */
    GENERATE_NEWSLETTER(PromptLayer.LAYER_2),

    /** 리포트 생성. 사용처: OpenAiContentGeneratorAdapter.generate(REPORT) */
    GENERATE_REPORT(PromptLayer.LAYER_2),
    ;

    companion object {
        fun fromString(value: String): PromptTemplateKey =
            entries.firstOrNull { it.name == value }
                ?: throw IllegalArgumentException("알 수 없는 프롬프트 키: $value")
    }
}
