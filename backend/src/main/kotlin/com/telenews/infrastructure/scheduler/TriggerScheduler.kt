package com.telenews.infrastructure.scheduler

import com.telenews.application.briefing.GenerateBriefUseCase
import com.telenews.application.trigger.EvaluateTriggersUseCase
import com.telenews.application.trigger.attribution.AttributionEngine
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * Why Moved? 트리거 평가 스케줄러.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D4
 *
 * 매 1분 1회. 검사 시점에 [EvaluateTriggersUseCase] 가 장 운영시간 / T3 조건을
 * 알아서 분기하므로, 이 스케줄러는 *fire & log* 만 한다.
 *
 * 후속 단계 (D5 AttributionEngine, D6 BriefGenerator) 는 별도 스케줄러로
 * 분리하지 않고 이 흐름 안에서 chain 호출 — pipeline 일관성 + observability
 * 단순화. D5/D6 가 구현되면 [evaluateTriggers] 안에서 이어서 호출.
 */
@Component
class TriggerScheduler(
    private val evaluateTriggersUseCase: EvaluateTriggersUseCase,
    private val attributionEngine: AttributionEngine,
    private val generateBriefUseCase: GenerateBriefUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(
        fixedDelayString = "\${trigger.evaluation.interval-ms:60000}",
        initialDelay = 15_000L,
    )
    fun evaluateTriggers() {
        val started = System.currentTimeMillis()
        val triggers =
            try {
                evaluateTriggersUseCase.evaluate()
            } catch (e: Exception) {
                log.error("트리거 평가 실패: ${e.message}", e)
                return
            }
        val elapsedMs = System.currentTimeMillis() - started
        if (triggers.isEmpty()) {
            log.debug("trigger sweep — 0 emitted ({} ms)", elapsedMs)
        } else {
            log.info(
                "trigger sweep — {}건 발동 ({}, {} ms)",
                triggers.size,
                triggers.groupingBy { it.type }.eachCount(),
                elapsedMs,
            )
            // D5: AttributionEngine — 각 트리거에 대해 원인 후보 ranking
            //     생성된 BriefDraft 는 D6 에서 LLM Brief 로 변환됨.
            triggers.forEach { trigger ->
                val draft = attributionEngine.attribute(trigger)
                log.info(
                    "draft [{}/{}] candidates={} totalWeight={} lowConfidence={}",
                    trigger.ticker,
                    trigger.type,
                    draft.candidates.size,
                    "%.2f".format(draft.totalWeight),
                    draft.isLowConfidence,
                )
                // D6: LLM Brief 생성 + 안전 필터 + REVIEW_PENDING 저장
                try {
                    generateBriefUseCase.execute(draft)
                } catch (e: Exception) {
                    log.error(
                        "brief 생성 실패 ticker={}: {}",
                        trigger.ticker,
                        e.message,
                        e,
                    )
                }
                // TODO(D6b): 운영자 검수 큐 화면 + DispatchBriefUseCase (Telegram 발송)
            }
        }
    }
}
