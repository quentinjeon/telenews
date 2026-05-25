package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.AgentSignal
import com.telenews.domain.agent.AgentType
import com.telenews.domain.agent.SignalType
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@Entity
@Table(name = "agent_signals")
class AgentSignalEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "stock_code", nullable = false, length = 20)
    val stockCode: String,
    @Column(name = "agent_type", nullable = false, length = 30)
    val agentType: String,
    @Column(name = "signal_type", nullable = false, length = 20)
    var signalType: String,
    @Column(nullable = false, precision = 5, scale = 2)
    var score: BigDecimal,
    @Column(nullable = false, precision = 3, scale = 2)
    var confidence: BigDecimal,
    @Column(nullable = false, columnDefinition = "TEXT")
    var rationale: String,
    @Column(name = "session_id", length = 36)
    var sessionId: String? = null,
    @Column(name = "user_id")
    var userId: Long? = null,
    @Column(name = "data_window_start")
    var dataWindowStart: LocalDate? = null,
    @Column(name = "data_window_end")
    var dataWindowEnd: LocalDate? = null,
    @Column(name = "is_accuracy_checked", nullable = false)
    var isAccuracyChecked: Boolean = false,
    @Column(name = "generated_at", nullable = false)
    val generatedAt: Instant = Instant.now(),
    @Column(name = "expires_at")
    var expiresAt: Instant? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): AgentSignal =
        AgentSignal(
            id = id,
            stockCode = stockCode,
            agentType = AgentType.fromString(agentType),
            signalType = SignalType.fromString(signalType),
            score = score,
            confidence = confidence,
            rationale = rationale,
            sessionId = sessionId,
            userId = userId,
            dataWindowStart = dataWindowStart,
            dataWindowEnd = dataWindowEnd,
            isAccuracyChecked = isAccuracyChecked,
            generatedAt = generatedAt,
            expiresAt = expiresAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(domain: AgentSignal): AgentSignalEntity =
            AgentSignalEntity(
                id = domain.id,
                stockCode = domain.stockCode,
                agentType = domain.agentType.name,
                signalType = domain.signalType.name,
                score = domain.score,
                confidence = domain.confidence,
                rationale = domain.rationale,
                sessionId = domain.sessionId,
                userId = domain.userId,
                dataWindowStart = domain.dataWindowStart,
                dataWindowEnd = domain.dataWindowEnd,
                isAccuracyChecked = domain.isAccuracyChecked,
                generatedAt = domain.generatedAt,
                expiresAt = domain.expiresAt,
                createdAt = domain.createdAt,
                updatedAt = domain.updatedAt,
            )
    }
}
