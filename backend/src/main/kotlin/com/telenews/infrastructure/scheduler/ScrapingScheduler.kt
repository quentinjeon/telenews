package com.telenews.infrastructure.scheduler

import com.telenews.application.article.usecase.ProcessArticleUseCase
import com.telenews.application.article.usecase.SummarizeRssArticlesUseCase
import com.telenews.application.classification.usecase.EmbedCategoryAnchorsUseCase
import com.telenews.application.classification.usecase.HybridClassifyArticleUseCase
import com.telenews.application.cluster.usecase.ApplyClusterPublishRulesUseCase
import com.telenews.application.cluster.usecase.AssignArticleToClusterUseCase
import com.telenews.application.cluster.usecase.ExcludeStaleUnclusteredArticlesUseCase
import com.telenews.application.cluster.usecase.GenerateClusterHookUseCase
import com.telenews.application.cluster.usecase.RecomputeClusterIntradayImpactUseCase
import com.telenews.application.cluster.usecase.RecomputeClusterSignalsUseCase
import com.telenews.application.cluster.usecase.RecomputeClusterTrendingScoreUseCase
import com.telenews.application.disclosure.usecase.DartCollectionJobService
import com.telenews.application.embedding.usecase.GenerateEmbeddingUseCase
import com.telenews.application.feed.usecase.AutoPublishUseCase
import com.telenews.application.insight.usecase.TrackSignalAccuracyUseCase
import com.telenews.application.instrument.AggregateClusterInstrumentsUseCase
import com.telenews.application.scraper.usecase.RssCollectionJobService
import com.telenews.application.scraper.usecase.ScrapeChannelsUseCase
import com.telenews.application.stock.usecase.AggregateNewsDensityUseCase
import com.telenews.application.stock.usecase.CollectStockPricesUseCase
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.cluster.ArticleClusterRepository
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * 스크래핑 + AI 처리 + RSS 수집 + DART 공시 수집 + 주가 수집 + 자동 발행 스케줄러
 * - 주기적으로 텔레그램 채널을 스크래핑하고, 미처리 메시지를 AI로 요약
 * - 주기적으로 RSS 피드에서 새 기사를 수집
 * - 주기적으로 DART 전자공시를 수집
 * - 장 마감 후(18:30) 주가 데이터를 Yahoo Finance에서 수집
 * - 5분마다 SUMMARIZED RSS 기사를 AUTO_PUBLISHED로 자동 발행
 */
