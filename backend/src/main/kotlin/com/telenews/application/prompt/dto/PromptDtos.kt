package com.telenews.application.prompt.dto

import com.telenews.domain.prompt.PromptDryRunLog
import com.telenews.domain.prompt.PromptTemplate
import java.time.Instant

// ─── Response ───────────────────────────────────────────────

data class PromptTemplateSummaryResponse(
    val templateKey: String,
    val layer: String,
    val outputFormat: String?,
    val activeVersion: Int,
    val systemPromptPreview: String,
    val lastModifiedAt: Instant,
    val lastModifiedBy: String,
) {
    companion object {
        fun from(template: PromptTemplate) =
            PromptTemplateSummaryResponse(
                templateKey = template.templateKey.name,
                layer = template.layer.name,
                outputFormat = template.outputFormat,
                activeVersion = template.version,
                systemPromptPreview = template.systemPromptPreview,
                lastModifiedAt = template.updatedAt,
                lastModifiedBy = template.createdBy,
            )
    }
}

data class PromptTemplateDetailResponse(
    val id: Long,
    val templateKey: String,
    val layer: String,
    val outputFormat: String?,
    val systemPrompt: String,
    val userTemplate: String?,
    val version: Int,
    val isActive: Boolean,
    val changeReason: String?,
    val createdBy: String,
    val createdAt: Instant,
    val updatedAt: Instant,
) {
    companion object {
        fun from(template: PromptTemplate) =
            PromptTemplateDetailResponse(
                id = template.id,
                templateKey = template.templateKey.name,
                layer = template.layer.name,
                outputFormat = template.outputFormat,
                systemPrompt = template.systemPrompt,
                userTemplate = template.userTemplate,
                version = template.version,
                isActive = template.isActive,
                changeReason = template.changeReason,
                createdBy = template.createdBy,
                updatedAt = template.updatedAt,
                createdAt = template.createdAt,
            )
    }
}

data class PromptVersionCreatedResponse(
    val templateKey: String,
    val newVersion: Int,
    val isActive: Boolean,
    val message: String,
)

data class PromptRollbackResponse(
    val templateKey: String,
    val rolledBackFromVersion: Int,
    val newVersion: Int,
    val message: String,
)

data class DryRunResponse(
    val dryRunLogId: Long,
    val templateKey: String,
    val isSuccess: Boolean,
    val outputResult: String?,
    val durationMs: Int?,
    val promptTokens: Int?,
    val completionTokens: Int?,
    val errorMessage: String?,
)

data class DryRunLogResponse(
    val id: Long,
    val templateKey: String,
    val inputSummary: String?,
    val outputResult: String?,
    val isSuccess: Boolean,
    val errorMessage: String?,
    val durationMs: Int?,
    val promptTokens: Int?,
    val completionTokens: Int?,
    val createdBy: String,
    val createdAt: Instant,
) {
    companion object {
        fun from(log: PromptDryRunLog) =
            DryRunLogResponse(
                id = log.id!!,
                templateKey = log.templateKey.name,
                inputSummary = log.inputSummary,
                outputResult = log.outputResult,
                isSuccess = log.isSuccess,
                errorMessage = log.errorMessage,
                durationMs = log.durationMs,
                promptTokens = log.promptTokens,
                completionTokens = log.completionTokens,
                createdBy = log.createdBy,
                createdAt = log.createdAt,
            )
    }
}

// ─── Request ────────────────────────────────────────────────

data class UpdatePromptTemplateRequest(
    val systemPrompt: String,
    val userTemplate: String? = null,
    val changeReason: String?,
    val activateImmediately: Boolean = true,
)

data class DryRunRequest(
    val promptOverride: String? = null,
    val testArticleIds: List<Long>? = null,
    val refinedContextOverride: Map<String, Any>? = null,
)
