package com.telenews.infrastructure.scheduler

import com.telenews.application.article.usecase.ProcessArticleUseCase
import com.telenews.application.article.usecase.SummarizeRssArticlesUseCase
import com.telenews.application.disclosure.usecase.DartCollectionJobService
import com.telenews.application.scraper.usecase.RssCollectionJobService
import com.telenews.application.scraper.usecase.ScrapeChannelsUseCase
import com.telenews.application.stock.usecase.AggregateNewsDensityUseCase
import com.telenews.application.stock.usecase.CollectStockPricesUseCase
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * 스크래핑 + AI 처리 + RSS 수집 + DART 공시 수집 + 주가 수집 스케줄러
 * - 주기적으로 텔레그램 채널을 스크래핑하고, 미처리 메시지를 AI로 요약
 * - 주기적으로 RSS 피드에서 새 기사를 수집
 * - 주기적으로 DART 전자공시를 수집
 * - 장 마감 후(18:30) 주가 데이터를 Yahoo Finance에서 수집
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
                processArticleUseCase.processUnprocessedMessages(batchSize = 10)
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
                val result = summarizeRssArticlesUseCase.processDraftRssArticles(batchSize = 20)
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
                result.stockCount, result.created, result.updated,
            )
        } catch (e: Exception) {
            log.error("뉴스 밀도 집계 스케줄러 에러: ${e.message}", e)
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
                result.stockCount, result.saved, result.skipped, result.failedStocks,
            )
        } catch (e: Exception) {
            log.error("주가 수집 스케줄러 에러: ${e.message}", e)
        }
    }
}
