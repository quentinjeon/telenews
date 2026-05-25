package com.telenews.domain.content

interface ContentGenerationJobRepository {
    fun save(job: ContentGenerationJob): ContentGenerationJob

    fun findById(id: Long): ContentGenerationJob?

    fun findAllActive(
        page: Int,
        size: Int,
    ): List<ContentGenerationJob>

    fun countAllActive(): Long

    fun findRunningJobs(): List<ContentGenerationJob>

    fun existsRunningJob(): Boolean
}
