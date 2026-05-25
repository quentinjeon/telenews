package com.telenews.application.briefing

import com.telenews.domain.briefing.BriefDraft
import com.telenews.domain.trigger.TriggerPayload
import com.telenews.domain.trigger.TriggerType
import org.springframework.stereotype.Component

/**
 * Brief LLM 프롬프트 빌더.
 *
 * 출력은 JSON. 형식이 강제되면 안전 필터 / 파서 로직이 단순해진다.
 *
 * 톤: v2 PRD §9.4 + Trustworthy & Calm 디자인 캐논. 추측 표현 우선,
 * "이유 미확정" 라벨도 허용 (실패가 아닌 신뢰 시그널).
 *
 * 주의: 이 프롬프트는 *모든 wow type 의 base* 가 아님. F1 Silent Move,
 * F2 Morning Signal 등은 자체 프롬프트를 가진다 (병렬 개발자 영역).
 * 여기는 WHY_MOVED (T1+T3) 전용.
 */
@Component
class BriefPromptBuilder {

    fun build(draft: BriefDraft): Prompt {
        val system = SYSTEM_PROMPT
        val user = buildString {
            appendLine("[종목]")
            appendLine("- 코드: ${draft.trigger.ticker}")
            draft.context.stockName?.let { appendLine("- 이름: $it") }
            appendLine()
            appendLine("[트리거]")
            appendLine(describeTrigger(draft))
            appendLine()
            if (draft.candidates.isNotEmpty()) {
                appendLine("[원인 후보 (weight 내림차순)]")
                draft.candidates.take(5).forEachIndexed { i, c ->
                    appendLine("${i + 1}. [${c.kind.name}] weight=${"%.1f".format(c.weight)} · ${c.summary}")
                }
                appendLine()
            }
            appendLine("[안전 제약]")
            appendLine("- 매수/매도/목표가/확실/보장/100% 단어 절대 사용 금지")
            appendLine("- 추정 표현 사용 (~로 추정됩니다, ~로 보입니다)")
            appendLine("- 5줄 이내, 각 줄 60자 이내")
            appendLine("- 원인 후보 totalWeight 가 낮으면 cause='이유미확정'")
            appendLine()
            appendLine("[출력 JSON 형식]")
            appendLine(OUTPUT_SCHEMA)
        }
        return Prompt(system = system, user = user)
    }

    private fun describeTrigger(draft: BriefDraft): String {
        val t = draft.trigger
        return when (val p = t.payload) {
            is TriggerPayload.PriceMove ->
                "T1 가격 이상 변동 — ${p.windowMinutes}분 윈도우, Δ=${"%.2f".format(p.changePct)}%, σ=${"%.3f".format(p.sigma)}"
            is TriggerPayload.DartDisclosure ->
                "T3 DART 공시 — type=${p.disclosureType ?: "미확정"}, impact=${p.impactLevel ?: "미확정"}, rcept=${p.rceptNo}"
            is TriggerPayload.VolumeSpike ->
                "T2 거래량 급증 — z=${"%.2f".format(p.zScore)}, current=${p.currentVolume}, base=${"%.0f".format(p.baselineAvg)}"
            is TriggerPayload.NewsBurst ->
                "T4 집중 보도 — ${p.articleCount}건 / ${p.distinctOutlets}매체 / ${p.windowHours}h"
            is TriggerPayload.Decoupling ->
                "T5 디커플링 — me=${"%.2f".format(p.myChangePct)}% vs peer=${"%.2f".format(p.peerAvgChangePct)}%"
        }.let { "${t.type.name} · $it" }
    }

    data class Prompt(val system: String, val user: String)

    companion object {
        private const val SYSTEM_PROMPT = """당신은 한국 주식 retail 투자자를 위한 공시·뉴스 해석 어시스턴트입니다.

원칙:
1. 추측 금지 — 근거 없는 단언 금지. "~로 추정됩니다", "~로 보입니다" 같은 추정 표현 사용.
2. 투자 권유 금지 — "매수", "매도", "목표가", "확실", "보장", "100%" 단어 절대 사용 금지.
3. 5줄 이내, 각 줄 60자 이내로 압축.
4. 원인 근거가 부족하면 cause='이유미확정' + impact='관찰' 로 정직하게 표시 (실패 아님 — 신뢰 시그널).
5. 출력은 반드시 JSON. 코드 블록(```)으로 감싸지 말 것."""

        private const val OUTPUT_SCHEMA = """{
  "headline": "1줄 요약 (60자 이내)",
  "summary": ["줄1", "줄2", "줄3", "줄4", "줄5"],
  "cause": "공시" | "보도" | "매크로" | "섹터" | "수급" | "복합" | "이유미확정",
  "impact": "긍정" | "부정" | "중립" | "주의" | "관찰"
}"""
    }
}

/** 트리거 타입 → 기본 cause 라벨 (LLM 이 cause 미선택 시 fallback). */
fun TriggerType.defaultCause(): String = when (this) {
    TriggerType.T1_PRICE_MOVE -> "수급"
    TriggerType.T2_VOLUME_SPIKE -> "수급"
    TriggerType.T3_DART_DISCLOSURE -> "공시"
    TriggerType.T4_NEWS_BURST -> "보도"
    TriggerType.T5_DECOUPLING -> "섹터"
}
