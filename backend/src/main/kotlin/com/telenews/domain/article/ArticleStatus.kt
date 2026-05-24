package com.telenews.domain.article

/**
 * 아티클 상태 열거형 — 8단계 큐레이션 워크플로우
 *
 * 플로우:
 *   DRAFT → SUMMARIZED → REVIEW_PENDING → IN_REVIEW → PUBLISHED
 *                                            ↘ REJECTED
 *                                            ↘ ON_HOLD
 *   SUMMARIZED → AUTO_PUBLISHED (공시 HIGH / 리서치 자동 발행)
 *   PUBLISHED / AUTO_PUBLISHED → ARCHIVED
 */
enum class ArticleStatus {
    DRAFT,              // 초안 (AI 처리 전)
    SUMMARIZED,         // AI 요약 완료
    REVIEW_PENDING,     // 검토 대기
    IN_REVIEW,          // 검토 중
    PUBLISHED,          // 수동 발행됨 (뉴스)
    AUTO_PUBLISHED,     // 자동 발행됨 (공시 HIGH / 리서치)
    REJECTED,           // 반려됨
    ON_HOLD,            // 보류
    ARCHIVED,           // 보관됨
    ;

    fun isPublished(): Boolean = this == PUBLISHED || this == AUTO_PUBLISHED
    fun canPublish(): Boolean =
        this == DRAFT || this == SUMMARIZED || this == REVIEW_PENDING || this == IN_REVIEW || this == ON_HOLD
    fun canAutoPublish(): Boolean =
        this == DRAFT || this == SUMMARIZED || this == REVIEW_PENDING || this == IN_REVIEW || this == ON_HOLD
    fun canReview(): Boolean = this == DRAFT || this == SUMMARIZED || this == REVIEW_PENDING || this == ON_HOLD
    fun canReject(): Boolean = this == DRAFT || this == SUMMARIZED || this == IN_REVIEW || this == REVIEW_PENDING
    fun canHold(): Boolean = this == DRAFT || this == SUMMARIZED || this == IN_REVIEW || this == REVIEW_PENDING
    fun needsCuration(): Boolean = this == DRAFT || this == SUMMARIZED || this == REVIEW_PENDING || this == IN_REVIEW
}
