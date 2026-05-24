package com.telenews.domain.article

import java.time.LocalDate

/**
 * 공시 상세 Repository 포트 (인터페이스)
 */
interface DisclosureDetailRepository {
    fun findByArticleId(articleId: Long): DisclosureDetail?
    fun findByArticleIds(articleIds: Collection<Long>): List<DisclosureDetail>
    fun findByDartRceptNo(dartRceptNo: String): DisclosureDetail?
    fun save(detail: DisclosureDetail): DisclosureDetail
    fun existsByDartRceptNo(dartRceptNo: String): Boolean
    fun deleteByArticleId(articleId: Long)

    /**
     * 동일 종목 + filing_date 윈도우 내 공시 — 정정공시 원본 탐지용.
     */
    fun findByStockCodeAndFilingDateBetween(
        stockCode: String,
        from: LocalDate,
        to: LocalDate,
    ): List<DisclosureDetail>
}
