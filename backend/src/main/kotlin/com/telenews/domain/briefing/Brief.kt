package com.telenews.domain.briefing

import java.time.Instant
import java.time.LocalDate

/**
 * Brief — wedge 의 최종 산출물. 사용자에게 발송되는 1통의 5줄 메시지.
 *
 * 저장: `daily_briefings` 테이블 (V17 + V46 확장).
 *
 * Lifecycle:
 *   DRAFT (LLM 호출 전) → REVIEW_PENDING (LLM + 안전필터 통과) →
 *     APPROVED (운영자 검수 통과) → SENT (Telegram 발송 성공) → (is_read 사용자 측)
 *     APPROVED → FAILED (Telegram 발송 실패)
 *     REVIEW_PENDING → REJECTED (운영자 반려)
 *
 * PRD: Docs/prd/20260525-why-moved-wedge-v2-prd.md §10 Brief Object v2
 *      Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D6
 */
data class Brief(
    val id: Long? = null,
    val userId: Long,
    val briefingDate: LocalDate,
    val briefingType: BriefingType,
    val title: String,
    val content: String,
    val stockSummariesJson: String,
    val deliveryStatus: DeliveryStatus,
    val sentViaJson: String? = null,
    val sentAt: Instant? = null,
    val sourceTriggerJson: String? = null,
    val shareToken: String? = null,
    val isRead: Boolean = false,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant? = null,
) {
    fun markApproved(): Brief = copy(deliveryStatus = DeliveryStatus.APPROVED)
    fun markRejected(): Brief = copy(deliveryStatus = DeliveryStatus.REJECTED)
    fun markSent(via: String, at: Instant = Instant.now()): Brief = copy(
        deliveryStatus = DeliveryStatus.SENT,
        sentViaJson = """["$via"]""",
        sentAt = at,
    )
    fun markFailed(): Brief = copy(deliveryStatus = DeliveryStatus.FAILED)
}

enum class BriefingType {
    /** Why Moved? — 트리거 발동 시 즉시 발송 (T1~T5). */
    WHY_MOVED,

    /** F1 Silent Move — wow PRD §6. */
    SILENT_MOVE,

    /** F2 Morning Signal — 08:30 KST daily digest. */
    MORNING_SIGNAL,

    /** F3 — 일요일 21:00 weekly thesis. */
    WEEKLY_THESIS,

    /** F4 Diary daily — 15:30 KST. */
    DAILY_DIARY,

    /** F4 Weekly recap — 일요일 21:00. */
    WEEKLY_RECAP,

    /** F4 Yearly Wrapped — 12/31 23:00. */
    YEARLY_WRAPPED,
}

enum class DeliveryStatus {
    DRAFT,
    REVIEW_PENDING,
    APPROVED,
    REJECTED,
    SENT,
    FAILED,
}
