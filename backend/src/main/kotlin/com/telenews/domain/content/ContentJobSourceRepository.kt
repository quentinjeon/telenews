package com.telenews.domain.content

interface ContentJobSourceRepository {
    fun saveAll(sources: List<ContentJobSource>): List<ContentJobSource>

    fun findByJobId(jobId: Long): List<ContentJobSource>

    fun deleteByJobId(jobId: Long)
}
