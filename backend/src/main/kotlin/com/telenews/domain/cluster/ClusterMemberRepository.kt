package com.telenews.domain.cluster

/**
 * 클러스터 멤버 Repository 포트
 */
interface ClusterMemberRepository {
    fun findByClusterId(clusterId: Long): List<ClusterMember>

    fun findByArticleId(articleId: Long): ClusterMember?

    fun save(member: ClusterMember): ClusterMember

    fun saveAll(members: List<ClusterMember>): List<ClusterMember>

    fun deleteByClusterId(clusterId: Long)

    fun deleteByArticleId(articleId: Long)

    fun countByClusterId(clusterId: Long): Long
}
