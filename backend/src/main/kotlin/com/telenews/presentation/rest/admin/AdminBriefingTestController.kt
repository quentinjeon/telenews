package com.telenews.presentation.rest.admin

import com.telenews.application.briefing.GenerateBriefUseCase
import com.telenews.application.trigger.attribution.AttributionEngine
import com.telenews.domain.briefing.Brief
import com.telenews.domain.trigger.Trigger
import com.telenews.domain.trigger.TriggerPayload
import com.telenews.domain.trigger.TriggerType
import com.telenews.infrastructure.security.UserPrincipal
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/**
 * Admin-only — Brief 파이프라인 수동 트리거 (개발/검증용).
 *
 * Trigger Engine 의 1분 cron 을 기다리지 않고 fake (ticker, payload) 로
 * Attribution → LLM → DB 저장까지 한 번 실행. 결과 brief 를 그대로 반환.
 *
 * Stage 1 까지: 모든 brief 가 REVIEW_PENDING 으로 저장됨 → 운영자 화면에서
 * APPROVE → Telegram 발송.
 *
 * 보안: ADMIN role 만 호출 가능.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D6
 */
@Tag(name = "Admin · Brief Pipeline Test", description = "Brief 생성 파이프라인 수동 트리거 (admin)")
@RestController
@RequestMapping("/api/v1/admin/briefings/test")
@PreAuthorize("hasRole('ADMIN')")
class AdminBriefingTestController(
    private val attributionEngine: AttributionEngine,
    private val generateBriefUseCase: GenerateBriefUseCase,
) {

    /**
     * 가짜 T1 PriceMove 트리거 1건을 만들어서 Brief 생성까지 돌린다.
     *
     * 요청:
     * ```json
     * {
     *   "userId": 8,
     *   "ticker": "005930",
     *   "changePct": -3.2,
     *   "sigma": 1.4
     * }
     * ```
     */
    @Operation(summary = "T1 PriceMove 가짜 트리거로 brief 생성 → REVIEW_PENDING 저장")
    @PostMapping("/price-move")
    fun simulatePriceMove(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestBody req: PriceMoveTestRequest,
    ): ResponseEntity<ApiResponse<TestRunResult>> {
        val now = Instant.now()
        val trigger = Trigger(
            userId = req.userId,
            ticker = req.ticker,
            type = TriggerType.T1_PRICE_MOVE,
            detectedAt = now,
            payload = TriggerPayload.PriceMove(
                windowMinutes = 15,
                changePct = req.changePct,
                sigma = req.sigma ?: 1.0,
                baselinePrice = 100_000L,
                currentPrice = (100_000L * (1.0 + req.changePct / 100.0)).toLong(),
            ),
        )
        val draft = attributionEngine.attribute(trigger, now)
        val brief: Brief? = generateBriefUseCase.execute(draft)
        return ResponseEntity.ok(
            ApiResponse.success(
                TestRunResult(
                    triggeredBy = principal.userId ?: -1L,
                    candidateCount = draft.candidates.size,
                    totalWeight = draft.totalWeight,
                    lowConfidence = draft.isLowConfidence,
                    briefId = brief?.id,
                    briefStatus = brief?.deliveryStatus?.name,
                    title = brief?.title,
                    content = brief?.content,
                ),
            ),
        )
    }

    data class PriceMoveTestRequest(
        val userId: Long,
        val ticker: String,
        val changePct: Double,
        val sigma: Double? = null,
    )

    data class TestRunResult(
        val triggeredBy: Long,
        val candidateCount: Int,
        val totalWeight: Double,
        val lowConfidence: Boolean,
        val briefId: Long?,
        val briefStatus: String?,
        val title: String?,
        val content: String?,
    )
}
