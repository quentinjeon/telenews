package com.telenews.domain.prompt

/**
 * AI 프롬프트 처리 레이어
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │ LAYER_0 — 수집·요약 레이어 (뉴스 수집 시 자동 실행)              │
 * │   트리거: RSS/DART 수집 → AI 요약 스케줄러 (2분 주기)             │
 * │   어댑터: OpenAiSummarizerAdapter                               │
 * │   출력:   articles.summary / keywords / importanceScore 저장    │
 * ├─────────────────────────────────────────────────────────────────┤
 * │ LAYER_1 — 정제 레이어 (콘텐츠 만들기 실행 시 첫 번째 AI 호출)    │
 * │   트리거: 관리자가 "콘텐츠 만들기" 버튼 클릭                      │
 * │   어댑터: OpenAiContentRefinerAdapter                           │
 * │   입력:   ContentJobSource.articleSummary (Layer 0 결과 활용)    │
 * │   출력:   refined_context JSON (core_message, key_points 등)    │
 * ├─────────────────────────────────────────────────────────────────┤
 * │ LAYER_2 — 포맷 생성 레이어 (Layer 1 완료 직후 연속 실행)          │
 * │   트리거: Layer 1 완료 후 자동 실행 (별도 버튼 없음)               │
 * │   어댑터: OpenAiContentGeneratorAdapter                         │
 * │   입력:   Layer 1의 refined_context                              │
 * │   출력:   generated_contents 테이블 저장 (status: DRAFT)         │
 * └─────────────────────────────────────────────────────────────────┘
 *
 * ※ "발행(승인)"은 ApproveContentUseCase에서 status만 변경하며 AI 호출 없음
 */
enum class PromptLayer {
    /** 뉴스·공시·리서치 수집 시 AI 요약 (자동, 스케줄러) */
    LAYER_0,

    /** 콘텐츠 만들기 실행 시 N개 기사 → 핵심 인사이트 응축 */
    LAYER_1,

    /** Layer 1 완료 후 포맷별 최종 콘텐츠 생성 (TWITTER/BLOG 등) */
    LAYER_2,
}
