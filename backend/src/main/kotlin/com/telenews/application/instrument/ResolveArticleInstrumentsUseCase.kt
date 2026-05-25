package com.telenews.application.instrument

import com.telenews.application.instrument.service.InstrumentValidator
import com.telenews.application.instrument.service.PersistArticleInstrumentsService
import com.telenews.application.instrument.service.ValidatedStockTag
import com.telenews.application.instrument.service.ValidationResult
import com.telenews.application.scraper.port.StockTagResult
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.channel.SourceType
import com.telenews.domain.instrument.InstrumentResolutionLog
import com.telenews.domain.instrument.InstrumentResolutionLogRepository
import com.telenews.domain.instrument.MatchMethod
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

/**
 * 기사별 Instrument Resolution 라우터.
 * - PRD §7.2 / §14.2
 * - 현 슬라이스(Lane B)는 NEWS_OUTLET만 처리. Lane A/C/D는 후속 슬라이스.
 *
 * 트랜잭션: 호출자 트랜잭션 흡수 (자체 @Transactional 미부착).
 */
@Service
class ResolveArticleInstrumentsUseCase(
    private val articleRepository: ArticleRepository,
    private val instrumentValidator: InstrumentValidator,
    private val persistService: PersistArticleInstrumentsService,
    private val resolutionLogRepository: InstrumentResolutionLogRepository,
    private val aggregateClusterInstrumentsUseCase: AggregateClusterInstrumentsUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun execute(
        articleId: Long,
        aiStockTags: List<StockTagResult>,
    ): ResolutionResult {
        val article =
            articleRepository.findById(articleId)
                ?: return ResolutionResult.NotFound

        return when (article.sourceType) {
            SourceType.NEWS_OUTLET -> resolveLane(article, aiStockTags, NEWS_SOURCE_PENALTY, LANE_NEWS)
            SourceType.TELEGRAM -> resolveLane(article, aiStockTags, TELEGRAM_SOURCE_PENALTY, LANE_TELEGRAM)
            else -> ResolutionResult.Skipped("Unsupported source: ${article.sourceType}")
        }
    }

    private fun resolveLane(
        article: Article,
        aiStockTags: List<StockTagResult>,
        sourcePenalty: Double,
        laneName: String,
    ): ResolutionResult {
        if (aiStockTags.isEmpty()) {
            return ResolutionResult.Skipped("AI stockTags empty")
        }
        val articleId = article.id ?: return ResolutionResult.NotFound
        val base = MatchMethod.AI_EXTRACT.maxConfidence

        var skippedCount = 0
        val validated =
            aiStockTags.mapNotNull { tag ->
                try {
                    when (val v = instrumentValidator.validate(tag.stockCode, tag.stockName)) {
                        is ValidationResult.Resolved -> {
                            val confidence =
                                (base * v.validationMultiplier * sourcePenalty)
                                    .coerceIn(0.0, MatchMethod.AI_EXTRACT.maxConfidence)
                            ValidatedStockTag(
                                stockId = v.stock.id!!,
                                relevance = tag.relevanceScore.coerceIn(0.0, 1.0),
                                confidence = confidence,
                                matchMethod = MatchMethod.AI_EXTRACT,
                            )
                        }
                        is ValidationResult.Skipped -> {
                            skippedCount++
                            logOutcome(articleId, tag.stockCode, OUTCOME_SKIPPED, v.reason, laneName)
                            null
                        }
                    }
                } catch (e: Exception) {
                    skippedCount++
                    log.error(
                        "Lane {} 종목 검증 예외 [articleId={}, code={}]: {}",
                        laneName,
                        articleId,
                        tag.stockCode,
                        e.message,
                        e,
                    )
                    logOutcome(articleId, tag.stockCode, OUTCOME_FAILED, e.message ?: "unknown", laneName)
                    null
                }
            }

        val saved = persistService.saveAll(articleId, validated)
        log.debug(
            "Lane {} 처리 완료 [articleId={}]: 입력={}, 저장={}, 스킵={}",
            laneName,
            articleId,
            aiStockTags.size,
            saved.size,
            skippedCount,
        )

        // Lane D — 이 article이 클러스터에 속한다면 cluster aggregation 재계산
        val clusterId = article.clusterId
        if (clusterId != null && saved.isNotEmpty()) {
            try {
                aggregateClusterInstrumentsUseCase.aggregate(clusterId)
            } catch (e: Exception) {
                log.error(
                    "Lane D 클러스터 집계 실패 [articleId={}, clusterId={}]: {}",
                    articleId,
                    clusterId,
                    e.message,
                    e,
                )
            }
        }

        return ResolutionResult.Success(saved = saved.size, skipped = skippedCount)
    }

    private fun logOutcome(
        articleId: Long,
        stockCode: String?,
        outcome: String,
        message: String,
        laneName: String,
    ) {
        try {
            resolutionLogRepository.save(
                InstrumentResolutionLog(
                    articleId = articleId,
                    stockCode = stockCode,
                    lane = laneName,
                    outcome = outcome,
                    matchMethod = MatchMethod.AI_EXTRACT.name,
                    message = message,
                ),
            )
        } catch (e: Exception) {
            log.warn("instrument_resolution_logs 기록 실패: {}", e.message)
        }
    }

    companion object {
        private const val LANE_NEWS = "NEWS"
        private const val LANE_TELEGRAM = "TELEGRAM"
        private const val OUTCOME_SKIPPED = "SKIPPED"
        private const val OUTCOME_FAILED = "FAILED"
        private const val NEWS_SOURCE_PENALTY = 1.0
        private const val TELEGRAM_SOURCE_PENALTY = 0.75
    }
}

sealed class ResolutionResult {
    data class Success(
        val saved: Int,
        val skipped: Int,
    ) : ResolutionResult()

    data class Skipped(
        val reason: String,
    ) : ResolutionResult()

    object NotFound : ResolutionResult()
}
