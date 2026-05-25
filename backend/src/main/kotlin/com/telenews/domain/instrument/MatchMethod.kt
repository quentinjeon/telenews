package com.telenews.domain.instrument

/**
 * Instrument Resolution 매칭 방법
 * PRD §8.1 — 소스·검증 결과에 따른 confidence 상한
 */
enum class MatchMethod(
    val maxConfidence: Double,
) {
    DART_CODE(1.0),
    DART_CORP_NAME(0.9),
    AI_EXTRACT(0.85),
    KEYWORD(0.45),
    ADMIN_MANUAL(1.0),
    CLUSTER_AGGREGATE(1.0),
}
