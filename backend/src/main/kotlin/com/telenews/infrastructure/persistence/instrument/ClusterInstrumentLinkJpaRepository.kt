package com.telenews.infrastructure.persistence.instrument

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface ClusterInstrumentLinkJpaRepository : JpaRepository<ClusterInstrumentLinkEntity, ClusterInstrumentLinkId> {
    fun findAllByClusterIdOrderByRelevanceScoreDesc(clusterId: Long): List<ClusterInstrumentLinkEntity>

    fun findAllByStockIdOrderByRelevanceScoreDesc(
        stockId: Long,
        pageable: Pageable,
    ): List<ClusterInstrumentLinkEntity>

    @Modifying
    @Query("DELETE FROM ClusterInstrumentLinkEntity c WHERE c.clusterId = :clusterId")
    fun deleteAllByClusterId(
        @Param("clusterId") clusterId: Long,
    )
}
