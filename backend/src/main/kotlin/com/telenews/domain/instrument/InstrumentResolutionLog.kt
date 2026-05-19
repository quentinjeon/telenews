package com.telenews.domain.instrument

import java.time.Instant

/**
 * Instrument Resolution 처리 로그 (append-only)
 * - PRD §7.2: SKIP/FAILED 사유 추적 (IR-F20 대시보드용)
 * - lane: "DART" | "NEWS" | "TELEGRAM" | "CLUSTER"
 * - outcome: "SUCCESS" | "SKIPPED" | "FAILED"
 */
data class InstrumentResolutionLog(
    val id: Long? = null,
    val articleId: Long? = null,
    val clusterId: Long? = null,
    val stockCode: String? = null,
    val lane: String,
    val outcome: String,
    val matchMethod: String? = null,
    val confidence: Double? = null,
    val message: String? = null,
    val createdAt: Instant = Instant.now(),
)
