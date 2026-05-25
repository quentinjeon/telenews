package com.telenews.domain.article

/**
 * ResearchDetail Repository 포트 (인터페이스)
 * - Application 레이어에서 사용
 * - Infrastructure에서 JPA로 구현
 */
interface ResearchDetailRepository {
    fun findByArticleId(articleId: Long): ResearchDetail?

    fun save(detail: ResearchDetail): ResearchDetail

    fun deleteByArticleId(articleId: Long)
}
