package com.telenews.application.prompt.usecase

import com.telenews.application.prompt.dto.PromptVersionCreatedResponse
import com.telenews.application.prompt.dto.UpdatePromptTemplateRequest
import com.telenews.domain.common.DomainException
import com.telenews.domain.prompt.PromptTemplate
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.domain.prompt.PromptTemplateRepository
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UpdatePromptTemplateUseCase(
    private val promptTemplateRepository: PromptTemplateRepository,
    private val promptTemplateLoader: PromptTemplateLoader,
) {
    @Transactional
    fun update(
        key: String,
        request: UpdatePromptTemplateRequest,
        updatedBy: String,
    ): PromptVersionCreatedResponse {
        val templateKey = PromptTemplateKey.fromString(key)
        val activeTemplate =
            promptTemplateRepository.findActiveByKey(templateKey)
                ?: throw DomainException.PromptTemplateNotFound(key)

        val newVersion = promptTemplateRepository.findMaxVersionByKey(templateKey) + 1

        val newTemplate =
            PromptTemplate(
                id = 0L,
                templateKey = templateKey,
                layer = activeTemplate.layer,
                outputFormat = activeTemplate.outputFormat,
                systemPrompt = request.systemPrompt,
                userTemplate = request.userTemplate,
                version = newVersion,
                isActive = false,
                changeReason = request.changeReason,
                createdBy = updatedBy,
                createdAt = java.time.Instant.now(),
                updatedAt = java.time.Instant.now(),
            )

        val saved = promptTemplateRepository.save(newTemplate)

        if (request.activateImmediately) {
            promptTemplateRepository.deactivateAllByKey(templateKey)
            promptTemplateRepository.activateVersion(templateKey, newVersion)
            promptTemplateLoader.invalidate(templateKey)
        }

        return PromptVersionCreatedResponse(
            templateKey = key,
            newVersion = newVersion,
            isActive = request.activateImmediately,
            message = "새 버전(v$newVersion)이 생성${if (request.activateImmediately) "되고 활성화" else ""}되었습니다.",
        )
    }
}
