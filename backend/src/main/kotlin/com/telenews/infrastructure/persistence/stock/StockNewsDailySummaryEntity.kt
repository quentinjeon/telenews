package com.telenews.infrastructure.persistence.stock

import com.telenews.domain.stock.StockNewsDailySummary
import jakarta.persistence.*
import java.time.Instant
import java.time.LocalDate

@Entity
@Table(name = "stock_news_daily_summary")
class StockNewsDailySummaryEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "stock_code", nullable = false, length = 20)
    val stockCode: String,

    @Column(name = "summary_date", nullable = false)
    val summaryDate: LocalDate,

    @Column(name = "news_count", nullable = false)
    var newsCount: Int = 0,

    @Column(name = "disclosure_count", nullable = false)
    var disclosureCount: Int = 0,

    @Column(name = "research_count", nullable = false)
    var researchCount: Int = 0,

    @Column(name = "total_count", nullable = false)
    var totalCount: Int = 0,

    @Column(name = "positive_count", nullable = false)
    var positiveCount: Int = 0,

    @Column(name = "negative_count", nullable = false)
    var negativeCount: Int = 0,

    @Column(name = "neutral_count", nullable = false)
    var neutralCount: Int = 0,

    @Column(name = "top_keywords", columnDefinition = "JSON")
    var topKeywords: String? = null,

    @Column(name = "max_importance", nullable = false)
    var maxImportance: Double = 0.0,

    @Column(name = "has_high_disclosure", nullable = false)
    var hasHighDisclosure: Boolean = false,

    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): StockNewsDailySummary = StockNewsDailySummary(
        id = id,
        stockCode = stockCode,
        summaryDate = summaryDate,
        newsCount = newsCount,
        disclosureCount = disclosureCount,
        researchCount = researchCount,
        totalCount = totalCount,
        positiveCount = positiveCount,
        negativeCount = negativeCount,
        neutralCount = neutralCount,
        topKeywords = parseKeywords(topKeywords),
        maxImportance = maxImportance,
        hasHighDisclosure = hasHighDisclosure,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(domain: StockNewsDailySummary): StockNewsDailySummaryEntity =
            StockNewsDailySummaryEntity(
                id = domain.id,
                stockCode = domain.stockCode,
                summaryDate = domain.summaryDate,
                newsCount = domain.newsCount,
                disclosureCount = domain.disclosureCount,
                researchCount = domain.researchCount,
                totalCount = domain.totalCount,
                positiveCount = domain.positiveCount,
                negativeCount = domain.negativeCount,
                neutralCount = domain.neutralCount,
                topKeywords = serializeKeywords(domain.topKeywords),
                maxImportance = domain.maxImportance,
                hasHighDisclosure = domain.hasHighDisclosure,
                createdAt = domain.createdAt,
                updatedAt = domain.updatedAt,
            )

        private fun parseKeywords(json: String?): List<String> {
            if (json.isNullOrBlank()) return emptyList()
            return json.trim()
                .removePrefix("[").removeSuffix("]")
                .split(",")
                .map { it.trim().removeSurrounding("\"") }
                .filter { it.isNotBlank() }
        }

        private fun serializeKeywords(keywords: List<String>): String? {
            if (keywords.isEmpty()) return null
            return keywords.joinToString(",", "[", "]") { "\"$it\"" }
        }
    }
}
