package com.telenews.application.content.dto

import com.telenews.domain.content.*

// ===== Request DTOs =====

data class CreateManualContentJobRequest(
    val title: String,
    val outputFormat: String,
    val articleIds: List<Long>,
    /** 1회성 system 프롬프트 override (DB 영속화 없음). PRD 20260518-content-make-prompt-control-prd.md F1 */
    val promptOverride: String? = null,
)

data class CreateLatestNContentJobRequest(
    val title: String,
    val outputFormat: String,
    val filterContentType: String? = null,
    val filterCategory: String? = null,
    val filterMinScore: Double = 0.5,
    val filterHoursAgo: Int = 24,
    val filterN: Int = 5,
    /** 1회성 system 프롬프트 override (DB 영속화 없음). PRD 20260518-content-make-prompt-control-prd.md F1 */
    val promptOverride: String? = null,
)

data class SuggestJobTitleRequest(
    val articleIds: List<Long>? = null,
    val filterContentType: String? = null,
    val filterCategory: String? = null,
    val filterMinScore: Double = 0.5,
    val filterHoursAgo: Int = 24,
    val filterN: Int = 5,
)

data class SuggestJobTitleResponse(
    val suggestedTitle: String,
)

data class PreviewSourcesRequest(
    val filterContentType: String? = null,
    val filterCategory: String? = null,
    val filterMinScore: Double = 0.5,
    val filterHoursAgo: Int = 24,
    val filterN: Int = 5,
)

data class ApproveContentRequest(
    val contentId: Long,
    val approverId: Long,
)

data class RejectContentRequest(
    val contentId: Long,
    val reason: String,
)

data class EditContentRequest(
    val contentId: Long,
    val editedBody: String,
)

// ===== Response DTOs =====

data class ContentJobCreatedResponse(
    val jobId: Long,
    val status: String,
    val estimatedSeconds: Int = 15,
    val pollingUrl: String,
)

data class ContentJobResponse(
    val id: Long,
    val title: String,
    val outputFormat: String,
    val selectionMode: String,
    val status: String,
    val retryCount: Int,
    val errorMessage: String?,
    val sources: List<ContentJobSourceResponse>,
    val refinedContext: Map<String, Any>?,
    val generatedContent: GeneratedContentResponse?,
    val createdAt: String,
    val updatedAt: String,
) {
    companion object {
        fun from(
            job: ContentGenerationJob,
            sources: List<ContentJobSource>,
            content: GeneratedContent?,
        ): ContentJobResponse =
            ContentJobResponse(
                id = job.id!!,
                title = job.title,
                outputFormat = job.outputFormat.name,
                selectionMode = job.selectionMode.name,
                status = job.status.name,
                retryCount = job.retryCount,
                errorMessage = job.errorMessage,
                sources = sources.map { ContentJobSourceResponse.from(it) },
                refinedContext = job.refinedContext,
                generatedContent = content?.let { GeneratedContentResponse.from(it) },
                createdAt = job.createdAt.toString(),
                updatedAt = job.updatedAt.toString(),
            )
    }
}

data class ContentJobStatusResponse(
    val jobId: Long,
    val status: String,
    val retryCount: Int,
    val errorMessage: String?,
) {
    companion object {
        fun from(job: ContentGenerationJob): ContentJobStatusResponse =
            ContentJobStatusResponse(
                jobId = job.id!!,
                status = job.status.name,
                retryCount = job.retryCount,
                errorMessage = job.errorMessage,
            )
    }
}

data class ContentJobSourceResponse(
    val rank: Int,
    val articleId: Long,
    val title: String,
    val summary: String,
    val contentType: String,
    val category: String,
    val importanceScore: Double,
    val sentiment: String,
    val publishedAt: String?,
) {
    companion object {
        fun from(source: ContentJobSource): ContentJobSourceResponse =
            ContentJobSourceResponse(
                rank = source.priorityRank,
                articleId = source.articleId,
                title = source.articleTitle,
                summary = source.articleSummary,
                contentType = source.articleContentType,
                category = source.articleCategory,
                importanceScore = source.articleImportance,
                sentiment = source.articleSentiment,
                publishedAt = source.articlePublishedAt?.toString(),
            )
    }
}

data class GeneratedContentResponse(
    val id: Long,
    val jobId: Long,
    val outputFormat: String,
    val contentBody: String,
    val contentMeta: Map<String, Any>?,
    val qualityScore: Double?,
    val status: String,
    val approvedBy: Long?,
    val approvedAt: String?,
    val rejectionReason: String?,
    val editedBody: String?,
    val isEdited: Boolean,
    val createdAt: String,
) {
    companion object {
        fun from(content: GeneratedContent): GeneratedContentResponse =
            GeneratedContentResponse(
                id = content.id!!,
                jobId = content.jobId,
                outputFormat = content.outputFormat.name,
                contentBody = content.contentBody,
                contentMeta = content.contentMeta,
                qualityScore = content.qualityScore,
                status = content.status.name,
                approvedBy = content.approvedBy,
                approvedAt = content.approvedAt?.toString(),
                rejectionReason = content.rejectionReason,
                editedBody = content.editedBody,
                isEdited = content.isEdited,
                createdAt = content.createdAt.toString(),
            )
    }
}

data class PreviewSourcesResponse(
    val totalCount: Int,
    val sources: List<ContentJobSourceResponse>,
)
