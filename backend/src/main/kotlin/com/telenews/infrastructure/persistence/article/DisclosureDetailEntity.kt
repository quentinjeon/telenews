package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.DisclosureDetail
import jakarta.persistence.*
import java.time.Instant
import java.time.LocalDate

/**
 * JPA 엔티티: 공시 상세 정보
 * - articles 테이블과 1:1 관계 (article_id가 PK이자 FK)
 */
@Entity
@Table(name = "disclosure_details")
class DisclosureDetailEntity(
    @Id
    @Column(name = "article_id")
    val articleId: Long,
    @Column(name = "dart_rcept_no", length = 20)
    var dartRceptNo: String? = null,
    @Column(name = "dart_corp_code", length = 8)
    var dartCorpCode: String? = null,
    @Column(name = "disclosure_type", length = 50)
    var disclosureType: String? = null,
    @Column(name = "filing_date")
    var filingDate: LocalDate? = null,
    @Column(name = "reporter_name", length = 100)
    var reporterName: String? = null,
    @Column(name = "stock_code", length = 20)
    var stockCode: String? = null,
    @Column(name = "stock_name", length = 100)
    var stockName: String? = null,
    @Column(name = "impact_level", length = 20)
    var impactLevel: String? = null,
    @Column(name = "impact_direction", length = 20)
    var impactDirection: String? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): DisclosureDetail =
        DisclosureDetail(
            articleId = articleId,
            dartRceptNo = dartRceptNo,
            dartCorpCode = dartCorpCode,
            disclosureType = disclosureType,
            filingDate = filingDate,
            reporterName = reporterName,
            stockCode = stockCode,
            stockName = stockName,
            impactLevel = impactLevel,
            impactDirection = impactDirection,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(detail: DisclosureDetail): DisclosureDetailEntity =
            DisclosureDetailEntity(
                articleId = detail.articleId,
                dartRceptNo = detail.dartRceptNo,
                dartCorpCode = detail.dartCorpCode,
                disclosureType = detail.disclosureType,
                filingDate = detail.filingDate,
                reporterName = detail.reporterName,
                stockCode = detail.stockCode,
                stockName = detail.stockName,
                impactLevel = detail.impactLevel,
                impactDirection = detail.impactDirection,
                createdAt = detail.createdAt,
                updatedAt = detail.updatedAt,
            )
    }
}
