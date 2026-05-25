package com.telenews.infrastructure.persistence.prompt

import com.telenews.domain.prompt.PromptDryRunLog
import com.telenews.domain.prompt.PromptLayer
import com.telenews.domain.prompt.PromptTemplate
import com.telenews.domain.prompt.PromptTemplateKey
import jakarta.persistence.*
import org.hibernate.annotations.CreationTimestamp
import org.hibernate.annotations.UpdateTimestamp
import java.time.Instant

@Entity
@Table(
    name = "prompt_templates",
    indexes = [
        Index(name = "idx_pt_key", columnList = "template_key"),
        Index(name = "idx_pt_key_active", columnList = "template_key, is_active"),
    ],
)
class PromptTemplateEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "template_key", nullable = false, length = 50)
    var templateKey: String,
    @Column(name = "layer", nullable = false, length = 10)
    var layer: String,
    @Column(name = "output_format", length = 30)
    var outputFormat: String? = null,
    @Column(name = "system_prompt", nullable = false, columnDefinition = "LONGTEXT")
    var systemPrompt: String,
    @Column(name = "user_template", columnDefinition = "TEXT")
    var userTemplate: String? = null,
    @Column(name = "version", nullable = false)
    var version: Int = 1,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = false,
    @Column(name = "change_reason", length = 500)
    var changeReason: String? = null,
    @Column(name = "created_by", nullable = false, length = 100)
    var createdBy: String,
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain() =
        PromptTemplate(
            id = id!!,
            templateKey = PromptTemplateKey.fromString(templateKey),
            layer = PromptLayer.valueOf(layer),
            outputFormat = outputFormat,
            systemPrompt = systemPrompt,
            userTemplate = userTemplate,
            version = version,
            isActive = isActive,
            changeReason = changeReason,
            createdBy = createdBy,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
}

@Entity
@Table(
    name = "prompt_dry_run_logs",
    indexes = [
        Index(name = "idx_pdrl_template_id", columnList = "template_id"),
        Index(name = "idx_pdrl_created_by_date", columnList = "created_by, created_at"),
    ],
)
class PromptDryRunLogEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "template_id", nullable = false)
    val templateId: Long,
    @Column(name = "template_key", nullable = false, length = 50)
    val templateKey: String,
    @Column(name = "input_summary", columnDefinition = "TEXT")
    val inputSummary: String? = null,
    @Column(name = "output_result", columnDefinition = "LONGTEXT")
    val outputResult: String? = null,
    @Column(name = "is_success", nullable = false)
    val isSuccess: Boolean = false,
    @Column(name = "error_message", columnDefinition = "TEXT")
    val errorMessage: String? = null,
    @Column(name = "duration_ms")
    val durationMs: Int? = null,
    @Column(name = "prompt_tokens")
    val promptTokens: Int? = null,
    @Column(name = "completion_tokens")
    val completionTokens: Int? = null,
    @Column(name = "created_by", nullable = false, length = 100)
    val createdBy: String,
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain() =
        PromptDryRunLog(
            id = id,
            templateId = templateId,
            templateKey = PromptTemplateKey.fromString(templateKey),
            inputSummary = inputSummary,
            outputResult = outputResult,
            isSuccess = isSuccess,
            errorMessage = errorMessage,
            durationMs = durationMs,
            promptTokens = promptTokens,
            completionTokens = completionTokens,
            createdBy = createdBy,
            createdAt = createdAt,
        )
}
