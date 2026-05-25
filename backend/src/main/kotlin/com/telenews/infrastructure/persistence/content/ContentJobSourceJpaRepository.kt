package com.telenews.infrastructure.persistence.content

import org.springframework.data.jpa.repository.JpaRepository

interface ContentJobSourceJpaRepository : JpaRepository<ContentJobSourceEntity, Long> {
    fun findByJobIdOrderByPriorityRankAsc(jobId: Long): List<ContentJobSourceEntity>

    fun deleteByJobId(jobId: Long)
}
