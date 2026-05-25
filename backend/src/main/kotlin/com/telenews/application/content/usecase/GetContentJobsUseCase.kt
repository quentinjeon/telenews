package com.telenews.application.content.usecase

import com.telenews.application.content.dto.*
import com.telenews.domain.common.DomainException
import com.telenews.domain.content.*
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class GetContentJobsUseCase(
    private val jobRepository: ContentGenerationJobRepository,
    private val sourceRepository: ContentJobSourceRepository,
    private val contentRepository: GeneratedContentRepository,
) {
    @Transactional(readOnly = true)
    fun getJobs(
        page: Int,
        size: Int,
    ): List<ContentJobResponse> {
        val jobs = jobRepository.findAllActive(page, size)
        return jobs.map { job ->
            val sources = sourceRepository.findByJobId(job.id!!)
            val content = contentRepository.findByJobId(job.id)
            ContentJobResponse.from(job, sources, content)
        }
    }

    @Transactional(readOnly = true)
    fun getJobById(jobId: Long): ContentJobResponse {
        val job =
            jobRepository.findById(jobId)
                ?: throw DomainException.ContentJobNotFound(jobId)
        val sources = sourceRepository.findByJobId(jobId)
        val content = contentRepository.findByJobId(jobId)
        return ContentJobResponse.from(job, sources, content)
    }

    @Transactional(readOnly = true)
    fun getJobStatus(jobId: Long): ContentJobStatusResponse {
        val job =
            jobRepository.findById(jobId)
                ?: throw DomainException.ContentJobNotFound(jobId)
        return ContentJobStatusResponse.from(job)
    }
}
