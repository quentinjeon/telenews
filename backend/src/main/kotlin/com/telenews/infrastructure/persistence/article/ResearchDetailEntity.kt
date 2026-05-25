package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.ResearchDetail
import jakarta.persistence.*
import java.time.Instant
import java.time.LocalDate

/**
 * JPA 엔티티: 증권사 리서치 상세 정보
 * - articles 테이블과 1:1 관계 (article_id가 PK이자 FK)
 */
@Entity
@Table(name = "research_details")
class ResearchDetailEntity(
    @Id
    @Column(name = "article_id")
    val articleId: Long,
    @Column(name = "securities_firm", length = 100)
    var securitiesFirm: String? = null,
    @Column(name = "analyst_name", length = 100)
    var analystName: String? = null,
    @Column(name = "target_price")
    var targetPrice: Long? = null,
    @Column(name = "investment_opinion", length = 20)
    var investmentOpinion: String? = null,
    @Column(name = "report_date")
    var reportDate: LocalDate? = null,
    @Column(name = "stock_code", length = 20)
    var stockCode: String? = null,
    @Column(name = "stock_name", length = 100)
    var stockName: String? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): ResearchDetail =
        ResearchDetail(
            articleId = articleId,
            securitiesFirm = securitiesFirm,
            analystName = analystName,
            targetPrice = targetPrice,
            investmentOpinion = investmentOpinion,
            reportDate = reportDate,
            stockCode = stockCode,
            stockName = stockName,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(detail: ResearchDetail): ResearchDetailEntity =
            ResearchDetailEntity(
                articleId = detail.articleId,
                securitiesFirm = detail.securitiesFirm,
                analystName = detail.analystName,
                targetPrice = detail.targetPrice,
                investmentOpinion = detail.investmentOpinion,
                reportDate = detail.reportDate,
                stockCode = detail.stockCode,
                stockName = detail.stockName,
                createdAt = detail.createdAt,
                updatedAt = detail.updatedAt,
            )
    }
}
