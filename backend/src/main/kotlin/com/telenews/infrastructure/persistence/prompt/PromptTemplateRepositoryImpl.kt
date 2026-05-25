package com.telenews.infrastructure.persistence.prompt

import com.telenews.domain.prompt.PromptDryRunLog
import com.telenews.domain.prompt.PromptTemplate
import com.telenews.domain.prompt.PromptTemplateKey
import com.telenews.domain.prompt.PromptTemplateRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.ZoneId

@Repository
class PromptTemplateRepositoryImpl(
    private val jpaRepository: PromptTemplateJpaRepository,
    private val dryRunLogJpaRepository: PromptDryRunLogJpaRepository,
) : PromptTemplateRepository {
    override fun findActiveByKey(key: PromptTemplateKey): PromptTemplate? =
        jpaRepository.findByTemplateKeyAndIsActiveTrue(key.name)?.toDomain()

    override fun findAllActive(): List<PromptTemplate> = jpaRepository.findAllByIsActiveTrue().map { it.toDomain() }

    override fun findVersionsByKey(key: PromptTemplateKey): List<PromptTemplate> =
        jpaRepository.findByTemplateKeyOrderByVersionDesc(key.name).map { it.toDomain() }

    override fun findByKeyAndVersion(
        key: PromptTemplateKey,
        version: Int,
    ): PromptTemplate? = jpaRepository.findByTemplateKeyAndVersion(key.name, version)?.toDomain()

    override fun findMaxVersionByKey(key: PromptTemplateKey): Int = jpaRepository.findMaxVersionByKey(key.name)

    @Transactional
    override fun deactivateAllByKey(key: PromptTemplateKey) {
        jpaRepository.deactivateAllByKey(key.name)
    }

    @Transactional
    override fun activateVersion(
        key: PromptTemplateKey,
        version: Int,
    ) {
        jpaRepository.activateVersion(key.name, version)
    }

    override fun save(template: PromptTemplate): PromptTemplate {
        val entity =
            PromptTemplateEntity(
                templateKey = template.templateKey.name,
                layer = template.layer.name,
                outputFormat = template.outputFormat,
                systemPrompt = template.systemPrompt,
                userTemplate = template.userTemplate,
                version = template.version,
                isActive = template.isActive,
                changeReason = template.changeReason,
                createdBy = template.createdBy,
            )
        return jpaRepository.save(entity).toDomain()
    }

    override fun saveDryRunLog(log: PromptDryRunLog): PromptDryRunLog {
        val entity =
            PromptDryRunLogEntity(
                templateId = log.templateId,
                templateKey = log.templateKey.name,
                inputSummary = log.inputSummary,
                outputResult = log.outputResult,
                isSuccess = log.isSuccess,
                errorMessage = log.errorMessage,
                durationMs = log.durationMs,
                promptTokens = log.promptTokens,
                completionTokens = log.completionTokens,
                createdBy = log.createdBy,
            )
        return dryRunLogJpaRepository.save(entity).toDomain()
    }

    override fun findDryRunLogsByKey(
        key: PromptTemplateKey,
        page: Int,
        size: Int,
    ): List<PromptDryRunLog> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        return dryRunLogJpaRepository
            .findByTemplateKeyOrderByCreatedAtDesc(key.name)
            .drop(page * size)
            .take(size)
            .map { it.toDomain() }
    }

    override fun countTodayDryRunsByUser(createdBy: String): Long {
        val todayStart =
            LocalDate
                .now(ZoneId.of("Asia/Seoul"))
                .atStartOfDay(ZoneId.of("Asia/Seoul"))
                .toInstant()
        return dryRunLogJpaRepository.countByCreatedByAndCreatedAtAfter(createdBy, todayStart)
    }
}
