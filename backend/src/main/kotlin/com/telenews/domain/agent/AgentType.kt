package com.telenews.domain.agent

/**
 * 에이전트 유형
 */
enum class AgentType(val displayName: String) {
    NEWS_AGENT("뉴스 에이전트"),
    CHART_AGENT("차트 에이전트"),
    PORTFOLIO_AGENT("포트폴리오 에이전트"),
    AGGREGATED("종합 시그널"),
    ;

    companion object {
        fun fromString(value: String): AgentType =
            entries.find { it.name == value.uppercase() } ?: AGGREGATED
    }
}
