package com.telenews.domain.prompt

import java.time.Instant

data class PromptDryRunLog(
    val id: Long? = null,
    val templateId: Long,
    val templateKey: PromptTemplateKey,
    val inputSummary: String?,
    val outputResult: String?,
    val isSuccess: Boolean,
    val errorMessage: String?,
    val durationMs: Int?,
    val promptTokens: Int?,
    val completionTokens: Int?,
    val createdBy: String,
    val createdAt: Instant = Instant.now(),
)
