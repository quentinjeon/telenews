package com.telenews.domain.article

import java.time.Instant
import java.time.LocalDate

/**
 * 도메인 엔티티: 증권사 리서치 상세 정보
 * - articles 테이블과 1:1 연관
 * - 증권사 리서치 리포트 전용 필드 보관
 * - 순수 Kotlin, 외부 의존성 없음
 */
data class ResearchDetail(
    val articleId: Long,
    val securitiesFirm: String? = null,
    val analystName: String? = null,
    val targetPrice: Long? = null,
    val investmentOpinion: String? = null,
    val reportDate: LocalDate? = null,
    val stockCode: String? = null,
    val stockName: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    companion object {
        fun create(
            articleId: Long,
            securitiesFirm: String? = null,
            analystName: String? = null,
            targetPrice: Long? = null,
            investmentOpinion: String? = null,
            reportDate: LocalDate? = null,
            stockCode: String? = null,
            stockName: String? = null,
        ): ResearchDetail =
            ResearchDetail(
                articleId = articleId,
                securitiesFirm = securitiesFirm,
                analystName = analystName,
                targetPrice = targetPrice,
                investmentOpinion = investmentOpinion,
                reportDate = reportDate,
                stockCode = stockCode,
                stockName = stockName,
            )
    }
}
