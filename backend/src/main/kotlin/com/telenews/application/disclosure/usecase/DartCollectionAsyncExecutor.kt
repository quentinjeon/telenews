package com.telenews.application.disclosure.usecase

import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicReference

/**
 * DART 수집 비동기 실행기
 *
 * - @Async 셀프-호출 문제 방지를 위해 별도 클래스로 분리
 * - DartCollectionJobService가 이 클래스를 호출하면 Spring 프록시를 통해 @Async가 정상 작동
 */
@Service
class DartCollectionAsyncExecutor(
    private val collectDartDisclosuresUseCase: CollectDartDisclosuresUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 비동기 DART 수집 실행
     *
     * @param jobId 작업 식별자
     * @param currentJob 현재 Job 상태를 추적하는 AtomicReference
     * @param stockCode 특정 종목코드 (null이면 전체)
     * @param dateFrom 시작일 (null이면 오늘)
     * @param dateTo 종료일 (null이면 오늘)
     */
    @Async("dartCollectionExecutor")
    fun executeCollectionAsync(
        jobId: String,
        currentJob: AtomicReference<DartCollectionJob>,
        stockCode: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null,
    ) {
        log.info("===== 비동기 DART 수집 시작: $jobId (stockCode=$stockCode, from=$dateFrom, to=$dateTo) =====")
        try {
            val beginDate = dateFrom?.let { LocalDate.parse(it) } ?: LocalDate.now()
            val endDate = dateTo?.let { LocalDate.parse(it) } ?: LocalDate.now()

            val result =
                collectDartDisclosuresUseCase.collectWithProgress(
                    onProgress = { progress ->
                        val current = currentJob.get()
                        if (current.jobId == jobId) {
                            currentJob.set(current.copy(progress = progress))
                        }
                    },
                    beginDate = beginDate,
                    endDate = endDate,
                )

            // 완료 상태로 전환
            val current = currentJob.get()
            if (current.jobId == jobId) {
                currentJob.set(
                    current.copy(
                        status = DartJobStatus.COMPLETED,
                        completedAt = Instant.now(),
                        result = result,
                        progress = current.progress.copy(currentPage = null),
                    ),
                )
            }

            log.info("===== 비동기 DART 수집 완료: $jobId — ${result.totalCollected}건 수집 =====")
        } catch (e: Exception) {
            log.error("===== 비동기 DART 수집 실패: $jobId =====", e)

            val current = currentJob.get()
            if (current.jobId == jobId) {
                currentJob.set(
                    current.copy(
                        status = DartJobStatus.FAILED,
                        completedAt = Instant.now(),
                        errorMessage = e.message ?: "알 수 없는 오류",
                    ),
                )
            }
        }
    }
}
