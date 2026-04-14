package com.telenews.infrastructure.persistence.article

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Spring Data JPA 리포지토리: 증권사 리서치 상세
 */
@Repository
interface ResearchDetailJpaRepository : JpaRepository<ResearchDetailEntity, Long> {

    fun deleteByArticleId(articleId: Long)
}
