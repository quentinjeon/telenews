package com.telenews.application.disclosure.usecase

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

/**
 * DART 수집 Job 상태
 */
enum class DartJobStatus {
    IDLE,
    RUNNING,
    COMPLETED,
    FAILED,
}

/**
 * DART 수집 Job 상태 전체
 */
data class DartCollectionJob(
    val jobId: String? = null,
    val status: DartJobStatus = DartJobStatus.IDLE,
    val startedAt: Instant? = null,
    val completedAt: Instant? = null,
    val progress: DartCollectionProgress = DartCollectionProgress(),
    val result: DartCollectionResult? = null,
    val errorMessage: String? = null,
)

/**
 * DART 수집 비동기 Job 관리 서비스
 *
 * - 인메모리로 현재 수집 작업 상태 관리
 * - 동시 실행 방지 (AtomicReference + CAS)
 * - 수집 완료 후 5분간 결과 유지 → IDLE로 전환
 * - @Async 실행은 DartCollectionAsyncExecutor에 위임 (셀프-호출 방지)
 */
@Service
class DartCollectionJobService(
    private val asyncExecutor: DartCollectionAsyncExecutor,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    internal val currentJob = AtomicReference(DartCollectionJob())

    companion object {
        /** 결과 유지 시간 (5분) */
        private const val RESULT_RETENTION_SECONDS = 300L
    }

    /**
     * 현재 Job 상태 조회
     * - COMPLETED/FAILED 상태에서 5분 경과 시 IDLE로 자동 전환
     */
    fun getStatus(): DartCollectionJob {
        val job = currentJob.get()

        // COMPLETED/FAILED 상태에서 5분 경과 → IDLE 전환
        if ((job.status == DartJobStatus.COMPLETED || job.status == DartJobStatus.FAILED) &&
            job.completedAt != null
        ) {
            val elapsed = Instant.now().epochSecond - job.completedAt.epochSecond
            if (elapsed >= RESULT_RETENTION_SECONDS) {
                val idle =
                    DartCollectionJob(
                        status = DartJobStatus.IDLE,
                        result = job.result,
                    )
                currentJob.compareAndSet(job, idle)
                return idle
            }
        }

        return job
    }

    /**
     * 수집 작업 시작
     *
     * @param stockCode 특정 종목코드 (null이면 전체)
     * @param dateFrom 시작일 (null이면 오늘)
     * @param dateTo 종료일 (null이면 오늘)
     * @return jobId (성공 시) 또는 null (이미 실행 중)
     */
    fun startCollection(
        stockCode: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null,
    ): String? {
        val jobId = "dart-collect-${Instant.now().epochSecond}"
        val newJob =
            DartCollectionJob(
                jobId = jobId,
                status = DartJobStatus.RUNNING,
                startedAt = Instant.now(),
            )

        // CAS로 IDLE/COMPLETED/FAILED 상태에서만 RUNNING으로 전환
        val current = currentJob.get()
        if (current.status == DartJobStatus.RUNNING) {
            return null // 이미 실행 중
        }

        if (!currentJob.compareAndSet(current, newJob)) {
            return null // 동시 요청 충돌
        }

        // 비동기 실행 시작
        asyncExecutor.executeCollectionAsync(jobId, currentJob, stockCode, dateFrom, dateTo)
        return jobId
    }
}
