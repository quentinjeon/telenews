package com.telenews.application.content.usecase

import com.telenews.application.content.dto.*
import com.telenews.application.content.port.ContentGeneratorPort
import com.telenews.application.content.port.ContentRefinerPort
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.article.ContentType
import com.telenews.domain.common.DomainException
import com.telenews.domain.content.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
class CreateContentJobUseCase(
    private val jobRepository: ContentGenerationJobRepository,
    private val sourceRepository: ContentJobSourceRepository,
    private val contentRepository: GeneratedContentRepository,
    private val articleRepository: ArticleRepository,
    private val refinerPort: ContentRefinerPort,
    private val generatorPort: ContentGeneratorPort,
) {
    private val logger = LoggerFactory.getLogger(this::class.java)
    private val scope = CoroutineScope(Dispatchers.IO)

    @Transactional
    fun createManualJob(request: CreateManualContentJobRequest, createdBy: Long): ContentJobCreatedResponse {
        validateSourceCount(request.articleIds.size)

        val outputFormat = OutputFormat.fromString(request.outputFormat)
        val job = jobRepository.save(
            ContentGenerationJob.createManual(
                title = request.title,
                outputFormat = outputFormat,
                createdBy = createdBy,
            )
        )

        val sources = buildSourcesFromArticleIds(job.id!!, request.articleIds)
        sourceRepository.saveAll(sources)

        scope.launch { executeJobAsync(job.id) }

        return ContentJobCreatedResponse(
            jobId = job.id,
            status = job.status.name,
            pollingUrl = "/api/v1/admin/content-jobs/${job.id}/status",
        )
    }

    @Transactional
    fun createLatestNJob(request: CreateLatestNContentJobRequest, createdBy: Long): ContentJobCreatedResponse {
        validateFilterN(request.filterN)

        val outputFormat = OutputFormat.fromString(request.outputFormat)
        val job = jobRepository.save(
            ContentGenerationJob.createLatestN(
                title = request.title,
                outputFormat = outputFormat,
                filterContentType = request.filterContentType,
                filterCategory = request.filterCategory,
                filterMinScore = request.filterMinScore,
                filterHoursAgo = request.filterHoursAgo,
                filterN = request.filterN,
                createdBy = createdBy,
            )
        )

        val articles = fetchLatestArticles(request)
        if (articles.isEmpty()) throw DomainException.ContentSourcesEmpty()

        val sources = articles.mapIndexed { index, article ->
            ContentJobSource(
                jobId = job.id!!,
                articleId = article.id!!,
                articleTitle = article.title,
                articleSummary = article.summary,
                articleContentType = article.contentType.name,
                articleCategory = article.category.name,
                articleImportance = article.importanceScore,
                articleSentiment = article.sentiment.name,
                articlePublishedAt = article.publishedAt,
                priorityRank = index + 1,
            )
        }
        sourceRepository.saveAll(sources)

        scope.launch { executeJobAsync(job.id!!) }

        return ContentJobCreatedResponse(
            jobId = job.id!!,
            status = job.status.name,
            pollingUrl = "/api/v1/admin/content-jobs/${job.id}/status",
        )
    }

    /**
     * 콘텐츠 생성 비동기 파이프라인
     *
     * [Step 1 — Prompt Layer 1: 정제]
     *   ContentJobSource(articles 스냅샷) → OpenAiContentRefinerAdapter(REFINE_COMMON 프롬프트)
     *   → RefinedContext(core_message, key_points, market_impact 등) 생성
     *   ※ Layer 0(SUMMARIZE_*) 결과인 articles.summary가 ContentJobSource.articleSummary로
     *     복사된 것을 입력으로 사용 → Layer 0 → Layer 1의 간접 연결
     *
     * [Step 2 — Prompt Layer 2: 포맷 생성]
     *   RefinedContext → OpenAiContentGeneratorAdapter(GENERATE_{FORMAT} 프롬프트)
     *   → GeneratedContentResult(contentBody, contentMeta) 생성
     *   → generated_contents 테이블 저장 (status: DRAFT)
     *
     * [발행 — Prompt 미사용]
     *   ApproveContentUseCase: DRAFT → APPROVED (status 변경만, AI 호출 없음)
     */
    private suspend fun executeJobAsync(jobId: Long) {
        try {
            val job = jobRepository.findById(jobId) ?: return
            val sources = sourceRepository.findByJobId(jobId)

            // Layer 1: 정제 (N개 기사 → 핵심 인사이트 JSON)
            val refining = jobRepository.save(job.startRefining())
            val refinedContext = refinerPort.refine(sources)

            // Layer 2: 포맷 생성 (인사이트 → 트위터/블로그 등)
            val generating = jobRepository.save(refining.startGenerating(refinedContext.toMap()))
            val result = generatorPort.generate(refinedContext, generating.outputFormat)

            val content = GeneratedContent.create(
                jobId = jobId,
                outputFormat = generating.outputFormat,
                contentBody = result.contentBody,
                contentMeta = result.contentMeta,
                qualityScore = result.qualityScore,
            )
            contentRepository.save(content)
            jobRepository.save(generating.complete())

            if (result.warnings.isNotEmpty()) {
                logger.warn("콘텐츠 생성 경고 (jobId={}): {}", jobId, result.warnings)
            }
        } catch (e: Exception) {
            logger.error("콘텐츠 생성 실패 (jobId={}): {}", jobId, e.message, e)
            try {
                val job = jobRepository.findById(jobId) ?: return
                val failed = job.fail(e.message ?: "알 수 없는 오류")
                if (failed.retryCount < ContentGenerationJob.MAX_RETRY_COUNT) {
                    val retryJob = failed.retry()
                    jobRepository.save(retryJob)
                    executeJobAsync(jobId)
                } else {
                    jobRepository.save(failed)
                }
            } catch (retryEx: Exception) {
                logger.error("콘텐츠 생성 재시도 실패 (jobId={})", jobId, retryEx)
            }
        }
    }

    private fun buildSourcesFromArticleIds(jobId: Long, articleIds: List<Long>): List<ContentJobSource> =
        articleIds.mapIndexed { index, articleId ->
            val article = articleRepository.findById(articleId)
                ?: throw DomainException.ArticleNotFound(articleId)
            ContentJobSource(
                jobId = jobId,
                articleId = articleId,
                articleTitle = article.title,
                articleSummary = article.summary,
                articleContentType = article.contentType.name,
                articleCategory = article.category.name,
                articleImportance = article.importanceScore,
                articleSentiment = article.sentiment.name,
                articlePublishedAt = article.publishedAt,
                priorityRank = index + 1,
            )
        }

    private fun fetchLatestArticles(request: CreateLatestNContentJobRequest) =
        articleRepository.findForContentGeneration(
            contentType = request.filterContentType?.let { ContentType.fromString(it) },
            category = request.filterCategory?.let { ArticleCategory.fromString(it) },
            minImportanceScore = request.filterMinScore,
            hoursAgo = request.filterHoursAgo,
            limit = request.filterN,
        )

    private fun validateSourceCount(count: Int) {
        if (count < ContentGenerationJob.MIN_SOURCES) throw DomainException.ContentSourcesEmpty()
        if (count > ContentGenerationJob.MAX_SOURCES) throw DomainException.ContentSourcesTooMany(ContentGenerationJob.MAX_SOURCES)
    }

    private fun validateFilterN(n: Int) {
        if (n < ContentGenerationJob.MIN_SOURCES) throw DomainException.ContentSourcesEmpty()
        if (n > ContentGenerationJob.MAX_SOURCES) throw DomainException.ContentSourcesTooMany(ContentGenerationJob.MAX_SOURCES)
    }
}
