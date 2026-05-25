package com.telenews.application.trigger

import com.telenews.application.trigger.detector.DartDisclosureDetector
import com.telenews.application.trigger.detector.PriceMoveDetector
import com.telenews.domain.trigger.Trigger
import com.telenews.domain.trigger.TriggerType
import com.telenews.domain.user.UserWatchlistRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * 트리거 오케스트레이터 — 1분 cron 마다 실행됨.
 *
 * 1. alert_enabled 인 모든 watchlist 의 *distinct ticker set* 조회 (fan-in)
 * 2. 각 ticker 에 대해 T1, T3 detector 호출
 * 3. ticker → affected userIds fan-out
 * 4. (user, ticker, type) dedup 적용
 * 5. 통과한 Trigger 리스트 반환 — AttributionEngine (D5) 가 받아감
 *
 * 장 운영시간 외에는 무동작 (T1 만). T3 (DART 공시) 는 비장중에도 발생 가능.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D4
 */
@Service
class EvaluateTriggersUseCase(
    private val watchlistRepo: UserWatchlistRepository,
    private val priceMoveDetector: PriceMoveDetector,
    private val dartDetector: DartDisclosureDetector,
    private val dedup: TriggerDedupCache,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val zoneKst = ZoneId.of("Asia/Seoul")

    /**
     * @return T1+T3 합산 트리거. AttributionEngine 으로 전달용.
     */
    fun evaluate(now: Instant = Instant.now()): List<Trigger> {
        val watched = watchlistRepo.findDistinctActiveStockCodes()
        if (watched.isEmpty()) {
            log.info("trigger sweep — watchlist 비어있음 (skip)")
            return emptyList()
        }
        log.info(
            "trigger sweep start — watched={} marketHours={}",
            watched.size,
            withinMarketHours(now),
        )

        val emitted = mutableListOf<Trigger>()
        val withinMarketHours = withinMarketHours(now)

        watched.forEach { ticker ->
            // T1 — 장중만
            if (withinMarketHours) {
                val priceMove = priceMoveDetector.detect(ticker, now)
                if (priceMove != null) {
                    emitted +=
                        fanOutTrigger(ticker, TriggerType.T1_PRICE_MOVE, now) { uid ->
                            priceMoveDetector.toTrigger(uid, ticker, priceMove, now)
                        }
                }
            }

            // T3 — 24시간 가능 (정정공시 등 비장중에도 발생)
            dartDetector.detect(ticker, now).forEach { payload ->
                emitted +=
                    fanOutTrigger(ticker, TriggerType.T3_DART_DISCLOSURE, now) { uid ->
                        dartDetector.toTrigger(uid, ticker, payload, now)
                    }
            }
        }

        // 매분 cleanup 비싼 작업 아님. 캐시 사이즈 폭주 방지.
        dedup.cleanup(now)
        return emitted
    }

    /**
     * 한 종목의 한 트리거를 active user 들에게 fan-out.
     * Dedup 가 막은 (user) 는 건너뜀.
     */
    private fun fanOutTrigger(
        ticker: String,
        type: TriggerType,
        now: Instant,
        buildPerUser: (userId: Long) -> Trigger,
    ): List<Trigger> {
        val users = watchlistRepo.findActiveUserIdsByStockCode(ticker)
        if (users.isEmpty()) return emptyList()
        return users.mapNotNull { uid ->
            if (!dedup.shouldEmit(uid, ticker, type, now)) return@mapNotNull null
            val trigger = buildPerUser(uid)
            dedup.recordEmit(uid, ticker, type, now)
            trigger
        }
    }

    /** KST 09:00-15:30 평일. 점심·동시호가 무관 — sigma 가 알아서 처리. */
    private fun withinMarketHours(now: Instant): Boolean {
        val kst = now.atZone(zoneKst)
        val day = kst.dayOfWeek.value // 1=MON, 7=SUN
        if (day > 5) return false
        val t = kst.toLocalTime()
        return !t.isBefore(MARKET_OPEN) && !t.isAfter(MARKET_CLOSE)
    }

    companion object {
        private val MARKET_OPEN = LocalTime.of(9, 0)
        private val MARKET_CLOSE = LocalTime.of(15, 30)
    }
}
