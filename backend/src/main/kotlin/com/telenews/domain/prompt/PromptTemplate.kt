package com.telenews.domain.prompt

import java.time.Instant

data class PromptTemplate(
    val id: Long,
    val templateKey: PromptTemplateKey,
    val layer: PromptLayer,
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
    val systemPromptPreview: String
        get() = if (systemPrompt.length > 100) systemPrompt.take(100) + "..." else systemPrompt
}
