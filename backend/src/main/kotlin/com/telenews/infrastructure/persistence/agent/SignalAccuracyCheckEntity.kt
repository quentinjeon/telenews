package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.CheckType
import com.telenews.domain.agent.SignalAccuracyCheck
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "signal_accuracy_checks")
class SignalAccuracyCheckEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "signal_id", nullable = false)
    val signalId: Long,

    @Column(name = "check_type", nullable = false, length = 10)
    val checkType: String,

    @Column(name = "signal_price", nullable = false)
    val signalPrice: Long,

    @Column(name = "check_price")
    var checkPrice: Long? = null,

    @Column(name = "price_change_pct", precision = 6, scale = 2)
    var priceChangePct: BigDecimal? = null,

    @Column(name = "is_accurate")
    var isAccurate: Boolean? = null,

    @Column(name = "checked_at")
    var checkedAt: Instant? = null,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): SignalAccuracyCheck = SignalAccuracyCheck(
        id = id,
        signalId = signalId,
        checkType = CheckType.fromString(checkType),
        signalPrice = signalPrice,
        checkPrice = checkPrice,
        priceChangePct = priceChangePct,
        isAccurate = isAccurate,
        checkedAt = checkedAt,
        createdAt = createdAt,
    )

    companion object {
        fun fromDomain(domain: SignalAccuracyCheck): SignalAccuracyCheckEntity = SignalAccuracyCheckEntity(
            id = domain.id,
            signalId = domain.signalId,
            checkType = domain.checkType.name,
            signalPrice = domain.signalPrice,
            checkPrice = domain.checkPrice,
            priceChangePct = domain.priceChangePct,
            isAccurate = domain.isAccurate,
            checkedAt = domain.checkedAt,
            createdAt = domain.createdAt,
        )
    }
}
