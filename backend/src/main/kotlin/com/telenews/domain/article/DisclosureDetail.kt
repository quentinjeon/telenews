package com.telenews.domain.article

import java.time.Instant
import java.time.LocalDate

/**
 * 도메인 엔티티: 공시 상세 정보
 * - articles 테이블과 1:1 연관
 * - DART 전자공시 전용 필드 보관
 * - 순수 Kotlin, 외부 의존성 없음
 */
data class DisclosureDetail(
    val articleId: Long,
    val dartRceptNo: String? = null,
    val dartCorpCode: String? = null,
    val disclosureType: String? = null,
    val filingDate: LocalDate? = null,
    val reporterName: String? = null,
    val stockCode: String? = null,
    val stockName: String? = null,
    val impactLevel: String? = null,
    val impactDirection: String? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    companion object {
        fun create(
            articleId: Long,
            dartRceptNo: String?,
            dartCorpCode: String? = null,
            disclosureType: String? = null,
            filingDate: LocalDate? = null,
            reporterName: String? = null,
            stockCode: String? = null,
            stockName: String? = null,
            impactLevel: String? = null,
            impactDirection: String? = null,
        ): DisclosureDetail =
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
            )
    }
}
