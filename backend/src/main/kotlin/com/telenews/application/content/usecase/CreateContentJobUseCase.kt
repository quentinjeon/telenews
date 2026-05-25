package com.telenews.application.content.usecase

import com.telenews.application.content.ArticleSourceExcerptSupport
import com.telenews.application.content.dto.*
import com.telenews.application.content.port.ContentGeneratorPort
import com.telenews.application.content.port.ContentRefinerPort
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.common.DomainException
import com.telenews.domain.content.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager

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

    /**
     * PRD 20260518-content-make-prompt-control-prd.md F1:
     * promptOverride 는 DB 영속화 없이 1회성 적용이므로 메모리(ConcurrentHashMap)에만 보관.
     * afterCommit 훅 → executeJobAsync 가 jobId 로 조회해서 사용한다.
     */
    private val pendingPromptOverrides = java.util.concurrent.ConcurrentHashMap<Long, String>()

    @Transactional
    fun createManualJob(
        request: CreateManualContentJobRequest,
        createdBy: Long,
    ): ContentJobCreatedResponse {
        validateSourceCount(request.articleIds.size)

        val outputFormat = OutputFormat.fromString(request.outputFormat)
        val job =
            jobRepository.save(
                ContentGenerationJob.createManual(
                    title = request.title,
                    outputFormat = outputFormat,
                    createdBy = createdBy,
                ),
            )

        val sources = buildSourcesFromArticleIds(job.id!!, request.articleIds)
        sourceRepository.saveAll(sources)

        storePromptOverride(job.id, request.promptOverride)
        scheduleAsyncExecutionAfterCommit(job.id)

        return ContentJobCreatedResponse(
            jobId = job.id,
            status = job.status.name,
            pollingUrl = "/api/v1/admin/content-jobs/${job.id}/status",
        )
    }

    @Transactional
    fun createLatestNJob(
        request: CreateLatestNContentJobRequest,
        createdBy: Long,
    ): ContentJobCreatedResponse {
        validateFilterN(request.filterN)

        val outputFormat = OutputFormat.fromString(request.outputFormat)
        val job =
            jobRepository.save(
                ContentGenerationJob.createLatestN(
                    title = request.title,
                    outputFormat = outputFormat,
                    filterContentType = request.filterContentType,
                    filterCategory = request.filterCategory,
                    filterMinScore = request.filterMinScore,
                    filterHoursAgo = request.filterHoursAgo,
                    filterN = request.filterN,
                    createdBy = createdBy,
                ),
            )

        val articles = fetchLatestArticles(request)
        if (articles.isEmpty()) throw DomainException.ContentSourcesEmpty()

        val sources =
            articles.mapIndexed { index, article ->
                ContentJobSource(
                    jobId = job.id!!,
                    articleId = article.id!!,
                    articleTitle = article.title,
                    articleSummary = article.summary,
                    articleOriginalExcerpt = ArticleSourceExcerptSupport.resolveExcerpt(article),
                    articleContentType = article.contentType.name,
                    articleCategory = article.category.name,
                    articleImportance = article.importanceScore,
                    articleSentiment = article.sentiment.name,
                    articlePublishedAt = article.publishedAt,
                    priorityRank = index + 1,
                )
            }
        sourceRepository.saveAll(sources)

        storePromptOverride(job.id!!, request.promptOverride)
        scheduleAsyncExecutionAfterCommit(job.id)

        return ContentJobCreatedResponse(
            jobId = job.id,
            status = job.status.name,
            pollingUrl = "/api/v1/admin/content-jobs/${job.id}/status",
        )
    }

    private fun storePromptOverride(
        jobId: Long,
        override: String?,
    ) {
        val trimmed = override?.trim()
        if (!trimmed.isNullOrEmpty()) {
            pendingPromptOverrides[jobId] = trimmed
            logger.info("promptOverride 저장 jobId={} length={}", jobId, trimmed.length)
        }
    }

    /**
     * 트랜잭션 커밋 이후에만 비동기 실행이 시작되도록 보장한다.
     *
     * PRD 20260518-content-make-stabilization-prd.md F1:
     *   - `@Transactional` 메서드 내에서 `scope.launch` 를 즉시 호출하면
     *     커밋 전 다른 스레드(코루틴)가 jobRepository.findById 를 호출했을 때 null 이 반환될 수 있다.
     *   - Spring `TransactionSynchronizationManager.registerSynchronization` 의 afterCommit 훅을
     *     사용해 커밋 직후에만 비동기 실행을 시작한다.
     *   - 트랜잭션 외부(테스트 등)에서 호출된 경우는 즉시 실행.
     */
    private fun scheduleAsyncExecutionAfterCommit(jobId: Long) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                object : TransactionSynchronization {
                    override fun afterCommit() {
                        logger.info("콘텐츠 생성 작업 afterCommit — 비동기 파이프라인 시작 jobId={}", jobId)
                        scope.launch { executeJobAsync(jobId) }
                    }
                },
            )
        } else {
            logger.warn("콘텐츠 생성 작업: 트랜잭션 외부 호출 감지 — 즉시 비동기 실행 jobId={}", jobId)
            scope.launch { executeJobAsync(jobId) }
        }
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
        val job = jobRepository.findById(jobId)
        if (job == null) {
            // PRD F1: 조용한 종료 방지 — 작업 자체가 없으면 ERROR 로그 후 종료
            logger.error(
                "콘텐츠 생성 비동기 실행 중단: 작업이 DB 에서 조회되지 않음 jobId={}. " +
                    "트랜잭션 커밋 누락 또는 외부 삭제 가능성.",
                jobId,
            )
            return
        }

        try {
            val sources = sourceRepository.findByJobId(jobId)
            if (sources.isEmpty()) {
                logger.error("콘텐츠 생성 비동기 실행 중단: 소스 0건 jobId={}", jobId)
                jobRepository.save(job.fail("소스 기사 조회 결과 0건"))
                return
            }

            // Layer 1: 정제 (N개 기사 → 핵심 인사이트 JSON)
            val refining = jobRepository.save(job.startRefining())
            val refinedContext = refinerPort.refine(sources)

            // Layer 2: 포맷 생성 (인사이트 → 트위터/블로그 등)
            val generating = jobRepository.save(refining.startGenerating(refinedContext.toMap()))
            val override = pendingPromptOverrides.remove(jobId)
            val result =
                generatorPort.generate(
                    refinedContext,
                    generating.outputFormat,
                    override,
                    sources,
                )

            // PRD 20260518-content-make-prompt-control-prd.md F4: 원본 URL footer 자동 첨부
            val bodyWithFooter = appendSourceUrlsFooter(result.contentBody, sources)

            val content =
                GeneratedContent.create(
                    jobId = jobId,
                    outputFormat = generating.outputFormat,
                    contentBody = bodyWithFooter,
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
            pendingPromptOverrides.remove(jobId)
            handleFailureOrRetry(jobId, e)
        }
    }

    /**
     * PRD 20260518-content-make-prompt-control-prd.md F4:
     * 생성된 콘텐츠 본문 마지막에 원본 뉴스 URL + 제목 링크를 결정론적으로 첨부한다.
     *
     * - 소스 articleId 로 articleRepository 에서 originalUrl 조회
     * - originalUrl 이 null/blank 인 행은 스킵
     * - 본문에 이미 동일 URL 이 포함되어 있으면 footer 추가 스킵 (LLM 환각으로 자체 생성한 경우)
     * - 모든 URL 이 누락된 경우 footer 생략
     */
    private fun appendSourceUrlsFooter(
        body: String,
        sources: List<ContentJobSource>,
    ): String {
        val articleIds = sources.map { it.articleId }
        val articles = articleRepository.findByIds(articleIds)
        val byId = articles.associateBy { it.id }

        val rows =
            sources
                .sortedBy { it.priorityRank }
                .mapNotNull { src ->
                    val article = byId[src.articleId] ?: return@mapNotNull null
                    val url = article.originalUrl?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    val title = src.articleTitle.trim().ifBlank { article.title.trim() }
                    // 동일 URL 이 이미 본문에 있으면 추가하지 않음
                    if (body.contains(url)) null else "• [$title]($url)"
                }.distinct()

        if (rows.isEmpty()) {
            logger.info("URL footer 생략 — 첨부 가능한 originalUrl 없음 (sources={})", sources.size)
            return body
        }

        return buildString {
            append(body.trimEnd())
            append("\n\n───\n📰 원문\n")
            append(rows.joinToString("\n"))
        }
    }

    /**
     * 실패 처리 + 재시도 분기.
     * - 재시도 가능: retry() 로 상태 초기화 후 재실행 (suspend recursion)
     * - 한계 초과: FAILED 영구 저장
     * - 영속화 실패까지 발생하면 마지막으로 한 번 더 명시적 FAILED 영속화 시도
     */
    private suspend fun handleFailureOrRetry(
        jobId: Long,
        cause: Exception,
    ) {
        try {
            val current =
                jobRepository.findById(jobId) ?: run {
                    logger.error("콘텐츠 생성 실패 후 재조회 실패 jobId={}", jobId)
                    return
                }
            val failed = current.fail(cause.message ?: "알 수 없는 오류")
            if (failed.retryCount < ContentGenerationJob.MAX_RETRY_COUNT) {
                logger.warn(
                    "콘텐츠 생성 재시도 jobId={} retryCount={}/{}",
                    jobId,
                    failed.retryCount + 1,
                    ContentGenerationJob.MAX_RETRY_COUNT,
                )
                jobRepository.save(failed.retry())
                executeJobAsync(jobId)
            } else {
                jobRepository.save(failed)
                logger.error(
                    "콘텐츠 생성 최종 실패 (재시도 한도 초과) jobId={} retryCount={}",
                    jobId,
                    failed.retryCount,
                )
            }
        } catch (retryEx: Exception) {
            logger.error("콘텐츠 생성 재시도 핸들링 실패 jobId={}: {}", jobId, retryEx.message, retryEx)
        }
    }

    private fun buildSourcesFromArticleIds(
        jobId: Long,
        articleIds: List<Long>,
    ): List<ContentJobSource> =
        articleIds.mapIndexed { index, articleId ->
            val article =
                articleRepository.findById(articleId)
                    ?: throw DomainException.ArticleNotFound(articleId)
            ContentJobSource(
                jobId = jobId,
                articleId = articleId,
                articleTitle = article.title,
                articleSummary = article.summary,
                articleOriginalExcerpt = ArticleSourceExcerptSupport.resolveExcerpt(article),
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
