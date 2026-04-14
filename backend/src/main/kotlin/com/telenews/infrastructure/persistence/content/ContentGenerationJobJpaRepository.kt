package com.telenews.infrastructure.persistence.content

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface ContentGenerationJobJpaRepository : JpaRepository<ContentGenerationJobEntity, Long> {

    @Query("SELECT e FROM ContentGenerationJobEntity e WHERE e.deletedAt IS NULL ORDER BY e.createdAt DESC")
    fun findAllActive(): List<ContentGenerationJobEntity>

    @Query("SELECT COUNT(e) FROM ContentGenerationJobEntity e WHERE e.deletedAt IS NULL")
    fun countAllActive(): Long

    @Query("SELECT e FROM ContentGenerationJobEntity e WHERE e.status IN ('REFINING', 'GENERATING') AND e.deletedAt IS NULL")
    fun findRunningJobs(): List<ContentGenerationJobEntity>

    @Query("SELECT COUNT(e) > 0 FROM ContentGenerationJobEntity e WHERE e.status IN ('REFINING', 'GENERATING') AND e.deletedAt IS NULL")
    fun existsRunningJob(): Boolean
}
