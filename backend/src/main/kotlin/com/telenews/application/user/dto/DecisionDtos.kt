package com.telenews.application.user.dto

import com.telenews.domain.user.DecisionType
import com.telenews.domain.user.UserDecision
import java.math.BigDecimal
import java.time.Instant

data class DecisionDto(
    val id: Long,
    val stockCode: String,
    val decisionType: String,
    val quantity: Int?,
    val price: Long?,
    val signalId: Long?,
    val signalSnapshot: String?,
    val memo: String?,
    val resultPrice: Long?,
    val resultPnlPct: BigDecimal?,
    val resultCheckedAt: Instant?,
    val createdAt: Instant,
) {
    companion object {
        fun from(d: UserDecision): DecisionDto =
            DecisionDto(
                id = d.id!!,
                stockCode = d.stockCode,
                decisionType = d.decisionType.name,
                quantity = d.quantity,
                price = d.price,
                signalId = d.signalId,
                signalSnapshot = d.signalSnapshot,
                memo = d.memo,
                resultPrice = d.resultPrice,
                resultPnlPct = d.resultPnlPct,
                resultCheckedAt = d.resultCheckedAt,
                createdAt = d.createdAt,
            )
    }
}

data class RecordDecisionRequest(
    val stockCode: String,
    val decisionType: String, // BUY / SELL / HOLD
    val quantity: Int? = null,
    val price: Long? = null,
    val signalId: Long? = null,
    val memo: String? = null,
) {
    fun parsedDecisionType(): DecisionType = DecisionType.fromString(decisionType)
}
