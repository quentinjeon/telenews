package com.telenews.domain.prompt

interface PromptTemplateRepository {
    fun findActiveByKey(key: PromptTemplateKey): PromptTemplate?

    fun findAllActive(): List<PromptTemplate>

    fun findVersionsByKey(key: PromptTemplateKey): List<PromptTemplate>

    fun findByKeyAndVersion(
        key: PromptTemplateKey,
        version: Int,
    ): PromptTemplate?

    fun findMaxVersionByKey(key: PromptTemplateKey): Int

    fun deactivateAllByKey(key: PromptTemplateKey)

    fun activateVersion(
        key: PromptTemplateKey,
        version: Int,
    )

    fun save(template: PromptTemplate): PromptTemplate

    fun saveDryRunLog(log: PromptDryRunLog): PromptDryRunLog

    fun findDryRunLogsByKey(
        key: PromptTemplateKey,
        page: Int,
        size: Int,
    ): List<PromptDryRunLog>

    fun countTodayDryRunsByUser(createdBy: String): Long
}
