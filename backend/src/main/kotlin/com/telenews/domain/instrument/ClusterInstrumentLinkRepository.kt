package com.telenews.domain.instrument

/**
 * 클러스터-종목 집계 링크 Repository 포트
 */
interface ClusterInstrumentLinkRepository {
    fun findByClusterId(clusterId: Long): List<ClusterInstrumentLink>

    fun findByStockId(
        stockId: Long,
        limit: Int = 50,
    ): List<ClusterInstrumentLink>

    fun save(link: ClusterInstrumentLink): ClusterInstrumentLink

    fun saveAll(links: List<ClusterInstrumentLink>): List<ClusterInstrumentLink>

    fun deleteByClusterId(clusterId: Long)

    fun replaceAll(
        clusterId: Long,
        links: List<ClusterInstrumentLink>,
    ): List<ClusterInstrumentLink>
}
