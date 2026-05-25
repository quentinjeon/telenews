package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.FactorType
import com.telenews.domain.agent.SignalFactor
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "agent_signal_factors")
class SignalFactorEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "signal_id", nullable = false)
    val signalId: Long,
    @Column(name = "factor_type", nullable = false, length = 30)
    val factorType: String,
    @Column(name = "factor_name", nullable = false, length = 100)
    val factorName: String,
    @Column(name = "factor_value", precision = 10, scale = 4)
    var factorValue: BigDecimal? = null,
    @Column(name = "factor_score", nullable = false, precision = 5, scale = 2)
    var factorScore: BigDecimal,
    @Column(columnDefinition = "TEXT")
    var description: String? = null,
    @Column(name = "related_article_id")
    var relatedArticleId: Long? = null,
    @Column(name = "related_indicator", length = 30)
    var relatedIndicator: String? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): SignalFactor =
        SignalFactor(
            id = id,
            signalId = signalId,
            factorType = FactorType.fromString(factorType),
            factorName = factorName,
            factorValue = factorValue,
            factorScore = factorScore,
            description = description,
            relatedArticleId = relatedArticleId,
            relatedIndicator = relatedIndicator,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(
            domain: SignalFactor,
            signalId: Long,
        ): SignalFactorEntity =
            SignalFactorEntity(
                id = domain.id,
                signalId = domain.signalId ?: signalId,
                factorType = domain.factorType.name,
                factorName = domain.factorName,
                factorValue = domain.factorValue,
                factorScore = domain.factorScore,
                description = domain.description,
                relatedArticleId = domain.relatedArticleId,
                relatedIndicator = domain.relatedIndicator,
                createdAt = domain.createdAt,
            )
    }
}
