package com.telenews.infrastructure.persistence.cluster

import com.telenews.domain.cluster.ClusterMember
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 클러스터 멤버
 */
@Entity
@Table(name = "article_cluster_members")
class ClusterMemberEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
    @Column(name = "cluster_id", nullable = false)
    var clusterId: Long,
    @Column(name = "article_id", nullable = false)
    var articleId: Long,
    @Column(nullable = false)
    var similarity: Double,
    @Column(name = "is_representative", nullable = false)
    var isRepresentative: Boolean = false,
    @Column(name = "joined_at", nullable = false, updatable = false)
    val joinedAt: Instant = Instant.now(),
) {
    fun toDomain(): ClusterMember =
        ClusterMember(
            id = id,
            clusterId = clusterId,
            articleId = articleId,
            similarity = similarity,
            isRepresentative = isRepresentative,
            joinedAt = joinedAt,
        )

    companion object {
        fun fromDomain(member: ClusterMember): ClusterMemberEntity =
            ClusterMemberEntity(
                id = member.id,
                clusterId = member.clusterId,
                articleId = member.articleId,
                similarity = member.similarity,
                isRepresentative = member.isRepresentative,
                joinedAt = member.joinedAt,
            )
    }
}
