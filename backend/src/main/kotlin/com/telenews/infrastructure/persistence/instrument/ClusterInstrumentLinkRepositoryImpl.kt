package com.telenews.infrastructure.persistence.instrument

import com.telenews.domain.instrument.ClusterInstrumentLink
import com.telenews.domain.instrument.ClusterInstrumentLinkRepository
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class ClusterInstrumentLinkRepositoryImpl(
    private val jpaRepository: ClusterInstrumentLinkJpaRepository,
) : ClusterInstrumentLinkRepository {
    override fun findByClusterId(clusterId: Long): List<ClusterInstrumentLink> =
        jpaRepository.findAllByClusterIdOrderByRelevanceScoreDesc(clusterId).map { it.toDomain() }

    override fun findByStockId(
        stockId: Long,
        limit: Int,
    ): List<ClusterInstrumentLink> =
        jpaRepository
            .findAllByStockIdOrderByRelevanceScoreDesc(stockId, PageRequest.of(0, limit))
            .map { it.toDomain() }

    override fun save(link: ClusterInstrumentLink): ClusterInstrumentLink =
        jpaRepository.save(ClusterInstrumentLinkEntity.fromDomain(link)).toDomain()

    override fun saveAll(links: List<ClusterInstrumentLink>): List<ClusterInstrumentLink> =
        jpaRepository.saveAll(links.map { ClusterInstrumentLinkEntity.fromDomain(it) }).map { it.toDomain() }

    @Transactional
    override fun deleteByClusterId(clusterId: Long) {
        jpaRepository.deleteAllByClusterId(clusterId)
    }

    @Transactional
    override fun replaceAll(
        clusterId: Long,
        links: List<ClusterInstrumentLink>,
    ): List<ClusterInstrumentLink> {
        jpaRepository.deleteAllByClusterId(clusterId)
        jpaRepository.flush()
        return jpaRepository.saveAll(links.map { ClusterInstrumentLinkEntity.fromDomain(it) }).map { it.toDomain() }
    }
}
