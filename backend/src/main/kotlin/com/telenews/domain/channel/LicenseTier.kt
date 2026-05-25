package com.telenews.domain.channel

/**
 * 채널(뉴스 소스) 저작권 라이선스 등급.
 *
 * 매체별 저작권 표시·이용약관을 5단계로 정규화한다. 수집/AI/노출 단계에서
 * 등급에 따라 자동으로 본문 저장·LLM 입력·이미지 처리를 제어한다.
 *
 * 결정 기준 (2026-05-25 현장 조사 결과):
 *   - 매체가 RSS `<copyright>` 또는 약관에서 "AI 학습·활용 금지"를 명시 → AI_RESTRICTED
 *   - "재판매 및 DB 금지" (통신사 표준) → AI_RESTRICTED
 *   - 일반 "무단 전재 금지" → STANDARD (헤드라인 + 자체 요약 + 발췌 인용은 관행상 허용)
 *   - CC/공공/자체 콘텐츠 → OPEN
 */
enum class LicenseTier {
    /** 자체 콘텐츠 / CC / 공공기관. 본문 저장·AI 학습 전체 허용. */
    OPEN,

    /**
     * 일반 매체. 본문 전문은 휘발성으로만(요약 생성 시점) 사용하고 영구 저장하지 않음.
     * RSS description + 자체 생성 요약은 저장·노출·임베딩 가능.
     * 대부분의 일간지/경제지 기본값.
     */
    STANDARD,

    /**
     * AI 학습·활용 금지를 명시한 매체 (연합뉴스, 뉴시스, Bloomberg 등).
     * 본문 전문을 LLM 입력으로 사용하지 않음. 헤드라인 + RSS description만으로
     * 자체 요약을 생성한다. 임베딩도 자체 요약문 기준.
     */
    AI_RESTRICTED,

    /** 제목 + URL + 게시 시각만 보관. RSS description도 저장 안 함. */
    HEADLINE_ONLY,

    /** 수집 자체 금지 (이용약관 위반 / robots.txt 차단). */
    BLOCKED,
    ;

    companion object {
        fun fromString(value: String?): LicenseTier =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: STANDARD
    }
}
