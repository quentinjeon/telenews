package com.telenews.infrastructure.persistence.content

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

interface GeneratedContentJpaRepository : JpaRepository<GeneratedContentEntity, Long> {

    @Query("SELECT e FROM GeneratedContentEntity e WHERE e.jobId = :jobId AND e.deletedAt IS NULL ORDER BY e.createdAt DESC")
    fun findByJobId(jobId: Long): GeneratedContentEntity?

    @Query("SELECT e FROM GeneratedContentEntity e WHERE e.deletedAt IS NULL ORDER BY e.createdAt DESC")
    fun findAllActive(): List<GeneratedContentEntity>

    @Query("SELECT e FROM GeneratedContentEntity e WHERE e.status = :status AND e.deletedAt IS NULL ORDER BY e.createdAt DESC")
    fun findAllActiveByStatus(status: String): List<GeneratedContentEntity>

    @Query("SELECT COUNT(e) FROM GeneratedContentEntity e WHERE e.deletedAt IS NULL")
    fun countAllActive(): Long

    @Query("SELECT COUNT(e) FROM GeneratedContentEntity e WHERE e.status = :status AND e.deletedAt IS NULL")
    fun countAllActiveByStatus(status: String): Long
}
