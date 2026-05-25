package com.telenews.infrastructure.persistence.agent

import com.telenews.domain.agent.MaAlignment
import com.telenews.domain.agent.TechnicalIndicator
import com.telenews.domain.agent.TrendDirection
import jakarta.persistence.*
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@Entity
@Table(name = "technical_indicators")
class TechnicalIndicatorEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "stock_code", nullable = false, length = 20)
    val stockCode: String,
    @Column(name = "trade_date", nullable = false)
    val tradeDate: LocalDate,
    @Column(name = "rsi_14", precision = 6, scale = 2)
    var rsi14: BigDecimal? = null,
    @Column(name = "macd_line", precision = 10, scale = 2)
    var macdLine: BigDecimal? = null,
    @Column(name = "macd_signal", precision = 10, scale = 2)
    var macdSignal: BigDecimal? = null,
    @Column(name = "macd_histogram", precision = 10, scale = 2)
    var macdHistogram: BigDecimal? = null,
    @Column(name = "bollinger_upper")
    var bollingerUpper: Long? = null,
    @Column(name = "bollinger_middle")
    var bollingerMiddle: Long? = null,
    @Column(name = "bollinger_lower")
    var bollingerLower: Long? = null,
    @Column(name = "ma_5")
    var ma5: Long? = null,
    @Column(name = "ma_20")
    var ma20: Long? = null,
    @Column(name = "ma_60")
    var ma60: Long? = null,
    @Column(name = "ma_120")
    var ma120: Long? = null,
    @Column(name = "trend_direction", length = 10)
    var trendDirection: String? = null,
    @Column(name = "ma_alignment", length = 20)
    var maAlignment: String? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): TechnicalIndicator =
        TechnicalIndicator(
            id = id,
            stockCode = stockCode,
            tradeDate = tradeDate,
            rsi14 = rsi14,
            macdLine = macdLine,
            macdSignal = macdSignal,
            macdHistogram = macdHistogram,
            bollingerUpper = bollingerUpper,
            bollingerMiddle = bollingerMiddle,
            bollingerLower = bollingerLower,
            ma5 = ma5,
            ma20 = ma20,
            ma60 = ma60,
            ma120 = ma120,
            trendDirection = TrendDirection.fromString(trendDirection),
            maAlignment = MaAlignment.fromString(maAlignment),
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(domain: TechnicalIndicator): TechnicalIndicatorEntity =
            TechnicalIndicatorEntity(
                id = domain.id,
                stockCode = domain.stockCode,
                tradeDate = domain.tradeDate,
                rsi14 = domain.rsi14,
                macdLine = domain.macdLine,
                macdSignal = domain.macdSignal,
                macdHistogram = domain.macdHistogram,
                bollingerUpper = domain.bollingerUpper,
                bollingerMiddle = domain.bollingerMiddle,
                bollingerLower = domain.bollingerLower,
                ma5 = domain.ma5,
                ma20 = domain.ma20,
                ma60 = domain.ma60,
                ma120 = domain.ma120,
                trendDirection = domain.trendDirection?.name,
                maAlignment = domain.maAlignment?.name,
                createdAt = domain.createdAt,
                updatedAt = domain.updatedAt,
            )
    }
}
