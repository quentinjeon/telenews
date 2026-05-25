package com.telenews.presentation.rest.admin

import com.telenews.application.briefing.DispatchBriefUseCase
import com.telenews.application.user.usecase.telegram.ClaimTelegramLinkUseCase
import com.telenews.domain.briefing.BriefRepository
import com.telenews.domain.briefing.BriefingType
import com.telenews.domain.briefing.DeliveryStatus
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.time.LocalDate

/**
 * Admin · Brief 검수 큐 + 발송 API.
 *
 *   GET  /api/v1/admin/briefings?status=REVIEW_PENDING&type=WHY_MOVED — 검수 큐
 *   POST /api/v1/admin/briefings/{id}/approve  — 승인 (자동 발송 옵션)
 *   POST /api/v1/admin/briefings/{id}/reject   — 반려
 *   POST /api/v1/admin/briefings/{id}/dispatch — 즉시 발송 (APPROVED 만)
 *   POST /api/v1/admin/telegram/manual-claim   — bot polling 미구현 동안 수동 매핑
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D6b
 */
@Tag(name = "Admin · Brief Review", description = "Brief 검수 큐 + 발송 + Telegram 수동 매핑")
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
class AdminBriefReviewController(
    private val briefRepository: BriefRepository,
    private val dispatchBriefUseCase: DispatchBriefUseCase,
    private val claimTelegramLinkUseCase: ClaimTelegramLinkUseCase,
) {

    @Operation(summary = "검수 큐 — type/status 필터")
    @GetMapping("/briefings")
    fun listForReview(
        @RequestParam(required = false) type: String? = null,
        @RequestParam(required = false) status: String? = null,
        @RequestParam(defaultValue = "50") limit: Int = 50,
    ): ResponseEntity<ApiResponse<List<BriefReviewDto>>> {
        val types = type?.let { listOf(BriefingType.valueOf(it.uppercase())) }
            ?: BriefingType.values().toList()
        val statuses = status?.let { listOf(DeliveryStatus.valueOf(it.uppercase())) }
            ?: listOf(DeliveryStatus.REVIEW_PENDING, DeliveryStatus.APPROVED)
        val items = briefRepository.findForReview(types, statuses, limit)
            .map { BriefReviewDto.from(it) }
        return ResponseEntity.ok(ApiResponse.success(items))
    }

    @Operation(summary = "승인 (옵션: autoDispatch=true 시 즉시 발송)")
    @PostMapping("/briefings/{id}/approve")
    fun approve(
        @PathVariable id: Long,
        @RequestParam(defaultValue = "false") autoDispatch: Boolean,
    ): ResponseEntity<ApiResponse<ApproveResultDto>> {
        val brief = briefRepository.findById(id)
            ?: return ResponseEntity.ok(ApiResponse.error("NOT_FOUND", "brief not found"))
        val approved = briefRepository.save(brief.markApproved())
        val approvedId = approved.id
            ?: return ResponseEntity.ok(ApiResponse.error("SAVE_FAILED", "brief save returned no id"))
        val dispatchResult = if (autoDispatch) dispatchBriefUseCase.execute(approvedId) else null
        return ResponseEntity.ok(
            ApiResponse.success(
                ApproveResultDto(
                    briefId = approvedId,
                    status = approved.deliveryStatus.name,
                    dispatched = dispatchResult is DispatchBriefUseCase.DispatchResult.Sent,
                    dispatchDetail = dispatchResult?.let { describeDispatch(it) },
                ),
            ),
        )
    }

    @Operation(summary = "반려")
    @PostMapping("/briefings/{id}/reject")
    fun reject(@PathVariable id: Long): ResponseEntity<ApiResponse<Unit>> {
        val brief = briefRepository.findById(id)
            ?: return ResponseEntity.ok(ApiResponse.error("NOT_FOUND", "brief not found"))
        briefRepository.save(brief.markRejected())
        return ResponseEntity.ok(ApiResponse.success(Unit))
    }

    @Operation(summary = "즉시 발송 (APPROVED brief 만)")
    @PostMapping("/briefings/{id}/dispatch")
    fun dispatch(@PathVariable id: Long): ResponseEntity<ApiResponse<String>> {
        val result = dispatchBriefUseCase.execute(id)
        return ResponseEntity.ok(ApiResponse.success(describeDispatch(result)))
    }

    @Operation(summary = "Telegram 수동 매핑 (bot polling 미구현 동안 수동 claim)")
    @PostMapping("/telegram/manual-claim")
    fun manualClaim(
        @RequestBody req: ManualClaimRequest,
    ): ResponseEntity<ApiResponse<String>> {
        val result = claimTelegramLinkUseCase.execute(
            token = req.token,
            chatId = req.chatId,
            telegramUsername = req.telegramUsername,
        )
        val msg = when (result) {
            is ClaimTelegramLinkUseCase.Result.Claimed -> "claimed (userId=${result.userId})"
            is ClaimTelegramLinkUseCase.Result.AlreadyLinked -> "already linked (userId=${result.userId})"
            ClaimTelegramLinkUseCase.Result.Expired -> "token expired"
            ClaimTelegramLinkUseCase.Result.NotFound -> "token not found"
        }
        return ResponseEntity.ok(ApiResponse.success(msg))
    }

    private fun describeDispatch(r: DispatchBriefUseCase.DispatchResult): String = when (r) {
        is DispatchBriefUseCase.DispatchResult.Sent -> "sent (messageId=${r.messageId})"
        is DispatchBriefUseCase.DispatchResult.Failed -> "failed: ${r.reason}"
        is DispatchBriefUseCase.DispatchResult.InvalidState -> "invalid state: ${r.current}"
        DispatchBriefUseCase.DispatchResult.NoChannel -> "user has no active telegram chat"
        DispatchBriefUseCase.DispatchResult.NotFound -> "brief not found"
    }

    data class ManualClaimRequest(
        val token: String,
        val chatId: Long,
        val telegramUsername: String? = null,
    )

    data class ApproveResultDto(
        val briefId: Long,
        val status: String,
        val dispatched: Boolean,
        val dispatchDetail: String? = null,
    )

    data class BriefReviewDto(
        val id: Long,
        val userId: Long,
        val briefingDate: LocalDate,
        val briefingType: String,
        val deliveryStatus: String,
        val title: String,
        val content: String,
        val createdAt: Instant,
        val sentAt: Instant?,
    ) {
        companion object {
            fun from(b: com.telenews.domain.briefing.Brief) = BriefReviewDto(
                id = b.id ?: -1,
                userId = b.userId,
                briefingDate = b.briefingDate,
                briefingType = b.briefingType.name,
                deliveryStatus = b.deliveryStatus.name,
                title = b.title,
                content = b.content,
                createdAt = b.createdAt,
                sentAt = b.sentAt,
            )
        }
    }
}
