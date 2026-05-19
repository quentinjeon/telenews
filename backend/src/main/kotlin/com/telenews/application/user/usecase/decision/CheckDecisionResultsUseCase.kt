package com.telenews.application.user.usecase.decision

import com.telenews.domain.stock.StockPriceRepository
import com.telenews.domain.user.UserDecisionRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 결과 미평가 의사결정에 대해 최신 종가를 기록한다.
 * - 평일 18:00 KST (장 종료 후) 실행
 * - 멱등: result_checked_at IS NULL 인 건만 처리
 */
@Service
@Transactional
class CheckDecisionResultsUseCase(
    private val decisionRepository: UserDecisionRepository,
    private val stockPriceRepository: StockPriceRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "0 0 18 * * MON-FRI", zone = "Asia/Seoul")
    fun runScheduled() {
        val processed = execute(limit = 200)
        log.info("CheckDecisionResults 스케줄 완료: 처리={}건", processed)
    }

    /**
     * @return 결과 기록된 의사결정 수
     */
    fun execute(limit: Int = 200): Int {
        val pending = decisionRepository.findPendingResultChecks(limit)
        var count = 0
        for (decision in pending) {
            val latest = stockPriceRepository.findLatestByCode(decision.stockCode) ?: continue
            val updated = decision.recordResult(latest.closePrice)
            decisionRepository.save(updated)
            count++
        }
        return count
    }
}
