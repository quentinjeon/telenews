package com.telenews.domain.briefing

import com.telenews.domain.trigger.Trigger
import java.time.Instant

/**
 * Brief 의 *원료* — Trigger + Attribution candidates 를 모아둔 중간 객체.
 *
 * 흐름:
 *   Trigger → AttributionEngine.attribute(trigger) → BriefDraft
 *           → GenerateBriefUseCase.fill(draft)     → Brief (LLM 5줄)
 *           → operator review                       → DispatchBriefUseCase
 *
 * BriefDraft 자체는 영속화하지 않는다 — DB 에 들어가는 건 LLM 이 본문을 채운
 * [Brief] 부터. Draft 는 process 메모리 안의 흐르는 객체.
 *
 * PRD: Docs/prd/20260525-why-moved-wedge-v2-prd.md §9.3 (Attribution weights)
 *      Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D5
 */
data class BriefDraft(
    val trigger: Trigger,
    val candidates: List<AttributionCandidate>,
    val context: BriefContext,
    val createdAt: Instant = Instant.now(),
) {
    /** confidence — 가중치 합 / 임계값. AttributionEngine 이 계산. */
    val totalWeight: Double get() = candidates.sumOf { it.weight }

    /** weight 가 충분히 낮으면 "이유 미확정" 라벨 — wedge 정직성 핵심. */
    val isLowConfidence: Boolean get() = totalWeight < LOW_CONFIDENCE_THRESHOLD

    val topCandidate: AttributionCandidate? get() = candidates.firstOrNull()

    companion object {
        const val LOW_CONFIDENCE_THRESHOLD = 2.5
    }
}

/**
 * 원인 후보 1건. weight 순으로 정렬된 채로 [BriefDraft.candidates] 에 들어감.
 */
data class AttributionCandidate(
    val kind: AttributionKind,
    val weight: Double,
    val summary: String,
    /** 후보의 원본 ref — DART rceptNo, article ID, sector code 등. */
    val ref: String,
    val payload: Map<String, Any?> = emptyMap(),
)

enum class AttributionKind {
    /** DART 공시 (P0 화이트리스트 가중치 5.0, 그 외 3.0) — v2 PRD §9.3. */
    DART_P0,
    DART_OTHER,

    /** 1시간 내 매체 ≥5건 보도 (4.0). */
    NEWS_BURST,

    /** 24시간 내 매체 2-4건 보도 (2.0). */
    NEWS_MODERATE,

    /** 섹터 ETF 동조 (2.5) — M3 F1 Silent Move 작업에서 채움. */
    SECTOR_PEER,

    /** KOSPI/KOSDAQ 동조 (1.5). */
    INDEX_PEER,

    /** 텔레그램 채널 언급 급증 (1.5). */
    TELEGRAM_BUZZ,
}

/**
 * AttributionEngine 이 LLM 에게 *맥락 정보* 로 함께 넘기는 부가 자료.
 * 후보 ranking 에는 영향 없지만 5줄 본문 생성에 사용된다.
 */
data class BriefContext(
    val recentDartCount: Int = 0,
    val recentArticleCount: Int = 0,
    val stockName: String? = null,
    val sectorChangePct: Double? = null,
    val indexChangePct: Double? = null,
)
