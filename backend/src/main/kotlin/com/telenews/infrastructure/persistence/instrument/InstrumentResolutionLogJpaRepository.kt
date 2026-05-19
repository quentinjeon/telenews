package com.telenews.infrastructure.persistence.instrument

import org.springframework.data.jpa.repository.JpaRepository

interface InstrumentResolutionLogJpaRepository :
    JpaRepository<InstrumentResolutionLogEntity, Long>
