package com.telenews.application.scraper.usecase

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

/**
 * RSS 수집 비동기 실행기
 *
 * - @Async 셀프-호출 문제 방지를 위해 별도 클래스로 분리
 * - RssCollectionJobService가 이 클래스를 호출하면 Spring 프록시를 통해 @Async가 정상 작동
 */
@Service
class RssCollectionAsyncExecutor(
    private val collectRssFeedsUseCase: CollectRssFeedsUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 비동기 RSS 수집 실행
     *
     * @param jobId 작업 식별자
     * @param currentJob 현재 Job 상태를 추적하는 AtomicReference
     * @param forceCollect true이면 needsScraping() 필터를 무시하고 모든 활성 소스에서 수집
     */
    @Async("rssCollectionExecutor")
    fun executeCollectionAsync(
        jobId: String,
        currentJob: AtomicReference<RssCollectionJob>,
        forceCollect: Boolean = false,
    ) {
        log.info("===== 비동기 RSS 수집 시작: $jobId (forceCollect=$forceCollect) =====")
        try {
            val result =
                collectRssFeedsUseCase.collectFromAllActiveSourcesWithProgress({ progress ->
                    // 진행 상황 콜백 — Job 상태 업데이트
                    val current = currentJob.get()
                    if (current.jobId == jobId) {
                        currentJob.set(current.copy(progress = progress))
                    }
                }, forceCollect = forceCollect)

            // 완료 상태로 전환
            val current = currentJob.get()
            if (current.jobId == jobId) {
                currentJob.set(
                    current.copy(
                        status = RssJobStatus.COMPLETED,
                        completedAt = Instant.now(),
                        result = result,
                        progress = current.progress.copy(currentSource = null),
                    ),
                )
            }

            log.info("===== 비동기 RSS 수집 완료: $jobId — ${result.totalCollected}건 수집 =====")
        } catch (e: Exception) {
            log.error("===== 비동기 RSS 수집 실패: $jobId =====", e)

            val current = currentJob.get()
            if (current.jobId == jobId) {
                currentJob.set(
                    current.copy(
                        status = RssJobStatus.FAILED,
                        completedAt = Instant.now(),
                        errorMessage = e.message ?: "알 수 없는 오류",
                    ),
                )
            }
        }
    }
}
