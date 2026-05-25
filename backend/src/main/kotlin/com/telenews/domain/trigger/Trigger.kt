package com.telenews.domain.trigger

import java.time.Instant

/**
 * 트리거 — Why Moved? wedge 의 "메시지가 발송될 만한 사건" 1건.
 *
 * Brief 의 *원료* 이지 *Brief 그 자체* 가 아니다 — 이후 AttributionEngine 이
 * 원인 후보를 채우고, LLM 이 5줄 본문을 만들면 [com.telenews.domain.briefing.Brief]
 * 로 승격된다.
 *
 * PRD: Docs/prd/20260525-why-moved-wedge-v2-prd.md §7  (T1~T5 트리거 정의)
 *      Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D4
 *
 * 트리거 자체는 *영속화하지 않는다* — Brief 가 만들어지면 source_trigger JSON
 * (V46) 으로 묶여서 함께 저장된다. 영속 외부에서는 in-memory dedup cache 가
 * "같은 (user, ticker, type) 30분" 룰로 폭주를 막는다.
 */
data class Trigger(
    val userId: Long,
    val ticker: String,
    val type: TriggerType,
    val detectedAt: Instant,
    val payload: TriggerPayload,
)

enum class TriggerType {
    /** 가격 이상 변동 (15분 윈도우, ±3% 또는 ±2σ). */
    T1_PRICE_MOVE,

    /** 거래량 급증 (분봉 z > 2.5). */
    T2_VOLUME_SPIKE,

    /** DART 공시 발생 (P0 화이트리스트). */
    T3_DART_DISCLOSURE,

    /** 24h 내 N건 이상 매체 보도 집중. */
    T4_NEWS_BURST,

    /** 섹터/지수 동조 이상 (decoupling). */
    T5_DECOUPLING,
}

/**
 * 트리거 유형별 페이로드. [Trigger.type] 과 짝지어 사용.
 *
 * AttributionEngine 이 원인 후보 ranking 시 이 정보를 사용하고,
 * LLM 프롬프트에도 그대로 전달돼 5줄 메시지를 만든다.
 */
sealed interface TriggerPayload {
    data class PriceMove(
        val windowMinutes: Int,
        val changePct: Double,
        val sigma: Double,
        val baselinePrice: Long,
        val currentPrice: Long,
    ) : TriggerPayload

    data class VolumeSpike(
        val windowMinutes: Int,
        val zScore: Double,
        val currentVolume: Long,
        val baselineAvg: Double,
    ) : TriggerPayload

    data class DartDisclosure(
        val rceptNo: String,
        val disclosureType: String?,
        val reportName: String?,
        val impactLevel: String?,
        val impactDirection: String?,
        val filingAt: Instant,
    ) : TriggerPayload

    data class NewsBurst(
        val windowHours: Int,
        val articleCount: Int,
        val distinctOutlets: Int,
        val toneSummary: String?,
    ) : TriggerPayload

    data class Decoupling(
        val peerAvgChangePct: Double,
        val sectorEtfChangePct: Double?,
        val myChangePct: Double,
        val gapPct: Double,
    ) : TriggerPayload
}
