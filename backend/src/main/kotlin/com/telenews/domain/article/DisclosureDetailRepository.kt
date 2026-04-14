package com.telenews.domain.article

/**
 * 공시 상세 Repository 포트 (인터페이스)
 */
interface DisclosureDetailRepository {
    fun findByArticleId(articleId: Long): DisclosureDetail?
    fun findByDartRceptNo(dartRceptNo: String): DisclosureDetail?
    fun save(detail: DisclosureDetail): DisclosureDetail
    fun existsByDartRceptNo(dartRceptNo: String): Boolean
    fun deleteByArticleId(articleId: Long)
}
