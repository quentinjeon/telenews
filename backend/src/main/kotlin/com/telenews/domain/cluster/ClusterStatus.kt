package com.telenews.domain.cluster

/**
 * 클러스터 상태
 *
 * 플로우:
 *   PENDING_REVIEW → AUTO_PUBLISHED (임계 조건 충족)
 *   PENDING_REVIEW → PUBLISHED (관리자 수동 발행)
 *   PENDING_REVIEW → REJECTED (관리자 반려)
 *   PENDING_REVIEW → ARCHIVED (12시간 신규 멤버 없음)
 *   PUBLISHED/AUTO_PUBLISHED → ARCHIVED (보관)
 */
enum class ClusterStatus(val displayName: String) {
    PENDING_REVIEW("검토 대기"),
    AUTO_PUBLISHED("자동 발행"),
    PUBLISHED("발행"),
    REJECTED("반려"),
    ARCHIVED("보관"),
    ;

    fun isPublished(): Boolean = this == PUBLISHED || this == AUTO_PUBLISHED
    fun isFinal(): Boolean = this == REJECTED || this == ARCHIVED
    fun canPublish(): Boolean = this == PENDING_REVIEW
    fun canReject(): Boolean = this == PENDING_REVIEW

    companion object {
        fun fromString(value: String): ClusterStatus =
            entries.find { it.name.equals(value, ignoreCase = true) } ?: PENDING_REVIEW
    }
}
