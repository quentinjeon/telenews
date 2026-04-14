package com.telenews.domain.agent

/**
 * 시그널 근거 요소 유형
 */
enum class FactorType(val displayName: String, val agentType: AgentType) {
    // NewsAgent 요소
    NEWS_SENTIMENT("뉴스 감성", AgentType.NEWS_AGENT),
    DISCLOSURE_IMPACT("공시 영향", AgentType.NEWS_AGENT),
    RESEARCH_OPINION("리서치 의견", AgentType.NEWS_AGENT),
    NEWS_VOLUME("뉴스 볼륨", AgentType.NEWS_AGENT),

    // ChartAgent 요소
    RSI("RSI 지표", AgentType.CHART_AGENT),
    MACD("MACD 지표", AgentType.CHART_AGENT),
    BOLLINGER("볼린저 밴드", AgentType.CHART_AGENT),
    MOVING_AVERAGE("이동평균선", AgentType.CHART_AGENT),
    VOLUME_ANALYSIS("거래량 분석", AgentType.CHART_AGENT),
    TREND("추세 분석", AgentType.CHART_AGENT),

    // PortfolioAgent 요소
    POSITION_SIZE("포지션 크기", AgentType.PORTFOLIO_AGENT),
    RISK_RATIO("리스크 비율", AgentType.PORTFOLIO_AGENT),
    TRADING_HISTORY("매매 이력", AgentType.PORTFOLIO_AGENT),
    SECTOR_CONCENTRATION("섹터 집중도", AgentType.PORTFOLIO_AGENT),
    ;

    companion object {
        fun fromString(value: String): FactorType =
            entries.find { it.name == value.uppercase() } ?: NEWS_SENTIMENT

        fun byAgent(agentType: AgentType): List<FactorType> =
            entries.filter { it.agentType == agentType }
    }
}
