package com.telenews.infrastructure.persistence.cluster

import com.telenews.domain.article.ContentType
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMember
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.cluster.ClusterStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class ArticleClusterRepositoryImpl(
    private val jpa: ArticleClusterJpaRepository,
) : ArticleClusterRepository {
    override fun findById(id: Long): ArticleCluster? = jpa.findById(id).orElse(null)?.toDomain()

    override fun findActiveClusters(
        contentType: ContentType,
        since: Instant,
    ): List<ArticleCluster> = jpa.findActiveClusters(contentType, since).map { it.toDomain() }

    override fun save(cluster: ArticleCluster): ArticleCluster {
        val entity =
            if (cluster.id != null) {
                val existing = jpa.findById(cluster.id).orElseThrow { IllegalStateException("Cluster not found: ${cluster.id}") }
                existing.apply {
                    representativeArticleId = cluster.representativeArticleId
                    contentType = cluster.contentType
                    category = cluster.category
                    label = cluster.label
                    centroid = ArticleClusterEntity.serializeVector(cluster.centroid)
                    dimensions = cluster.dimensions
                    memberCount = cluster.memberCount
                    sourceCount = cluster.sourceCount
                    avgImportance = cluster.avgImportance
                    hasTrustedSource = cluster.hasTrustedSource
                    status = cluster.status
                    reviewNote = cluster.reviewNote
                    reviewedBy = cluster.reviewedBy
                    reviewedAt = cluster.reviewedAt
                    lastUpdatedAt = cluster.lastUpdatedAt
                    publishedAt = cluster.publishedAt
                    trendingScore = cluster.trendingScore
                    aiHook = cluster.aiHook
                    aiHookGeneratedAt = cluster.aiHookGeneratedAt
                    aiHookModel = cluster.aiHookModel
                    velocity1h = cluster.velocity1h
                    velocity30m = cluster.velocity30m
                    avgMemberView24h = cluster.avgMemberView24h
                    stockImpactScore = cluster.stockImpactScore
                    advancedScore = cluster.advancedScore
                    signalsUpdatedAt = cluster.signalsUpdatedAt
                }
            } else {
                ArticleClusterEntity.fromDomain(cluster)
            }
        return jpa.save(entity).toDomain()
    }

    override fun saveAll(clusters: List<ArticleCluster>): List<ArticleCluster> = clusters.map { save(it) }

    override fun findByStatus(
        status: ClusterStatus,
        pageable: Pageable,
    ): Page<ArticleCluster> {
        val page = jpa.findByStatus(status, pageable)
        return PageImpl(page.content.map { it.toDomain() }, pageable, page.totalElements)
    }

    override fun findByContentTypeAndStatus(
        contentType: ContentType,
        status: ClusterStatus,
        pageable: Pageable,
    ): Page<ArticleCluster> {
        val page = jpa.findByContentTypeAndStatus(contentType, status, pageable)
        return PageImpl(page.content.map { it.toDomain() }, pageable, page.totalElements)
    }

    override fun countByStatus(status: ClusterStatus): Long = jpa.countByStatus(status)

    override fun countByStatusAndContentType(
        status: ClusterStatus,
        contentType: ContentType,
    ): Long = jpa.countByStatusAndContentType(status, contentType)

    override fun findInactiveClusters(
        cutoff: Instant,
        limit: Int,
    ): List<ArticleCluster> = jpa.findInactiveClusters(cutoff, PageRequest.of(0, limit)).map { it.toDomain() }

    override fun findTrendingByCategory(
        category: com.telenews.domain.article.ArticleCategory,
        since: Instant,
        minMembers: Int,
        limit: Int,
    ): List<ArticleCluster> =
        jpa
            .findTrendingByCategory(category, since, minMembers, PageRequest.of(0, limit))
            .map { it.toDomain() }

    override fun findTrendingGlobal(
        since: Instant,
        minMembers: Int,
        limit: Int,
    ): List<ArticleCluster> =
        jpa
            .findTrendingGlobal(since, minMembers, PageRequest.of(0, limit))
            .map { it.toDomain() }

    override fun findActiveSince(
        since: Instant,
        limit: Int,
    ): List<ArticleCluster> = jpa.findActiveSince(since, PageRequest.of(0, limit)).map { it.toDomain() }

    override fun findHookPending(
        minMembers: Int,
        backoffCutoff: Instant,
        limit: Int,
    ): List<ArticleCluster> =
        jpa
            .findHookPending(minMembers, backoffCutoff, PageRequest.of(0, limit))
            .map { it.toDomain() }

    override fun findTopByAdvancedScore(
        category: com.telenews.domain.article.ArticleCategory?,
        since: Instant,
        minMembers: Int,
        limit: Int,
    ): List<ArticleCluster> =
        jpa
            .findTopByAdvancedScore(category, since, minMembers, PageRequest.of(0, limit))
            .map { it.toDomain() }

    override fun findNewlyCreatedSince(
        category: com.telenews.domain.article.ArticleCategory?,
        since: Instant,
        excludeIds: Collection<Long>,
        limit: Int,
    ): List<ArticleCluster> {
        // JPA `IN :ids` 가 빈 컬렉션을 거부할 수 있어 sentinel(-1) 추가
        val ids = if (excludeIds.isEmpty()) listOf(-1L) else excludeIds.toList()
        return jpa
            .findNewlyCreatedSince(category, since, ids, PageRequest.of(0, limit))
            .map { it.toDomain() }
    }

    override fun deleteById(id: Long) {
        jpa.deleteById(id)
    }
}

@Component
class ClusterMemberRepositoryImpl(
    private val jpa: ClusterMemberJpaRepository,
) : ClusterMemberRepository {
    override fun findByClusterId(clusterId: Long): List<ClusterMember> = jpa.findByClusterId(clusterId).map { it.toDomain() }

    override fun findByArticleId(articleId: Long): ClusterMember? = jpa.findByArticleId(articleId)?.toDomain()

    override fun save(member: ClusterMember): ClusterMember = jpa.save(ClusterMemberEntity.fromDomain(member)).toDomain()

    override fun saveAll(members: List<ClusterMember>): List<ClusterMember> =
        jpa.saveAll(members.map { ClusterMemberEntity.fromDomain(it) }).map { it.toDomain() }

    override fun deleteByClusterId(clusterId: Long) {
        jpa.deleteByClusterId(clusterId)
    }

    override fun deleteByArticleId(articleId: Long) {
        jpa.deleteByArticleId(articleId)
    }

    override fun countByClusterId(clusterId: Long): Long = jpa.countByClusterId(clusterId)
}