@Component
class ScrapingScheduler(
    private val scrapeChannelsUseCase: ScrapeChannelsUseCase,
    private val processArticleUseCase: ProcessArticleUseCase,
    private val summarizeRssArticlesUseCase: SummarizeRssArticlesUseCase,
    private val rssCollectionJobService: RssCollectionJobService,
    private val dartCollectionJobService: DartCollectionJobService,
    private val aggregateNewsDensityUseCase: AggregateNewsDensityUseCase,
    private val collectStockPricesUseCase: CollectStockPricesUseCase,
    private val autoPublishUseCase: AutoPublishUseCase,
    private val generateEmbeddingUseCase: GenerateEmbeddingUseCase,
    private val assignArticleToClusterUseCase: AssignArticleToClusterUseCase,
    private val excludeStaleUnclusteredArticlesUseCase: ExcludeStaleUnclusteredArticlesUseCase,
    private val applyClusterPublishRulesUseCase: ApplyClusterPublishRulesUseCase,
    private val recomputeClusterTrendingScoreUseCase: RecomputeClusterTrendingScoreUseCase,
    private val embedCategoryAnchorsUseCase: EmbedCategoryAnchorsUseCase,
    private val hybridClassifyArticleUseCase: HybridClassifyArticleUseCase,
    private val trackSignalAccuracyUseCase: TrackSignalAccuracyUseCase,
    private val articleRepository: ArticleRepository,
    private val articleClusterRepository: ArticleClusterRepository,
    private val disclosureDetailRepository: DisclosureDetailRepository,
    private val aggregateClusterInstrumentsUseCase: AggregateClusterInstrumentsUseCase,
    private val generateClusterHookUseCase: GenerateClusterHookUseCase,
    private val recomputeClusterSignalsUseCase: RecomputeClusterSignalsUseCase,
    private val recomputeClusterIntradayImpactUseCase: RecomputeClusterIntradayImpactUseCase,
    @Value("\${signal.accuracy-tracking.enabled:true}") private val signalAccuracyTrackingEnabled: Boolean,
    @Value("\${clustering.embedding.batch-size:200}") private val embeddingBatchSize: Int,
    @Value("\${clustering.cluster.batch-size:50}") private val clusteringBatchSize: Int,
    @Value("\${clustering.stale-cleanup.enabled:true}") private val staleCleanupEnabled: Boolean,
    @Value("\${classification.hybrid.batch-size:300}") private val hybridBatchSize: Int,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 5분마다 텔레그램 채널 스크래핑 실행
     */
    @Scheduled(fixedDelayString = "\${scraping.interval-ms:300000}", initialDelay = 10000)
    fun scheduleScraping() {
        log.info("===== 텔레그램 스크래핑 스케줄러 실행 =====")
        runBlocking {
            try {
                scrapeChannelsUseCase.scrapeAllActiveChannels()
            } catch (e: Exception) {
                log.error("텔레그램 스크래핑 스케줄러 에러: ${e.message}", e)
            }
        }
    }

    /**
     * 10분마다 RSS 피드 수집 실행 (Job 서비스를 통해 비동기 실행)
     * - 자동 수집은 needsScraping() 필터 적용 (각 소스별 scrapeIntervalSeconds 기준)
     */
    @Scheduled(fixedDelayString = "\${rss.collection.interval-ms:600000}", initialDelay = 20000)
    fun scheduleRssCollection() {
        log.info("===== RSS 피드 수집 스케줄러 실행 =====")
        try {
            val jobId = rssCollectionJobService.startCollection()
            if (jobId != null) {
                log.info("RSS 수집 스케줄러: Job 시작 — $jobId")
            } else {
                log.info("RSS 수집 스케줄러: 이미 수집 중이므로 스킵")
            }
        } catch (e: Exception) {
            log.error("RSS 수집 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 2분마다 AI 처리 실행 (텔레그램 메시지 → 아티클)
     */
    @Scheduled(fixedDelayString = "\${processing.interval-ms:120000}", initialDelay = 30000)
    fun scheduleProcessing() {
        log.info("===== AI 처리 스케줄러 실행 (텔레그램) =====")
        runBlocking {
            try {
                // Ollama 네이티브(Metal GPU): 한 건당 25~40s. 2분 사이클 안에 안전한 batchSize=3
                processArticleUseCase.processUnprocessedMessages(batchSize = 3)
            } catch (e: Exception) {
                log.error("AI 처리 스케줄러 에러: ${e.message}", e)
            }
        }
    }

    /**
     * 2분마다 RSS 기사 AI 요약 실행 (RSS DRAFT → SUMMARIZED → REVIEW_PENDING)
     * - 영문 기사 한국어 요약 포함
     * - 한 번에 최대 20건 처리
     */
    @Scheduled(fixedDelayString = "\${rss.summarize.interval-ms:120000}", initialDelay = 45000)
    fun scheduleRssSummarization() {
        log.info("===== RSS AI 요약 스케줄러 실행 =====")
        runBlocking {
            try {
                // Ollama 네이티브(Metal GPU): 한 건당 25~40s (600 토큰 응답).
                // 2분 사이클 안에 안전한 batchSize=4. 잔여는 다음 사이클에서 계속 처리.
                val result = summarizeRssArticlesUseCase.processDraftRssArticles(batchSize = 4)
                if (result.total > 0) {
                    log.info("RSS AI 요약 완료: 총={}건, 성공={}건, 실패={}건", result.total, result.succeeded, result.failed)
                }
            } catch (e: Exception) {
                log.error("RSS AI 요약 스케줄러 에러: ${e.message}", e)
            }
        }
    }

    /**
     * 10분마다 DART 전자공시 수집 실행 (Job 서비스를 통해 비동기 실행)
     * - DART API Key가 설정되어 있을 때만 동작
     */
    @Scheduled(fixedDelayString = "\${dart.collection.interval-ms:600000}", initialDelay = 40000)
    fun scheduleDartCollection() {
        log.info("===== DART 공시 수집 스케줄러 실행 =====")
        try {
            val jobId = dartCollectionJobService.startCollection()
            if (jobId != null) {
                log.info("DART 수집 스케줄러: Job 시작 — $jobId")
            } else {
                log.info("DART 수집 스케줄러: 이미 수집 중이므로 스킵")
            }
        } catch (e: Exception) {
            log.error("DART 수집 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 30분마다 뉴스 밀도 집계 실행
     * - 종목별·날짜별 뉴스/공시/리서치 건수를 stock_news_daily_summary에 캐시
     * - 캔들 차트 마커 표시를 위한 사전 집계 데이터
     */
    @Scheduled(fixedDelayString = "\${news-density.aggregation.interval-ms:1800000}", initialDelay = 60000)
    fun scheduleNewsDensityAggregation() {
        log.info("===== 뉴스 밀도 집계 스케줄러 실행 =====")
        try {
            val result = aggregateNewsDensityUseCase.aggregateAll(daysBack = 7)
            log.info(
                "뉴스 밀도 집계 완료: 종목={}개, 생성={}, 업데이트={}",
                result.stockCount,
                result.created,
                result.updated,
            )
        } catch (e: Exception) {
            log.error("뉴스 밀도 집계 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 5분마다 RSS 뉴스 자동 발행 (SUMMARIZED → AUTO_PUBLISHED)
     * - AI 요약 완료된 RSS NEWS_OUTLET 기사를 자동으로 발행
     * - RSS AI 요약 스케줄러(scheduleRssSummarization) 이후 동작 보장을 위해 initialDelay 조정
     */
    @Scheduled(fixedDelayString = "\${feed.auto-publish.interval-ms:300000}", initialDelay = 90000)
    fun scheduleAutoPublish() {
        log.info("===== 뉴스 자동 발행 스케줄러 실행 =====")
        try {
            val result = autoPublishUseCase.execute()
            if (result.published > 0) {
                log.info("자동 발행 완료: 발행={}건, 스킵={}건, 실패={}건", result.published, result.skipped, result.failed)
            }
        } catch (e: Exception) {
            log.error("자동 발행 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 1분마다 신규 SUMMARIZED 기사 임베딩 생성 (Phase 4.8)
     * - batchSize 200 (Metal GPU 가속 적용 후 50k PENDING 백로그 빠르게 해소)
     * - 환경변수 `clustering.embedding.batch-size` 로 운영 중 조정 가능
     */
    @Scheduled(fixedDelayString = "\${clustering.embedding.interval-ms:60000}", initialDelay = 60000)
    fun scheduleEmbeddingGeneration() {
        log.info("===== 임베딩 생성 스케줄러 실행 =====")
        try {
            val batchSize = embeddingBatchSize
            val result = generateEmbeddingUseCase.processPendingEmbeddings(batchSize)
            if (result.total > 0) {
                log.info(
                    "임베딩 생성 완료: 총={}, 성공={}, 실패={} (batchSize={})",
                    result.total,
                    result.succeeded,
                    result.failed,
                    batchSize,
                )
            }
        } catch (e: Exception) {
            log.error("임베딩 생성 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 2분마다 신규 임베딩 완료 기사를 클러스터에 할당 (Phase 4.8)
     */
    @Scheduled(fixedDelayString = "\${clustering.cluster.interval-ms:120000}", initialDelay = 75000)
    fun scheduleArticleClustering() {
        log.info("===== 클러스터링 스케줄러 실행 =====")
        try {
            val result = assignArticleToClusterUseCase.assignBatch(clusteringBatchSize)
            if (result.total > 0) {
                log.info(
                    "클러스터링 완료: 총={}, 흡수={}, 신규={}, 스킵={}",
                    result.total,
                    result.absorbed,
                    result.createdNew,
                    result.skipped,
                )
            }
        } catch (e: Exception) {
            log.error("클러스터링 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 6시간마다(기본) 클러스터링 후보 윈도우 밖 미할당 NEWS → embedding_status=SKIPPED
     * - 부팅 2분 후 1회 실행 후 interval 반복
     */
    @Scheduled(
        fixedDelayString = "\${clustering.stale-cleanup.interval-ms:21600000}",
        initialDelay = 120000,
    )
    fun scheduleStaleUnclusteredCleanup() {
        if (!staleCleanupEnabled) return
        log.info("===== 오래된 미클러스터 기사 정리 스케줄러 실행 =====")
        try {
            val result = excludeStaleUnclusteredArticlesUseCase.execute()
            if (result.excluded > 0) {
                log.info("오래된 미클러스터 기사 정리: {}건 SKIPPED", result.excluded)
            }
        } catch (e: Exception) {
            log.error("미클러스터 기사 정리 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 5분마다 트렌딩 점수 재계산 (시간 감쇠 반영) — Phase 4.8
     */
    @Scheduled(fixedDelayString = "\${clustering.trending.interval-ms:300000}", initialDelay = 90000)
    fun scheduleRecomputeTrendingScore() {
        try {
            val result = recomputeClusterTrendingScoreUseCase.execute(lookbackHours = 48L, batchSize = 1000)
            if (result.totalUpdated > 0) {
                log.info("트렌딩 점수 재계산: 스캔={}, 업데이트={}", result.totalScanned, result.totalUpdated)
            }
        } catch (e: Exception) {
            log.error("트렌딩 점수 재계산 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 5분마다 활성 클러스터의 instrument 집계 재계산 (Lane D)
     * - 최근 24시간 내 활성 클러스터를 contentType별로 순회
     * - 각 클러스터의 article_stock_tags를 aggregate → cluster_instrument_links UPSERT
     */
    @Scheduled(fixedDelayString = "\${cluster.instrument.aggregation.interval-ms:300000}", initialDelay = 120000)
    fun scheduleClusterInstrumentAggregation() {
        val since = Instant.now().minus(24, ChronoUnit.HOURS)
        var total = 0
        var failed = 0
        listOf(ContentType.NEWS, ContentType.DISCLOSURE, ContentType.RESEARCH).forEach { ct ->
            val clusters = articleClusterRepository.findActiveClusters(ct, since)
            clusters.forEach { cluster ->
                val cid = cluster.id ?: return@forEach
                try {
                    aggregateClusterInstrumentsUseCase.aggregate(cid)
                    total++
                } catch (e: Exception) {
                    failed++
                    log.error("Lane D 배치 집계 실패 [clusterId={}]: {}", cid, e.message, e)
                }
            }
        }
        if (total > 0 || failed > 0) {
            log.info("Lane D 배치 집계: 성공={}건, 실패={}건", total, failed)
        }
    }

    /**
     * 5분마다 클러스터 advanced_score 시그널 재계산 (Phase 2)
     * - velocity_1h/30m, avg_member_view_24h, stock_impact_score, advanced_score
     */
    @Scheduled(fixedDelayString = "\${clustering.signals.interval-ms:300000}", initialDelay = 100000)
    fun scheduleRecomputeClusterSignals() {
        try {
            val result = recomputeClusterSignalsUseCase.execute(lookbackHours = 48L, batchSize = 1000)
            if (result.updated > 0) {
                log.info("클러스터 시그널 재계산 완료: scanned={}, updated={}", result.scanned, result.updated)
            }
        } catch (e: Exception) {
            log.error("클러스터 시그널 재계산 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 5분마다 클러스터 AI 헤드라인 훅 생성 (Layer 1.5)
     * - ai_hook IS NULL + status ∈ active + memberCount ≥ 2
     * - 실패 시 1시간 백오프
     */
    @Scheduled(fixedDelayString = "\${cluster.hook.interval-ms:300000}", initialDelay = 150000)
    fun scheduleClusterHookGeneration() {
        runBlocking {
            try {
                val result = generateClusterHookUseCase.executeBatch(batchSize = 5)
                if (result.total > 0) {
                    log.info(
                        "클러스터 훅 생성: total={}, ok={}, fail={}",
                        result.total,
                        result.succeeded,
                        result.failed,
                    )
                }
            } catch (e: Exception) {
                log.error("클러스터 훅 생성 스케줄러 에러: ${e.message}", e)
            }
        }
    }

    /**
     * 10분마다 비활성 클러스터 보관 (12시간 미갱신) — Phase 4.8
     */
    @Scheduled(fixedDelayString = "PT10M", initialDelay = 180000)
    fun scheduleClusterArchive() {
        log.debug("===== 비활성 클러스터 보관 스케줄러 실행 =====")
        try {
            val archived = applyClusterPublishRulesUseCase.archiveInactiveClusters(100)
            if (archived > 0) log.info("비활성 클러스터 보관: {}건", archived)
        } catch (e: Exception) {
            log.error("클러스터 보관 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 부팅 후 30초에 한 번 — PENDING 상태 카테고리 anchor 임베딩 자동 생성 (Phase 4.9)
     * - 이후 5분마다 PENDING anchor가 생기면 자동 임베딩
     */
    @Scheduled(fixedDelayString = "PT5M", initialDelay = 30000)
    fun scheduleCategoryAnchorEmbedding() {
        try {
            val result = embedCategoryAnchorsUseCase.execute(forceAll = false)
            if (result.total > 0) {
                log.info(
                    "카테고리 anchor 임베딩 스케줄러: total={}, succeeded={}, failed={}",
                    result.total,
                    result.succeeded,
                    result.failed,
                )
            }
        } catch (e: Exception) {
            log.error("카테고리 anchor 임베딩 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 2분마다 임베딩 완료 + 미분류(또는 OTHERS) 기사를 하이브리드 분류 (Phase 4.9)
     * - 기본 batchSize 300 — 환경변수 `classification.hybrid.batch-size` 로 조정
     * - OTHERS 비율(목표 15%) 압축을 위한 백필 가속
     */
    @Scheduled(fixedDelayString = "\${classification.hybrid.interval-ms:120000}", initialDelay = 120000)
    fun scheduleHybridClassification() {
        try {
            val candidateIds = articleRepository.findPendingHybridClassificationIds(hybridBatchSize)
            if (candidateIds.isEmpty()) return
            val result = hybridClassifyArticleUseCase.classifyBatch(candidateIds)
            log.info(
                "하이브리드 분류 스케줄러: total={}, classified={}, others={}, skipped={} (batchSize={})",
                result.total,
                result.classified,
                result.lowConfidenceOrOthers,
                result.skipped,
                hybridBatchSize,
            )
        } catch (e: Exception) {
            log.error("하이브리드 분류 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 평일 19:30 KST 시그널 적중률 추적 (DEV-BE-INF-005, ADR-030)
     * - 주가 수집 스케줄(18:30) 이후 동작하여 P1 주가가 DB에 반영된 상태에서 평가
     * - 각 horizon (D1/D3/D7/D30) 별로 evaluatedOn - N일 시점의 시그널 중 미평가 건만 처리
     * - SIGNAL_ACCURACY_TRACKING_ENABLED=false 로 비활성 가능 (테스트 환경 충돌 방지)
     */
    @Scheduled(cron = "\${signal.accuracy-tracking.cron:0 30 19 * * MON-FRI}", zone = "Asia/Seoul")
    fun scheduleSignalAccuracyTracking() {
        if (!signalAccuracyTrackingEnabled) {
            log.debug("시그널 적중률 추적 비활성화됨 — SKIP")
            return
        }
        log.info("===== 시그널 적중률 추적 스케줄러 실행 =====")
        try {
            val result = trackSignalAccuracyUseCase.trackForToday()
            log.info(
                "시그널 적중률 추적 완료: evaluatedOn={}, total={}, hits={}, misses={}, neutrals={}, insufficient={}",
                result.evaluatedOn,
                result.totalSignals,
                result.totalHits,
                result.totalMisses,
                result.totalNeutrals,
                result.totalInsufficient,
            )
        } catch (e: Exception) {
            log.error("시그널 적중률 추적 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 평일 18:30 주가 수집 (장 마감 후 Yahoo Finance 일봉 데이터 수집)
     * - KOSPI/KOSDAQ: 장 마감 15:30 → 18:30에 수집
     * - stock_prices 테이블에 OHLCV 저장
     * - 이미 저장된 날짜는 자동 스킵
     */
    @Scheduled(cron = "\${stock.price.collection.cron:0 30 18 * * MON-FRI}")
    fun scheduleStockPriceCollection() {
        log.info("===== 주가 수집 스케줄러 실행 =====")
        try {
            val result = collectStockPricesUseCase.collectAll(daysBack = 30)
            log.info(
                "주가 수집 완료: 종목={}개, 저장={}건, 스킵={}건, 실패={}개",
                result.stockCount,
                result.saved,
                result.skipped,
                result.failedStocks,
            )
        } catch (e: Exception) {
            log.error("주가 수집 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 공시 클러스터 분봉 임팩트 재계산 (B1)
     * - 최근 활성 클러스터들의 분봉 데이터(캐시)를 보고 price change% / volume amplification / direction 갱신
     * - 분봉 캐시는 CollectDartDisclosuresUseCase 의 lazy-fetch hook 으로 적재됨
     * - 캐시 미스면 NULL impact 유지 (다음 사이클 재시도)
     * - 5분 주기 (장 중에는 더 자주 봐도 좋지만, 외부 API 호출은 hook 에서 처리되므로 부담 작음)
     */
    @Scheduled(fixedDelayString = "\${cluster.intraday.recompute.interval-ms:300000}", initialDelay = 90000)
    fun scheduleClusterIntradayImpactRecompute() {
        try {
            val result = recomputeClusterIntradayImpactUseCase.execute()
            if (result.updated > 0 || result.nullified > 0) {
                log.info(
                    "클러스터 분봉 임팩트 재계산: scanned={}, updated={}, no-data={}",
                    result.scanned,
                    result.updated,
                    result.nullified,
                )
            }
        } catch (e: Exception) {
            log.error("클러스터 분봉 임팩트 재계산 스케줄러 에러: ${e.message}", e)
        }
    }

    /**
     * 공시 클러스터 종목 오염 감시 (P0-4)
     * - 한 DISCLOSURE 클러스터에 stock_code 가 서로 다른 멤버 2개 이상 섞여 있으면 ERROR 로그.
     * - filterClustersBySameStock 가드(P0-1) 적용 후에도 우회 경로(기존 contaminated 잔존,
     *   룰 외 흡수 등)가 발생하는지 감시. 6시간 주기로 가볍게 확인.
     * - 검출 시 [DISCLOSURE_STOCK_CONTAMINATION] 태그로 grep 가능하게 남김.
     * - 참고: eval/2026-05-24-disclosure-clustering-improvement.md §4
     */
    @Scheduled(fixedDelayString = "\${monitoring.disclosure-contamination.interval-ms:21600000}", initialDelay = 300000)
    fun scheduleDisclosureContaminationCheck() {
        try {
            val since = Instant.now().minus(7, ChronoUnit.DAYS)
            val contaminated = disclosureDetailRepository.findContaminatedDisclosureClusters(since = since, limit = 50)
            if (contaminated.isEmpty()) {
                log.info("[DISCLOSURE_STOCK_CONTAMINATION] check OK — 오염 클러스터 없음 (since={})", since)
                return
            }
            log.error(
                "[DISCLOSURE_STOCK_CONTAMINATION] 발견={}건 (최근 7일) — 한 클러스터에 다른 종목이 섞여 있음. P0-1 가드 우회 가능성 조사 필요.",
                contaminated.size,
            )
            contaminated.forEach { c ->
                log.error(
                    "[DISCLOSURE_STOCK_CONTAMINATION] clusterId={}, distinctStocks={}, members={}, stockCodes=[{}], stockNames=[{}]",
                    c.clusterId,
                    c.distinctStockCount,
                    c.memberCount,
                    c.stockCodes,
                    c.stockNames,
                )
            }
        } catch (e: Exception) {
            log.error("[DISCLOSURE_STOCK_CONTAMINATION] 모니터링 쿼리 실패: ${e.message}", e)
        }
    }
}
