package com.telenews.infrastructure.persistence.briefing

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface DailyBriefingJpaRepository : JpaRepository<DailyBriefingEntity, Long> {

    fun findByShareToken(token: String): DailyBriefingEntity?

    fun findByUserIdOrderByCreatedAtDesc(userId: Long, pageable: Pageable): List<DailyBriefingEntity>

    @Query(
        """
        SELECT b FROM DailyBriefingEntity b
        WHERE b.briefingType IN :types
          AND b.deliveryStatus IN :statuses
        ORDER BY b.createdAt DESC
        """,
    )
    fun findForReview(
        @Param("types") types: List<String>,
        @Param("statuses") statuses: List<String>,
        pageable: Pageable,
    ): List<DailyBriefingEntity>

    /** 30분 dedup 보조 — 같은 user + type + 시간 윈도우 안에 이미 brief 가 있는지. */
    fun findByUserIdAndBriefingTypeAndCreatedAtAfter(
        userId: Long,
        briefingType: String,
        since: Instant,
    ): List<DailyBriefingEntity>
}
