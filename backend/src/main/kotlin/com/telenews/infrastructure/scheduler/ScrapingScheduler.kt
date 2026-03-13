package com.telenews.infrastructure.scheduler

import com.telenews.application.article.usecase.ProcessArticleUseCase
import com.telenews.application.scraper.usecase.ScrapeChannelsUseCase
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/**
 * 스크래핑 + AI 처리 스케줄러
 * - 주기적으로 텔레그램 채널을 스크래핑하고, 미처리 메시지를 AI로 요약
 */
@Component
class ScrapingScheduler(
    private val scrapeChannelsUseCase: ScrapeChannelsUseCase,
    private val processArticleUseCase: ProcessArticleUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 5분마다 채널 스크래핑 실행
     */
    @Scheduled(fixedDelayString = "\${scraping.interval-ms:300000}", initialDelay = 10000)
    fun scheduleScraping() {
        log.info("===== 스크래핑 스케줄러 실행 =====")
        runBlocking {
            try {
                scrapeChannelsUseCase.scrapeAllActiveChannels()
            } catch (e: Exception) {
                log.error("스크래핑 스케줄러 에러: ${e.message}", e)
            }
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
