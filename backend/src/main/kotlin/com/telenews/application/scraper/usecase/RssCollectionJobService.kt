package com.telenews.application.scraper.usecase

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

/**
 * RSS 수집 Job 상태
 */
enum class RssJobStatus {
    IDLE,
    RUNNING,
    COMPLETED,
    FAILED,
}

/**
 * 수집 진행 상황
 */
data class RssCollectionProgress(
    val totalSources: Int = 0,
    val processedSources: Int = 0,
    val currentSource: String? = null,
)

/**
 * RSS 수집 Job 상태 전체
 */
data class RssCollectionJob(
    val jobId: String? = null,
    val status: RssJobStatus = RssJobStatus.IDLE,
    val startedAt: Instant? = null,
    val completedAt: Instant? = null,
    val progress: RssCollectionProgress = RssCollectionProgress(),
    val result: CollectionResult? = null,
    val errorMessage: String? = null,
)

/**
 * RSS 수집 비동기 Job 관리 서비스
 *
 * - 인메모리로 현재 수집 작업 상태 관리
 * - 동시 실행 방지 (AtomicReference + CAS)
 * - 수집 완료 후 5분간 결과 유지 → IDLE로 전환
 * - @Async 실행은 RssCollectionAsyncExecutor에 위임 (셀프-호출 방지)
 */
@Service
class RssCollectionJobService(
    private val asyncExecutor: RssCollectionAsyncExecutor,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    internal val currentJob = AtomicReference(RssCollectionJob())

    companion object {
        /** 결과 유지 시간 (5분) */
        private const val RESULT_RETENTION_SECONDS = 300L

        /** Job 최대 실행 허용 시간 (30분) — 초과 시 자동 FAILED 처리 */
        private const val MAX_RUNNING_SECONDS = 1800L
    }

    /**
     * 현재 Job 상태 조회
     * - RUNNING 상태에서 30분 초과 → FAILED로 자동 전환 (hang 방지)
     * - COMPLETED/FAILED 상태에서 5분 경과 시 IDLE로 자동 전환
     */
    fun getStatus(): RssCollectionJob {
        val job = currentJob.get()

        // RUNNING 상태에서 30분 초과 → 강제 FAILED (hang 방지)
        if (job.status == RssJobStatus.RUNNING && job.startedAt != null) {
            val elapsed = Instant.now().epochSecond - job.startedAt.epochSecond
            if (elapsed >= MAX_RUNNING_SECONDS) {
                val failed =
                    job.copy(
                        status = RssJobStatus.FAILED,
                        completedAt = Instant.now(),
                        errorMessage = "최대 실행 시간(30분) 초과 — 강제 종료",
                    )
                currentJob.compareAndSet(job, failed)
                log.warn("RSS 수집 Job 강제 종료: ${job.jobId} (${elapsed}초 실행)")
                return failed
            }
        }

        // COMPLETED/FAILED 상태에서 5분 경과 → IDLE 전환
        if ((job.status == RssJobStatus.COMPLETED || job.status == RssJobStatus.FAILED) &&
            job.completedAt != null
        ) {
            val elapsed = Instant.now().epochSecond - job.completedAt.epochSecond
            if (elapsed >= RESULT_RETENTION_SECONDS) {
                val idle =
                    RssCollectionJob(
                        status = RssJobStatus.IDLE,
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
     * @param forceCollect true이면 needsScraping() 필터를 무시하고 모든 활성 소스에서 수집
     * @return jobId (성공 시) 또는 null (이미 실행 중)
     */
    fun startCollection(forceCollect: Boolean = false): String? {
        val jobId = "rss-collect-${Instant.now().epochSecond}"
        val newJob =
            RssCollectionJob(
                jobId = jobId,
                status = RssJobStatus.RUNNING,
                startedAt = Instant.now(),
            )

        // CAS로 IDLE/COMPLETED/FAILED 상태에서만 RUNNING으로 전환
        // RUNNING이어도 30분 초과 시 강제 재시작 허용
        val current = currentJob.get()
        if (current.status == RssJobStatus.RUNNING) {
            val elapsed = current.startedAt?.let { Instant.now().epochSecond - it.epochSecond } ?: 0
            if (elapsed < MAX_RUNNING_SECONDS) {
                return null // 정상 실행 중
            }
            log.warn("RSS 수집 Job hang 감지 — 강제 재시작: ${current.jobId} (${elapsed}초 경과)")
        }

        if (!currentJob.compareAndSet(current, newJob)) {
            return null // 동시 요청 충돌
        }

        // 비동기 실행 시작 — 별도 빈의 @Async 메서드 호출 (프록시를 통해 비동기 실행)
        asyncExecutor.executeCollectionAsync(jobId, currentJob, forceCollect)
        return jobId
    }
}
