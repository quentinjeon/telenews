package com.telenews.application.prompt.usecase

import com.telenews.application.prompt.dto.PromptRollbackResponse
import com.telenews.domain.common.DomainException
import com.telenews.domain.prompt.PromptTemplate
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.domain.prompt.PromptTemplateRepository
import com.telenews.infrastructure.ai.prompt.PromptTemplateLoader
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

@Service
class RollbackPromptVersionUseCase(
    private val promptTemplateRepository: PromptTemplateRepository,
    private val promptTemplateLoader: PromptTemplateLoader,
) {
    @Transactional
    fun rollback(
        key: String,
        targetVersion: Int,
        rolledBackBy: String,
    ): PromptRollbackResponse {
        val templateKey = PromptTemplateKey.fromString(key)

        val currentActive =
            promptTemplateRepository.findActiveByKey(templateKey)
                ?: throw DomainException.PromptTemplateNotFound(key)

        val targetTemplate =
            promptTemplateRepository.findByKeyAndVersion(templateKey, targetVersion)
                ?: throw DomainException.PromptVersionNotFound(key, targetVersion)

        val newVersion = promptTemplateRepository.findMaxVersionByKey(templateKey) + 1

        // 롤백 = 이전 버전 내용을 새 버전으로 복사 (이력 보존)
        val rollbackTemplate =
            PromptTemplate(
                id = 0L,
                templateKey = templateKey,
                layer = targetTemplate.layer,
                outputFormat = targetTemplate.outputFormat,
                systemPrompt = targetTemplate.systemPrompt,
                userTemplate = targetTemplate.userTemplate,
                version = newVersion,
                isActive = false,
                changeReason = "v${currentActive.version} → v$newVersion (v$targetVersion 내용으로 롤백). 실행자: $rolledBackBy",
                createdBy = rolledBackBy,
                createdAt = Instant.now(),
                updatedAt = Instant.now(),
            )

        promptTemplateRepository.save(rollbackTemplate)
        promptTemplateRepository.deactivateAllByKey(templateKey)
        promptTemplateRepository.activateVersion(templateKey, newVersion)
        promptTemplateLoader.invalidate(templateKey)

        return PromptRollbackResponse(
            templateKey = key,
            rolledBackFromVersion = currentActive.version,
            newVersion = newVersion,
            message = "v${currentActive.version} → v$newVersion (v$targetVersion 내용으로 롤백). 현재 활성 버전: v$newVersion",
        )
    }
}
