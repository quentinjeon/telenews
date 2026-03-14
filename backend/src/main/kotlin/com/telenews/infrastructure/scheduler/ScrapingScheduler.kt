package com.telenews.infrastructure.scheduler

import com.telenews.application.article.usecase.ProcessArticleUseCase
import com.telenews.application.scraper.usecase.RssCollectionJobService
import com.telenews.application.scraper.usecase.ScrapeChannelsUseCase
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * 스크래핑 + AI 처리 + RSS 수집 스케줄러
 * - 주기적으로 텔레그램 채널을 스크래핑하고, 미처리 메시지를 AI로 요약
 * - 주기적으로 RSS 피드에서 새 기사를 수집
 */
@Component
class ScrapingScheduler(
    private val scrapeChannelsUseCase: ScrapeChannelsUseCase,
    private val processArticleUseCase: ProcessArticleUseCase,
    private val rssCollectionJobService: RssCollectionJobService,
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
     * 2분마다 AI 처리 실행
     */
    @Scheduled(fixedDelayString = "\${processing.interval-ms:120000}", initialDelay = 30000)
    fun scheduleProcessing() {
        log.info("===== AI 처리 스케줄러 실행 =====")
        runBlocking {
            try {
                processArticleUseCase.processUnprocessedMessages(batchSize = 10)
            } catch (e: Exception) {
                log.error("AI 처리 스케줄러 에러: ${e.message}", e)
            }
        }
    }
}
