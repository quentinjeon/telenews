package com.telenews.domain.content

import com.telenews.domain.common.DomainException
import java.time.Instant

/**
 * 도메인 엔티티: AI가 생성한 최종 콘텐츠
 * - Layer 2(포맷 생성) 결과물
 * - DRAFT → APPROVED/REJECTED → PUBLISHED 상태 머신
 */
data class GeneratedContent(
    val id: Long? = null,
    val jobId: Long,
    val outputFormat: OutputFormat,
    val contentBody: String,
    val contentMeta: Map<String, Any>? = null,
    val qualityScore: Double? = null,
    val status: ContentStatus = ContentStatus.DRAFT,
    val approvedBy: Long? = null,
    val approvedAt: Instant? = null,
    val rejectionReason: String? = null,
    val editedBody: String? = null,
    val isEdited: Boolean = false,
    val deletedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    fun isDeleted(): Boolean = deletedAt != null

    /** 관리자가 승인한 최종 콘텐츠 본문 (편집본 우선) */
    fun effectiveBody(): String = editedBody?.takeIf { isEdited } ?: contentBody

    fun approve(approverId: Long): GeneratedContent {
        if (!status.canApprove()) {
            throw DomainException.ContentInvalidTransition(id ?: 0, status.name, ContentStatus.APPROVED.name)
        }
        return copy(
            status = ContentStatus.APPROVED,
            approvedBy = approverId,
            approvedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
    }

    fun reject(reason: String): GeneratedContent {
        if (!status.canReject()) {
            throw DomainException.ContentInvalidTransition(id ?: 0, status.name, ContentStatus.REJECTED.name)
        }
        return copy(
            status = ContentStatus.REJECTED,
            rejectionReason = reason,
            updatedAt = Instant.now(),
        )
    }

    fun edit(newBody: String): GeneratedContent {
        if (!status.canEdit()) {
            throw DomainException.ContentInvalidTransition(id ?: 0, status.name, "EDITED")
        }
        return copy(
            editedBody = newBody,
            isEdited = true,
            updatedAt = Instant.now(),
        )
    }

    fun publish(): GeneratedContent {
        if (!status.canPublish()) {
            throw DomainException.ContentInvalidTransition(id ?: 0, status.name, ContentStatus.PUBLISHED.name)
        }
        return copy(
            status = ContentStatus.PUBLISHED,
            updatedAt = Instant.now(),
        )
    }

    fun softDelete(): GeneratedContent =
        copy(
            deletedAt = Instant.now(),
            updatedAt = Instant.now(),
        )

    companion object {
        fun create(
            jobId: Long,
            outputFormat: OutputFormat,
            contentBody: String,
            contentMeta: Map<String, Any>? = null,
            qualityScore: Double? = null,
        ): GeneratedContent =
            GeneratedContent(
                jobId = jobId,
                outputFormat = outputFormat,
                contentBody = contentBody,
                contentMeta = contentMeta,
                qualityScore = qualityScore?.coerceIn(0.0, 1.0),
            )
    }
}
