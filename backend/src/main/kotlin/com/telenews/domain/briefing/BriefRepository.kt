package com.telenews.domain.briefing

import java.time.Instant

interface BriefRepository {
    fun save(brief: Brief): Brief
    fun findById(id: Long): Brief?
    fun findByShareToken(token: String): Brief?

    /** 사용자 인박스 — 최근순 N개. */
    fun findRecentByUserId(userId: Long, limit: Int): List<Brief>

    /** 운영자 검수 큐 — type/status 필터. */
    fun findForReview(
        types: List<BriefingType>,
        statuses: List<DeliveryStatus>,
        limit: Int = 100,
    ): List<Brief>

    /** 30분 dedup 보조 — 같은 (user, ticker, type) 최근 brief 가 있는지. */
    fun findRecentSimilar(
        userId: Long,
        briefingType: BriefingType,
        since: Instant,
    ): List<Brief>
}
