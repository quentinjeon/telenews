package com.telenews.infrastructure.persistence.prompt

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface PromptTemplateJpaRepository : JpaRepository<PromptTemplateEntity, Long> {
    fun findByTemplateKeyAndIsActiveTrue(templateKey: String): PromptTemplateEntity?

    fun findAllByIsActiveTrue(): List<PromptTemplateEntity>

    fun findByTemplateKeyOrderByVersionDesc(templateKey: String): List<PromptTemplateEntity>

    fun findByTemplateKeyAndVersion(
        templateKey: String,
        version: Int,
    ): PromptTemplateEntity?

    @Query("SELECT COALESCE(MAX(p.version), 0) FROM PromptTemplateEntity p WHERE p.templateKey = :key")
    fun findMaxVersionByKey(
        @Param("key") key: String,
    ): Int

    @Modifying
    @Query("UPDATE PromptTemplateEntity p SET p.isActive = false WHERE p.templateKey = :key")
    fun deactivateAllByKey(
        @Param("key") key: String,
    )

    @Modifying
    @Query("UPDATE PromptTemplateEntity p SET p.isActive = true WHERE p.templateKey = :key AND p.version = :version")
    fun activateVersion(
        @Param("key") key: String,
        @Param("version") version: Int,
    )
}

interface PromptDryRunLogJpaRepository : JpaRepository<PromptDryRunLogEntity, Long> {
    fun findByTemplateKeyOrderByCreatedAtDesc(templateKey: String): List<PromptDryRunLogEntity>

    @Query("SELECT COUNT(p) FROM PromptDryRunLogEntity p WHERE p.createdBy = :createdBy AND p.createdAt >= :since")
    fun countByCreatedByAndCreatedAtAfter(
        @Param("createdBy") createdBy: String,
        @Param("since") since: Instant,
    ): Long
}
