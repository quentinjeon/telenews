package com.telenews.infrastructure.persistence.article

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Spring Data JPA 리포지토리: 공시 상세
 */
@Repository
interface DisclosureDetailJpaRepository : JpaRepository<DisclosureDetailEntity, Long> {

    fun findByDartRceptNo(dartRceptNo: String): DisclosureDetailEntity?

    fun existsByDartRceptNo(dartRceptNo: String): Boolean

    fun deleteByArticleId(articleId: Long)

    fun findByArticleIdIn(articleIds: Collection<Long>): List<DisclosureDetailEntity>

    fun findByStockCodeAndFilingDateBetween(
        stockCode: String,
        from: java.time.LocalDate,
        to: java.time.LocalDate,
    ): List<DisclosureDetailEntity>
}
