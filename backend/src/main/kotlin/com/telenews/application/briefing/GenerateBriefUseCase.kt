package com.telenews.application.briefing

import com.fasterxml.jackson.databind.ObjectMapper
import com.telenews.domain.briefing.Brief
import com.telenews.domain.briefing.BriefDraft
import com.telenews.domain.briefing.BriefRepository
import com.telenews.domain.briefing.BriefingType
import com.telenews.domain.briefing.DeliveryStatus
import com.telenews.infrastructure.ai.ollama.OllamaChatClient
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId
import java.util.Base64

/**
 * BriefDraft (D5) → LLM 호출 → SafetyFilter → DB 저장 (REVIEW_PENDING).
 *
 * 흐름:
 *   1. BriefPromptBuilder 가 system + user 프롬프트 생성
 *   2. OllamaChatClient.chat(jsonMode=true) 로 LLM 호출
 *   3. JSON 파싱
 *   4. SafetyFilter 통과 확인 — 위반 시 1회 재생성
 *   5. 통과 시 Brief 객체 build → BriefRepository.save (REVIEW_PENDING)
 *   6. 운영자 검수 통과 → DispatchBriefUseCase (D6b)
 *
 * Stage 1 까지: 모든 brief 가 REVIEW_PENDING 으로 저장됨. 운영자 검수 후
 * APPROVED → SENT.
 * Stage 2 이후: 안전 필터 통과 시 자동 APPROVED → SENT.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D6
 */
@Service
@Transactional
class GenerateBriefUseCase(
    private val promptBuilder: BriefPromptBuilder,
    private val ollamaClient: OllamaChatClient,
    private val safetyFilter: SafetyFilter,
    private val briefRepository: BriefRepository,
    private val objectMapper: ObjectMapper,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val zoneKst = ZoneId.of("Asia/Seoul")

    fun execute(draft: BriefDraft): Brief? {
        val prompt = promptBuilder.build(draft)

        // 1st attempt
        val firstRaw = ollamaClient.chat(
            systemPrompt = prompt.system,
            userContent = prompt.user,
            jsonMode = true,
            maxTokens = 600,
            temperature = 0.2,
        ) ?: run {
            log.warn("LLM 호출 실패 — brief 생성 중단 (ticker=${draft.trigger.ticker})")
            return null
        }

        val (json, safetyHit) = applyWithRetry(prompt, firstRaw)
        if (json == null) {
            log.error("LLM 출력 파싱 실패 (ticker=${draft.trigger.ticker})")
            return null
        }

        val parsed = runCatching { objectMapper.readValue(json, BriefLlmOutput::class.java) }
            .getOrElse {
                log.error("LLM JSON 파싱 실패: ${it.message}\n원문=$json")
                return null
            }

        // Safety filter: 마지막 검수. retry 후에도 위반이면 REVIEW_PENDING 로 보냄
        // (운영자 검수에서 final 결정).
        val content = formatContent(parsed)
        val safetyVerdict = safetyFilter.check(content)
        val deliveryStatus = when {
            safetyVerdict is SafetyCheckResult.Violation -> DeliveryStatus.REVIEW_PENDING
            safetyHit -> DeliveryStatus.REVIEW_PENDING
            else -> DeliveryStatus.REVIEW_PENDING // Stage 1 정책: 무조건 검수
        }

        val title = "[${draft.trigger.ticker}] ${parsed.headline}".take(500)
        val brief = Brief(
            userId = draft.trigger.userId,
            briefingDate = LocalDate.now(zoneKst),
            briefingType = BriefingType.WHY_MOVED,
            title = title,
            content = content,
            stockSummariesJson = objectMapper.writeValueAsString(
                listOf(mapOf("ticker" to draft.trigger.ticker)),
            ),
            deliveryStatus = deliveryStatus,
            sourceTriggerJson = objectMapper.writeValueAsString(
                mapOf(
                    "type" to draft.trigger.type.name,
                    "detectedAt" to draft.trigger.detectedAt.toString(),
                    "payload" to draft.trigger.payload,
                    "cause" to (parsed.cause ?: draft.trigger.type.defaultCause()),
                    "impact" to (parsed.impact ?: "관찰"),
                    "candidateCount" to draft.candidates.size,
                    "totalWeight" to draft.totalWeight,
                ),
            ),
            shareToken = randomShareToken(),
        )

        val saved = briefRepository.save(brief)
        log.info(
            "brief saved id={} ticker={} type={} status={}",
            saved.id,
            draft.trigger.ticker,
            BriefingType.WHY_MOVED,
            deliveryStatus,
        )
        return saved
    }

    /** Safety violation 시 1회만 재시도. retry 후에도 위반이면 (json, true) 반환. */
    private fun applyWithRetry(
        prompt: BriefPromptBuilder.Prompt,
        firstRaw: String,
    ): Pair<String?, Boolean> {
        val firstClean = extractJson(firstRaw)
        if (firstClean != null && safetyFilter.check(firstClean) is SafetyCheckResult.Pass) {
            return firstClean to false
        }
        log.warn("brief safety 위반 — 1회 재시도 (사유: 1차 출력에 금지어)")
        val retryRaw = ollamaClient.chat(
            systemPrompt = prompt.system + "\n\n[중요] 직전 출력에 금지어가 포함되었습니다. 다시 작성하세요. 매수/매도/목표가/확실/보장/100%/추천 표현 절대 사용 금지.",
            userContent = prompt.user,
            jsonMode = true,
            maxTokens = 600,
            temperature = 0.2,
        ) ?: return firstClean to true
        val retryClean = extractJson(retryRaw)
        return retryClean to (retryClean == null || safetyFilter.check(retryClean) is SafetyCheckResult.Violation)
    }

    private fun extractJson(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) return trimmed
        // Sometimes LLM wraps in code block — strip
        val withoutFence = trimmed
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        return if (withoutFence.startsWith("{")) withoutFence else null
    }

    private fun formatContent(p: BriefLlmOutput): String = buildString {
        appendLine(p.headline)
        appendLine()
        p.summary.take(5).forEach { line -> appendLine("▸ $line") }
        appendLine()
        appendLine("원인: ${p.cause ?: "이유미확정"}  ·  영향도: ${p.impact ?: "관찰"}")
        appendLine()
        appendLine("※ 본 브리핑은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다.")
        appendLine("🤖 AI 자동 생성")
    }

    private fun randomShareToken(): String {
        val bytes = ByteArray(20)
        SECURE_RANDOM.nextBytes(bytes)
        return URL_ENCODER.encodeToString(bytes)
    }

    /** LLM JSON 출력 시그니처. cause/impact 는 NULL 가능 (LLM 누락 대비). */
    data class BriefLlmOutput(
        val headline: String,
        val summary: List<String>,
        val cause: String? = null,
        val impact: String? = null,
    )

    companion object {
        private val SECURE_RANDOM = SecureRandom()
        private val URL_ENCODER = Base64.getUrlEncoder().withoutPadding()
    }
}
