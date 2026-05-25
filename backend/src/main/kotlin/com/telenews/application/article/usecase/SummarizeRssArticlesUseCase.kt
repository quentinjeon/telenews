package com.telenews.application.article.usecase

import com.telenews.application.article.service.ArticleInputPreprocessor
import com.telenews.application.instrument.ResolveArticleInstrumentsUseCase
import com.telenews.application.policy.AiUsageGuard
import com.telenews.application.scraper.port.AiSummarizerPort
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.channel.ChannelLicensePolicy
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.channel.SourceType
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * RSS 기사 AI 요약 UseCase
 *
 * 처리 흐름:
 *   DRAFT (NEWS_OUTLET) → AI 요약 → SUMMARIZED → REVIEW_PENDING
 *
 * - 2분 주기 배치로 실행 (ScrapingScheduler)
 * - 한 번에 최대 [batchSize]건 처리
 * - AI 실패 시 DRAFT 유지 → 다음 배치에서 재처리
 * - 영문 기사도 한국어 요약으로 변환 (프롬프트 지시)
 */
@Service
class SummarizeRssArticlesUseCase(
    private val articleRepository: ArticleRepository,
    private val aiSummarizer: AiSummarizerPort,
    private val resolveArticleInstrumentsUseCase: ResolveArticleInstrumentsUseCase,
    private val channelRepository: ChannelRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * DRAFT 상태의 RSS 기사를 배치로 AI 요약 처리
     *
     * @param batchSize 한 번에 처리할 최대 기사 수
     * @return 처리 결과 요약
     */
    @Transactional
    suspend fun processDraftRssArticles(batchSize: Int = 20): BatchResult {
        val drafts =
            articleRepository.findDraftsBySourceType(
                sourceType = SourceType.NEWS_OUTLET,
                limit = batchSize,
            )

        if (drafts.isEmpty()) {
            log.debug("RSS DRAFT 기사 없음, 요약 스킵")
            return BatchResult(total = 0, succeeded = 0, failed = 0)
        }

        log.info("RSS AI 요약 배치 시작: {}건", drafts.size)

        var succeeded = 0
        var failed = 0

        for (article in drafts) {
            try {
                summarizeArticle(article)
                succeeded++
            } catch (e: Exception) {
                log.error("RSS 기사 요약 실패 [id={}]: {}", article.id, e.message)
                failed++
            }
        }

        log.info("RSS AI 요약 배치 완료: 성공={}건, 실패={}건", succeeded, failed)
        return BatchResult(total = drafts.size, succeeded = succeeded, failed = failed)
    }

    private suspend fun summarizeArticle(article: Article) {
        val articleId = article.id ?: return

        val channel = channelRepository.findById(article.channelId)
        val policy = channel?.licensePolicy ?: ChannelLicensePolicy.DEFAULT

        val guard = AiUsageGuard.evaluate(article, policy, AiUsageGuard.AiUsageKind.SUMMARY)
        AiUsageGuard.logDecision(article, channel, guard, AiUsageGuard.AiUsageKind.SUMMARY)
        if (guard.decision == AiUsageGuard.Decision.DENY) {
            log.info("저작권 정책으로 LLM 요약 차단 [id={}, channel={}]", articleId, channel?.name)
            return
        }

        val inputText =
            ArticleInputPreprocessor.preprocess(
                title = "",
                originalContent = guard.inputText,
                maxChars = MAX_INPUT_CHARS,
            )
        if (inputText.isBlank()) {
            log.warn("AI 입력 텍스트 없음, 기사 스킵 [id={}]", articleId)
            return
        }

        val result = aiSummarizer.summarize(inputText, ContentType.NEWS)

        val summarized =
            article
                .applySummary(
                    title = result.title.takeIf { it.isNotBlank() } ?: article.title,
                    summary = result.summary,
                    keywords = result.keywords,
                    category = result.category,
                    importanceScore = result.importanceScore,
                    sentiment = result.sentiment,
                ).submitForReview()

        articleRepository.save(summarized)

        try {
            val irResult = resolveArticleInstrumentsUseCase.execute(articleId, result.stockTags)
            log.debug("Lane B IR 결과 [id={}]: {}", articleId, irResult)
        } catch (e: Exception) {
            log.error("Lane B instrument resolution 실패 [id={}]: {}", articleId, e.message, e)
        }

        log.debug(
            "RSS 기사 요약 완료 [id={}]: 제목=\"{}\", 중요도={}, 감성={}",
            articleId,
            summarized.title.take(40),
            "%.2f".format(summarized.importanceScore),
            summarized.sentiment,
        )
    }

    companion object {
        private const val MAX_INPUT_CHARS = 4_000
    }
}

data class BatchResult(
    val total: Int,
    val succeeded: Int,
    val failed: Int,
)
