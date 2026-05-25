package com.telenews.infrastructure.persistence.briefing

import com.telenews.domain.briefing.Brief
import com.telenews.domain.briefing.BriefRepository
import com.telenews.domain.briefing.BriefingType
import com.telenews.domain.briefing.DeliveryStatus
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class BriefRepositoryImpl(
    private val jpaRepository: DailyBriefingJpaRepository,
) : BriefRepository {

    override fun save(brief: Brief): Brief =
        jpaRepository.save(DailyBriefingEntity.fromDomain(brief)).toDomain()

    override fun findById(id: Long): Brief? =
        jpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findByShareToken(token: String): Brief? =
        jpaRepository.findByShareToken(token)?.toDomain()

    override fun findRecentByUserId(userId: Long, limit: Int): List<Brief> =
        jpaRepository
            .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, limit))
            .map { it.toDomain() }

    override fun findForReview(
        types: List<BriefingType>,
        statuses: List<DeliveryStatus>,
        limit: Int,
    ): List<Brief> =
        jpaRepository
            .findForReview(
                types = types.map { it.name },
                statuses = statuses.map { it.name },
                pageable = PageRequest.of(0, limit),
            )
            .map { it.toDomain() }

    override fun findRecentSimilar(
        userId: Long,
        briefingType: BriefingType,
        since: Instant,
    ): List<Brief> =
        jpaRepository
            .findByUserIdAndBriefingTypeAndCreatedAtAfter(userId, briefingType.name, since)
            .map { it.toDomain() }
}
