package com.telenews.application.cluster.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ArticleClusterRepository
import com.telenews.domain.cluster.ClusterMember
import com.telenews.domain.cluster.ClusterMemberRepository
import com.telenews.domain.embedding.ArticleEmbeddingRepository
import com.telenews.domain.embedding.VectorMath
import com.telenews.infrastructure.persistence.article.ArticleJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/**
 * 기사 → 클러스터 할당 UseCase
 *
 * 알고리즘: Online Threshold Clustering (그리디)
 * 1. 임베딩 완료된 미할당 기사 1건 선택
 * 2. 직전 N시간 윈도우 내 활성 클러스터 centroid들과 코사인 유사도 비교
 * 3. 최대 유사도 ≥ 임계값(0.70) → 가장 유사한 클러스터에 흡수 (centroid 갱신)
 * 4. 임계값 미달 → 새 클러스터 생성, 해당 기사가 대표
 *
 * 성능:
 * - 12시간 윈도우 평균 활성 클러스터 < 500개 가정 (1500건 / 평균 3건/클러스터)
 * - 클러스터당 1024차원 벡터 코사인 계산 < 100μs (JIT 후)
 * - 1건 클러스터링 < 50ms (DB I/O 포함)
 */
@Service
class AssignArticleToClusterUseCase(
    private val articleRepository: ArticleRepository,
    private val articleJpaRepository: ArticleJpaRepository,
    private val embeddingRepository: ArticleEmbeddingRepository,
    private val clusterRepository: ArticleClusterRepository,
    private val memberRepository: ClusterMemberRepository,
    private val channelRepository: ChannelRepository,
    @Value("\${clustering.similarity-threshold:0.70}")
    private val similarityThreshold: Double,
    @Value("\${clustering.window-hours:12}")
    private val windowHours: Long,
    @Value("\${clustering.candidate-window-hours:168}")
    private val candidateWindowHours: Long, // 클러스터링 후보 조회 시 너무 오래된 기사 제외 (기본 7일)
    @Value("\${clustering.trusted-sources:}")
    private val trustedSourcesRaw: List<String>,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    // 신뢰 매체 화이트리스트 (소스명 기반)
    private val trustedSources: Set<String> by lazy {
        trustedSourcesRaw.map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }

    data class Result(
        val total: Int,
        val absorbed: Int,
        val createdNew: Int,
        val skipped: Int,
    )

    /**
     * 단일 기사 클러스터링
     * - 임베딩이 없거나 NEWS가 아니면 스킵
     * - 이미 클러스터에 속해 있으면 스킵
     */
    @Transactional
    fun assignArticle(articleId: Long): AssignmentOutcome {
        val article = articleRepository.findById(articleId)
            ?: return AssignmentOutcome.Skipped("Article not found: $articleId")

        // 공시는 별도 클러스터링 전략 적용 (이 유즈케이스는 NEWS만)
        if (article.contentType != ContentType.NEWS) {
            return AssignmentOutcome.Skipped("Non-NEWS content type: ${article.contentType}")
        }

        // 이미 클러스터 멤버인지 확인
        if (memberRepository.findByArticleId(articleId) != null) {
            return AssignmentOutcome.Skipped("Already assigned to a cluster")
        }

        val embedding = embeddingRepository.findByArticleId(articleId)
            ?: return AssignmentOutcome.Skipped("No embedding for article $articleId")

        val since = Instant.now().minusSeconds(windowHours * 3600)
        val activeClusters = clusterRepository.findActiveClusters(ContentType.NEWS, since)

        // 1) 가장 유사한 클러스터 탐색
        val best = findMostSimilarCluster(embedding.embedding, activeClusters)
        val channelName = getChannelName(article.channelId)
        val isTrustedSource = isTrusted(channelName)

        return if (best != null && best.second >= similarityThreshold) {
            // 2) 임계값 충족 → 흡수
            absorbIntoCluster(best.first, article, embedding.embedding, best.second, isTrustedSource)
            AssignmentOutcome.Absorbed(best.first.id!!, best.second)
        } else {
            // 3) 새 클러스터 생성
            val newCluster = createNewCluster(article, embedding.embedding, isTrustedSource)
            AssignmentOutcome.CreatedNew(newCluster.id!!)
        }
    }

    /**
     * 배치 클러스터링 — 미할당 기사들을 순차적으로 처리
     * ※ @Transactional 없음: 건별 assignArticle() 이 각각 독립 트랜잭션 — 1건 실패 시 전체 롤백 방지
     */
    fun assignBatch(batchSize: Int = 50): Result {
        val since = Instant.now().minusSeconds(candidateWindowHours * 3600)
        val unclustered = articleJpaRepository.findUnclusteredArticles(batchSize, since)
        if (unclustered.isEmpty()) return Result(0, 0, 0, 0)

        log.info("클러스터링 대상: {}건", unclustered.size)
        var absorbed = 0
        var createdNew = 0
        var skipped = 0

        for (entity in unclustered) {
            val articleId = entity.id ?: continue
            try {
                when (val outcome = assignArticle(articleId)) {
                    is AssignmentOutcome.Absorbed -> absorbed++
                    is AssignmentOutcome.CreatedNew -> createdNew++
                    is AssignmentOutcome.Skipped -> {
                        skipped++
                        log.debug("스킵: articleId={}, reason={}", articleId, outcome.reason)
                    }
                }
            } catch (e: Exception) {
                log.error("클러스터링 실패: articleId={}, error={}", articleId, e.message, e)
                skipped++
            }
        }

        log.info("클러스터링 완료: 흡수={}, 신규={}, 스킵={}", absorbed, createdNew, skipped)
        return Result(unclustered.size, absorbed, createdNew, skipped)
    }

    private fun findMostSimilarCluster(
        embedding: FloatArray,
        clusters: List<ArticleCluster>,
    ): Pair<ArticleCluster, Double>? {
        if (clusters.isEmpty()) return null
        var bestCluster: ArticleCluster? = null
        var bestSim = -1.0
        for (c in clusters) {
            if (c.centroid.size != embedding.size) continue
            val sim = VectorMath.cosineSimilarity(embedding, c.centroid)
            if (sim > bestSim) {
                bestSim = sim
                bestCluster = c
            }
        }
        return bestCluster?.let { it to bestSim }
    }

    private fun absorbIntoCluster(
        cluster: ArticleCluster,
        article: Article,
        embedding: FloatArray,
        similarity: Double,
        isTrustedSource: Boolean,
    ) {
        val articleId = article.id ?: error("article id null")
        // 기존 멤버 소스ID 수집
        val existingMembers = memberRepository.findByClusterId(cluster.id!!)
        val existingSourceIds = existingMembers.mapNotNull { mem ->
            articleRepository.findById(mem.articleId)?.channelId
        }.toSet()

        val updated = cluster.addMember(
            newEmbedding = embedding,
            newSourceId = article.channelId,
            existingSourceIds = existingSourceIds,
            newImportance = article.importanceScore,
            isTrustedSource = isTrustedSource,
        )
        clusterRepository.save(updated)
        memberRepository.save(
            ClusterMember.create(
                clusterId = cluster.id,
                articleId = articleId,
                similarity = similarity,
                isRepresentative = false,
            )
        )
        articleJpaRepository.updateClusterId(articleId, cluster.id)
    }

    private fun createNewCluster(
        article: Article,
        embedding: FloatArray,
        isTrustedSource: Boolean,
    ): ArticleCluster {
        val articleId = article.id ?: error("article id null")
        val newCluster = ArticleCluster.create(
            representativeArticleId = articleId,
            contentType = article.contentType,
            category = article.category,
            label = article.title,
            centroid = embedding,
            avgImportance = article.importanceScore,
            hasTrustedSource = isTrustedSource,
        )
        val saved = clusterRepository.save(newCluster)
        memberRepository.save(
            ClusterMember.create(
                clusterId = saved.id!!,
                articleId = articleId,
                similarity = 1.0,
                isRepresentative = true,
            )
        )
        articleJpaRepository.updateClusterId(articleId, saved.id)
        return saved
    }

    private fun getChannelName(channelId: Long): String =
        channelRepository.findById(channelId)?.name ?: ""

    private fun isTrusted(channelName: String): Boolean =
        trustedSources.any { trusted -> channelName.contains(trusted) }

    sealed interface AssignmentOutcome {
        data class Absorbed(val clusterId: Long, val similarity: Double) : AssignmentOutcome
        data class CreatedNew(val clusterId: Long) : AssignmentOutcome
        data class Skipped(val reason: String) : AssignmentOutcome
    }
}
