package com.telenews.application.trigger

import com.telenews.domain.trigger.TriggerType
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory dedup cache for triggers.
 *
 * Rule (from v2 PRD §7.6 / wow PRD §6.4): "같은 (사용자, 종목, 패턴) 30분 dedupe".
 *
 * For W1 we keep it in-memory — a ConcurrentHashMap with periodic cleanup.
 * If we scale across multiple backend instances, swap to Redis (telenews-redis
 * is already up). The interface stays the same.
 */
@Component
class TriggerDedupCache {
    private data class Key(
        val userId: Long,
        val ticker: String,
        val type: TriggerType,
    )

    private val lastEmittedAt = ConcurrentHashMap<Key, Instant>()
    private val dedupWindow: Duration = Duration.ofMinutes(30)

    /**
     * @return `true` if this trigger should be emitted; `false` if it was
     *         emitted within the dedup window.
     *         Recording the emit is the caller's job — call [recordEmit] AFTER
     *         the trigger pipeline succeeds, so retries on failure aren't muted.
     */
    fun shouldEmit(
        userId: Long,
        ticker: String,
        type: TriggerType,
        now: Instant = Instant.now(),
    ): Boolean {
        val key = Key(userId, ticker, type)
        val last = lastEmittedAt[key] ?: return true
        return Duration.between(last, now).abs() >= dedupWindow
    }

    fun recordEmit(
        userId: Long,
        ticker: String,
        type: TriggerType,
        at: Instant = Instant.now(),
    ) {
        lastEmittedAt[Key(userId, ticker, type)] = at
    }

    /** Cron 옆에서 가끔 호출 — 오래된 entry 제거. */
    fun cleanup(now: Instant = Instant.now()) {
        val cutoff = now.minus(dedupWindow.multipliedBy(2))
        lastEmittedAt.entries.removeIf { (_, ts) -> ts.isBefore(cutoff) }
    }

    /** 테스트용 — 캐시 전체 비움. */
    fun clear() = lastEmittedAt.clear()
}
