package com.telenews.application.prompt.usecase

import com.telenews.application.prompt.dto.PromptVersionCreatedResponse
import com.telenews.domain.common.DomainException
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.domain.prompt.PromptTemplateRepository
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ActivatePromptVersionUseCase(
    private val promptTemplateRepository: PromptTemplateRepository,
    private val promptTemplateLoader: PromptTemplateLoader,
) {
    @Transactional
    fun activate(
        key: String,
        version: Int,
    ): PromptVersionCreatedResponse {
        val templateKey = PromptTemplateKey.fromString(key)

        val target =
            promptTemplateRepository.findByKeyAndVersion(templateKey, version)
                ?: throw DomainException.PromptVersionNotFound(key, version)

        if (target.isActive) {
            throw DomainException.PromptKeyAlreadyActive(key, version)
        }

        promptTemplateRepository.deactivateAllByKey(templateKey)
        promptTemplateRepository.activateVersion(templateKey, version)
        promptTemplateLoader.invalidate(templateKey)

        return PromptVersionCreatedResponse(
            templateKey = key,
            newVersion = version,
            isActive = true,
            message = "v$version 이 활성화되었습니다.",
        )
    }
}
