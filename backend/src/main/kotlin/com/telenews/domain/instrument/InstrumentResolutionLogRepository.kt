package com.telenews.domain.instrument

interface InstrumentResolutionLogRepository {
    fun save(log: InstrumentResolutionLog): InstrumentResolutionLog
}
