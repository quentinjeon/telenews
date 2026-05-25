package com.telenews.application.prompt.usecase

import com.telenews.application.prompt.dto.DryRunLogResponse
import com.telenews.application.prompt.dto.PromptTemplateDetailResponse
import com.telenews.application.prompt.dto.PromptTemplateSummaryResponse
import com.telenews.domain.common.DomainException
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.domain.prompt.PromptTemplateRepository
import org.springframework.stereotype.Service

@Service
class GetPromptTemplatesUseCase(
    private val promptTemplateRepository: PromptTemplateRepository,
) {
    fun getAllActive(): List<PromptTemplateSummaryResponse> =
        promptTemplateRepository
            .findAllActive()
            .map { PromptTemplateSummaryResponse.from(it) }
            .sortedBy { it.layer }

    fun getActiveByKey(key: String): PromptTemplateDetailResponse {
        val templateKey = PromptTemplateKey.fromString(key)
        val template =
            promptTemplateRepository.findActiveByKey(templateKey)
                ?: throw DomainException.PromptTemplateNotFound(key)
        return PromptTemplateDetailResponse.from(template)
    }

    fun getVersionsByKey(key: String): List<PromptTemplateDetailResponse> {
        val templateKey = PromptTemplateKey.fromString(key)
        return promptTemplateRepository
            .findVersionsByKey(templateKey)
            .map { PromptTemplateDetailResponse.from(it) }
    }

    fun getVersionDetail(
        key: String,
        version: Int,
    ): PromptTemplateDetailResponse {
        val templateKey = PromptTemplateKey.fromString(key)
        val template =
            promptTemplateRepository.findByKeyAndVersion(templateKey, version)
                ?: throw DomainException.PromptVersionNotFound(key, version)
        return PromptTemplateDetailResponse.from(template)
    }

    fun getDryRunLogs(
        key: String,
        page: Int,
        size: Int,
    ): List<DryRunLogResponse> {
        val templateKey = PromptTemplateKey.fromString(key)
        return promptTemplateRepository
            .findDryRunLogsByKey(templateKey, page, size)
            .map { DryRunLogResponse.from(it) }
    }
}
