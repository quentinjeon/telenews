package com.telenews.domain.content

import com.telenews.domain.common.DomainException
import java.time.Instant

/**
 * 도메인 엔티티: AI 콘텐츠 생성 작업 마스터
 * - 소스 선택 → 정제(Layer 1) → 생성(Layer 2) 전체 파이프라인 관리
 * - 순수 Kotlin, 외부 의존성 없음
 */
data class ContentGenerationJob(
    val id: Long? = null,
    val title: String,
    val outputFormat: OutputFormat,
    val selectionMode: SelectionMode,
    val filterContentType: String? = null,
    val filterCategory: String? = null,
    val filterMinScore: Double? = 0.5,
    val filterHoursAgo: Int? = 24,
    val filterN: Int? = 5,
    val status: ContentJobStatus = ContentJobStatus.PENDING,
    val refinedContext: Map<String, Any>? = null,
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val createdBy: Long,
    val deletedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    fun isDeleted(): Boolean = deletedAt != null

    fun startRefining(): ContentGenerationJob {
        if (status != ContentJobStatus.PENDING) {
            throw DomainException.ContentJobInvalidTransition(id ?: 0, status.name, ContentJobStatus.REFINING.name)
        }
        return copy(status = ContentJobStatus.REFINING, updatedAt = Instant.now())
    }

    fun startGenerating(refinedContext: Map<String, Any>): ContentGenerationJob {
        if (status != ContentJobStatus.REFINING) {
            throw DomainException.ContentJobInvalidTransition(id ?: 0, status.name, ContentJobStatus.GENERATING.name)
        }
        return copy(
            status = ContentJobStatus.GENERATING,
            refinedContext = refinedContext,
            updatedAt = Instant.now(),
        )
    }

    fun complete(): ContentGenerationJob {
        if (status != ContentJobStatus.GENERATING) {
            throw DomainException.ContentJobInvalidTransition(id ?: 0, status.name, ContentJobStatus.COMPLETED.name)
        }
        return copy(status = ContentJobStatus.COMPLETED, updatedAt = Instant.now())
    }

    fun fail(errorMessage: String): ContentGenerationJob =
        copy(
            status = ContentJobStatus.FAILED,
            errorMessage = errorMessage,
            retryCount = retryCount + 1,
            updatedAt = Instant.now(),
        )

    fun retry(): ContentGenerationJob {
        if (retryCount >= MAX_RETRY_COUNT) {
            throw DomainException.ContentJobRetryExceeded(id ?: 0, retryCount)
        }
        if (!status.canRetry()) {
            throw DomainException.ContentJobInvalidTransition(id ?: 0, status.name, ContentJobStatus.PENDING.name)
        }
        return copy(
            status = ContentJobStatus.PENDING,
            errorMessage = null,
            updatedAt = Instant.now(),
        )
    }

    fun softDelete(): ContentGenerationJob =
        copy(
            deletedAt = Instant.now(),
            updatedAt = Instant.now(),
        )

    companion object {
        const val MAX_RETRY_COUNT = 2
        const val MAX_SOURCES = 20
        const val MIN_SOURCES = 1

        fun createManual(
            title: String,
            outputFormat: OutputFormat,
            createdBy: Long,
        ): ContentGenerationJob =
            ContentGenerationJob(
                title = title,
                outputFormat = outputFormat,
                selectionMode = SelectionMode.MANUAL,
                createdBy = createdBy,
            )

        fun createLatestN(
            title: String,
            outputFormat: OutputFormat,
            filterContentType: String? = null,
            filterCategory: String? = null,
            filterMinScore: Double = 0.5,
            filterHoursAgo: Int = 24,
            filterN: Int = 5,
            createdBy: Long,
        ): ContentGenerationJob =
            ContentGenerationJob(
                title = title,
                outputFormat = outputFormat,
                selectionMode = SelectionMode.LATEST_N,
                filterContentType = filterContentType,
                filterCategory = filterCategory,
                filterMinScore = filterMinScore,
                filterHoursAgo = filterHoursAgo,
                filterN = filterN.coerceIn(MIN_SOURCES, MAX_SOURCES),
                createdBy = createdBy,
            )
    }
}
