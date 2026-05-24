package com.telenews.infrastructure.persistence.article

import com.telenews.domain.article.DisclosureClusterContamination
import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.time.Instant

/**
 * DisclosureDetailRepository 포트의 JPA 구현체
 */
@Component
class DisclosureDetailRepositoryImpl(
    private val jpaRepository: DisclosureDetailJpaRepository,
) : DisclosureDetailRepository {

    override fun findByArticleId(articleId: Long): DisclosureDetail? =
        jpaRepository.findByIdOrNull(articleId)?.toDomain()

    override fun findByArticleIds(articleIds: Collection<Long>): List<DisclosureDetail> {
        if (articleIds.isEmpty()) return emptyList()
        return jpaRepository.findByArticleIdIn(articleIds).map { it.toDomain() }
    }

    override fun findByDartRceptNo(dartRceptNo: String): DisclosureDetail? =
        jpaRepository.findByDartRceptNo(dartRceptNo)?.toDomain()

    override fun save(detail: DisclosureDetail): DisclosureDetail {
        val entity = DisclosureDetailEntity.fromDomain(detail)
        return jpaRepository.save(entity).toDomain()
    }

    override fun existsByDartRceptNo(dartRceptNo: String): Boolean =
        jpaRepository.existsByDartRceptNo(dartRceptNo)

    override fun deleteByArticleId(articleId: Long) =
        jpaRepository.deleteByArticleId(articleId)

    override fun findByStockCodeAndFilingDateBetween(
        stockCode: String,
        from: java.time.LocalDate,
        to: java.time.LocalDate,
    ): List<DisclosureDetail> =
        jpaRepository.findByStockCodeAndFilingDateBetween(stockCode, from, to).map { it.toDomain() }

    override fun findContaminatedDisclosureClusters(
        since: Instant,
        limit: Int,
    ): List<DisclosureClusterContamination> =
        jpaRepository.findContaminatedClusters(since, limit).map { row ->
            DisclosureClusterContamination(
                clusterId = (row[0] as Number).toLong(),
                distinctStockCount = (row[1] as Number).toInt(),
                stockCodes = row[2]?.toString() ?: "",
                stockNames = row[3]?.toString() ?: "",
                memberCount = (row[4] as Number).toInt(),
            )
        }
}
