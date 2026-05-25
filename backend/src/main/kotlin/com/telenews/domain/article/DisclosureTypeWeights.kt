package com.telenews.domain.article

/**
 * 공시 유형별 임팩트 가중치 사전.
 *
 * - `DartDisclosureItemDto.classifyDisclosureType()` 가 생성하는 카테고리 값을 키로 사용.
 * - 분봉 임팩트 계산(클러스터 단위) 시 멤버 공시별 multiplier로 적용된다 — 유상증자 묶음은 분기보고서 묶음보다 더 큰 가중치.
 * - direction/level은 UI 라벨링과 백필 용도.
 *
 * 값 산정 근거 (한국 시장 통상 반응):
 *   - 합병/공개매수: 시장 영향 최상위
 *   - 증자/자사주: dilution vs buyback — 가중치 중상위, 방향은 케이스 의존
 *   - 정기/감사보고서: 정보성, 임팩트 낮음
 */
object DisclosureTypeWeights {
    const val DEFAULT_WEIGHT: Double = 1.0

    private val WEIGHTS: Map<String, Double> =
        mapOf(
            "합병/분할" to 1.8,
            "공개매수" to 1.7,
            "최대주주변경" to 1.6,
            "증자" to 1.4,
            "자사주" to 1.4,
            "실적공시" to 1.3,
            "주요사항" to 1.3,
            "전환증권" to 1.2,
            "배당" to 1.2,
            "정정공시" to 1.0,
            "감사보고서" to 0.8,
            "정기보고서" to 0.7,
            "기타" to 0.5,
        )

    private val DIRECTIONS: Map<String, String> =
        mapOf(
            "공개매수" to "UP",
            "자사주" to "UP",
            "배당" to "UP",
            "전환증권" to "DOWN",
            "정기보고서" to "NEUTRAL",
            "감사보고서" to "NEUTRAL",
        )

    private val LEVELS: Map<String, String> =
        mapOf(
            "합병/분할" to "HIGH",
            "공개매수" to "HIGH",
            "최대주주변경" to "HIGH",
            "증자" to "HIGH",
            "자사주" to "MEDIUM",
            "실적공시" to "MEDIUM",
            "주요사항" to "MEDIUM",
            "전환증권" to "MEDIUM",
            "배당" to "MEDIUM",
            "정정공시" to "MEDIUM",
            "감사보고서" to "LOW",
            "정기보고서" to "LOW",
            "기타" to "LOW",
        )

    /**
     * 멤버 공시별 임팩트 multiplier. 미매칭/null → [DEFAULT_WEIGHT].
     */
    fun weightFor(disclosureType: String?): Double {
        if (disclosureType.isNullOrBlank()) return DEFAULT_WEIGHT
        return WEIGHTS[disclosureType] ?: DEFAULT_WEIGHT
    }

    /**
     * 방향 힌트 (UP/DOWN/NEUTRAL) — 가격 변화 부호 모호 시 fallback.
     * null 이면 케이스 의존 (해당 공시 자체로는 방향 결정 불가).
     */
    fun directionHintFor(disclosureType: String?): String? {
        if (disclosureType.isNullOrBlank()) return null
        return DIRECTIONS[disclosureType]
    }

    /**
     * 임팩트 수준 라벨 (HIGH/MEDIUM/LOW). DisclosureDetail.impactLevel 백필용.
     */
    fun impactLevelFor(disclosureType: String?): String? {
        if (disclosureType.isNullOrBlank()) return null
        return LEVELS[disclosureType]
    }
}
