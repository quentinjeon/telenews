package com.telenews.infrastructure.persistence.instrument

import com.telenews.domain.instrument.InstrumentResolutionLog
import com.telenews.domain.instrument.InstrumentResolutionLogRepository
import org.springframework.stereotype.Component

@Component
class InstrumentResolutionLogRepositoryImpl(
    private val jpaRepository: InstrumentResolutionLogJpaRepository,
) : InstrumentResolutionLogRepository {

    override fun save(log: InstrumentResolutionLog): InstrumentResolutionLog =
        jpaRepository.save(InstrumentResolutionLogEntity.fromDomain(log)).toDomain()
}
