package com.telenews.domain.content

interface GeneratedContentRepository {
    fun save(content: GeneratedContent): GeneratedContent

    fun findById(id: Long): GeneratedContent?

    fun findByJobId(jobId: Long): GeneratedContent?

    fun findAllActive(
        page: Int,
        size: Int,
        statusFilter: ContentStatus? = null,
    ): List<GeneratedContent>

    fun countAllActive(statusFilter: ContentStatus? = null): Long
}
