package com.telenews.application.article.usecase

import com.telenews.application.instrument.ResolveArticleInstrumentsUseCase
import com.telenews.application.scraper.port.AiSummarizerPort
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.common.DomainException
import com.telenews.domain.message.RawMessage
import com.telenews.domain.message.RawMessageRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 아티클 처리 UseCase
 * - 미처리 메시지를 AI로 요약 → 아티클 생성 → 자동 발행
 */
@Service
class ProcessArticleUseCase(
    private val rawMessageRepository: RawMessageRepository,
    private val articleRepository: ArticleRepository,
    private val aiSummarizer: AiSummarizerPort,
    private val resolveArticleInstrumentsUseCase: ResolveArticleInstrumentsUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 미처리 메시지를 배치로 AI 요약 처리
     */
    @Transactional
    suspend fun processUnprocessedMessages(batchSize: Int = 10) {
        val unprocessed = rawMessageRepository.findUnprocessed(batchSize)
        log.info("미처리 메시지 ${unprocessed.size}개 발견")

        unprocessed.forEach { message ->
            try {
                processMessage(message)
            } catch (e: Exception) {
                log.error("메시지 처리 실패 [id=${message.id}]: ${e.message}", e)
            }
        }
    }

    /**
     * 단일 메시지 처리
     */
    @Transactional
    suspend fun processMessage(message: RawMessage) {
        // 이미 아티클이 존재하는지 확인
        if (articleRepository.existsByRawMessageId(message.id ?: return)) {
            log.debug("이미 처리된 메시지 [id=${message.id}], 건너뜀")
            return
        }

        // 요약 가능한 메시지인지 확인
        if (!message.isSummarizable()) {
            log.debug("메시지가 너무 짧아 요약 불가 [id=${message.id}]")
            rawMessageRepository.save(message.markProcessed())
            return
        }

        // 1. AI 요약 요청 — content_type별 프롬프트 분기
        val contentType = com.telenews.domain.article.ContentType.NEWS // 텔레그램 메시지는 뉴스
        val result =
            try {
                aiSummarizer.summarize(message.content, contentType)
            } catch (e: Exception) {
                throw DomainException.SummarizationFailed(e.message ?: "unknown error")
            }

        // 2. 초안 아티클 생성
        val draft =
            Article.createDraft(
                rawMessageId = message.id!!,
                channelId = message.channelId,
                originalContent = message.content,
            )

        // 3. 요약 결과 적용
        val summarized =
            draft.applySummary(
                title = result.title,
                summary = result.summary,
                keywords = result.keywords,
                category = result.category,
                importanceScore = result.importanceScore,
                sentiment = result.sentiment,
            )

        // 4. 자동 발행 (요약 완료 → 바로 발행)
        val published = summarized.publish()
        val saved = articleRepository.save(published)

        // 5. Lane C — TELEGRAM instrument resolution (best-effort)
        val savedId = saved.id
        if (savedId != null) {
            try {
                resolveArticleInstrumentsUseCase.execute(savedId, result.stockTags)
            } catch (e: Exception) {
                log.error("Lane C instrument resolution 실패 [id={}]: {}", savedId, e.message, e)
            }
        }

        // 6. 원본 메시지를 '처리 완료'로 변경
        rawMessageRepository.save(message.markProcessed())

        log.info("아티클 생성 완료: title=\"${published.title}\", category=${published.category}")
    }
}
