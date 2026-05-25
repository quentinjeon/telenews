package com.telenews.infrastructure.persistence.user

import com.telenews.domain.user.DecisionType
import com.telenews.domain.user.UserDecision
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "user_decisions")
class UserDecisionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "user_id", nullable = false)
    val userId: Long,
    @Column(name = "stock_code", nullable = false, length = 20)
    val stockCode: String,
    @Column(name = "decision_type", nullable = false, length = 10)
    val decisionType: String,
    @Column
    var quantity: Int? = null,
    @Column
    var price: Long? = null,
    @Column(name = "signal_id")
    var signalId: Long? = null,
    @Column(name = "signal_snapshot", columnDefinition = "JSON")
    var signalSnapshot: String? = null,
    @Column(columnDefinition = "TEXT")
    var memo: String? = null,
    @Column(name = "result_price")
    var resultPrice: Long? = null,
    @Column(name = "result_pnl_pct", precision = 6, scale = 2)
    var resultPnlPct: BigDecimal? = null,
    @Column(name = "result_checked_at")
    var resultCheckedAt: Instant? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): UserDecision =
        UserDecision(
            id = id,
            userId = userId,
            stockCode = stockCode,
            decisionType = DecisionType.fromString(decisionType),
            quantity = quantity,
            price = price,
            signalId = signalId,
            signalSnapshot = signalSnapshot,
            memo = memo,
            resultPrice = resultPrice,
            resultPnlPct = resultPnlPct,
            resultCheckedAt = resultCheckedAt,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(domain: UserDecision): UserDecisionEntity =
            UserDecisionEntity(
                id = domain.id,
                userId = domain.userId,
                stockCode = domain.stockCode,
                decisionType = domain.decisionType.name,
                quantity = domain.quantity,
                price = domain.price,
                signalId = domain.signalId,
                signalSnapshot = domain.signalSnapshot,
                memo = domain.memo,
                resultPrice = domain.resultPrice,
                resultPnlPct = domain.resultPnlPct,
                resultCheckedAt = domain.resultCheckedAt,
                createdAt = domain.createdAt,
            )
    }
}
