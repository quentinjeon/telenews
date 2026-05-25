package com.telenews.application.cluster.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.DisclosureDetailRepository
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
    private val disclosureDetailRepository: DisclosureDetailRepository,
    @Value("\${clustering.similarity-threshold:0.70}")
    private val similarityThreshold: Double,
    @Value("\${clustering.disclosure-similarity-threshold:0.65}")
    private val disclosureSimilarityThreshold: Double,
    @Value("\${clustering.window-hours:12}")
    private val windowHours: Long,
    @Value("\${clustering.candidate-window-hours:168}")
    private val candidateWindowHours: Long, // 클러스터링 후보 조회 시 너무 오래된 기사 제외 (기본 7일)
    @Value("\${clustering.disclosure-correction-window-days:7}")
    private val disclosureCorrectionWindowDays: Long,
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
     * - 임베딩이 없으면 스킵
     * - 이미 클러스터에 속해 있으면 스킵
     * - NEWS / DISCLOSURE 모두 처리 (RESEARCH 등은 스킵)
     */
    @Transactional
    fun assignArticle(articleId: Long): AssignmentOutcome {
        val article =
            articleRepository.findById(articleId)
                ?: return AssignmentOutcome.Skipped("Article not found: $articleId")

        if (memberRepository.findByArticleId(articleId) != null) {
            return AssignmentOutcome.Skipped("Already assigned to a cluster")
        }

        val embedding =
            embeddingRepository.findByArticleId(articleId)
                ?: return AssignmentOutcome.Skipped("No embedding for article $articleId")

        val channelName = getChannelName(article.channelId)
        val isTrustedSource = isTrusted(channelName)

        return when (article.contentType) {
            ContentType.NEWS ->
                assignByEmbedding(
                    article = article,
                    embedding = embedding.embedding,
                    contentType = ContentType.NEWS,
                    threshold = similarityThreshold,
                    isTrustedSource = isTrustedSource,
                )

            ContentType.DISCLOSURE ->
                assignDisclosure(
                    article = article,
                    embedding = embedding.embedding,
                    isTrustedSource = isTrustedSource,
                )

            else -> AssignmentOutcome.Skipped("Unsupported content type: ${article.contentType}")
        }
    }

    /**
     * 공시 클러스터링 (Area 3)
     * 우선순위:
     *   1) 정정/취소 공시 → 동일 종목 직전 원본 공시 클러스터에 강제 흡수
     *   2) 동일 종목 + 동일 disclosure_type 활성 클러스터가 있으면 임계값 미달이라도 흡수 (룰 기반)
     *   3) DISCLOSURE 후보 임베딩 유사도 ≥ 0.65 → 흡수
     *   4) 새 DISCLOSURE 클러스터 생성
     */
    private fun assignDisclosure(
        article: Article,
        embedding: FloatArray,
        isTrustedSource: Boolean,
    ): AssignmentOutcome {
        val articleId = article.id ?: error("article id null")
        val detail = disclosureDetailRepository.findByArticleId(articleId)

        // 1) 정정공시 강제 흡수
        if (detail != null && isCorrection(detail.disclosureType)) {
            val target = findCorrectionTargetCluster(detail, articleId)
            if (target != null) {
                absorbIntoCluster(target, article, embedding, similarity = 1.0, isTrustedSource = isTrustedSource)
                log.info("정정공시 흡수: clusterId={}, articleId={}, stockCode={}", target.id, articleId, detail.stockCode)
                return AssignmentOutcome.Absorbed(target.id!!, 1.0)
            }
        }

        val since = Instant.now().minusSeconds(windowHours * 3600)
        val activeClusters = clusterRepository.findActiveClusters(ContentType.DISCLOSURE, since)

        // 2) 동일 종목 + 동일 유형 룰 기반 흡수 (24h 윈도우는 active window 가 이미 충족)
        if (detail?.stockCode != null && detail.disclosureType != null) {
            val ruleMatch = findSameStockAndTypeCluster(detail, activeClusters)
            if (ruleMatch != null) {
                val sim = VectorMath.cosineSimilarity(embedding, ruleMatch.centroid)
                absorbIntoCluster(ruleMatch, article, embedding, similarity = sim.coerceAtLeast(0.0), isTrustedSource = isTrustedSource)
                return AssignmentOutcome.Absorbed(ruleMatch.id!!, sim)
            }
        }

        // 3) 임베딩 기반 후보 매칭 — 단, 같은 종목 클러스터로만 한정 (다른 회사 오염 방지)
        //
        // 배경: 표준 양식 공시(예: 5%+ 대량보유, 자사주, 정기보고서)는 회사가 달라도
        //       title/summary 패턴이 거의 동일해 bge-m3 임베딩이 0.80+ 유사도를 내곤 함.
        //       이 폴백 단계에서 후보 풀을 같은 종목 클러스터로 한정하지 않으면
        //       다른 회사 공시가 한 클러스터에 흡수되는 오염이 발생함.
        //       (참고: eval/2026-05-24-disclosure-clustering-improvement.md §2,5)
        val sameStockClusters =
            if (detail?.stockCode.isNullOrBlank()) {
                // 종목코드 없는 공시(비상장사 자회사 보고서 등)는 안전하게 신규 생성
                emptyList()
            } else {
                filterClustersBySameStock(activeClusters, detail!!.stockCode!!)
            }
        val best = findMostSimilarCluster(embedding, sameStockClusters)
        return if (best != null && best.second >= disclosureSimilarityThreshold) {
            absorbIntoCluster(best.first, article, embedding, best.second, isTrustedSource)
            AssignmentOutcome.Absorbed(best.first.id!!, best.second)
        } else {
            val newCluster = createNewCluster(article, embedding, isTrustedSource)
            AssignmentOutcome.CreatedNew(newCluster.id!!)
        }
    }

    /**
     * 임베딩 폴백 후보를 같은 종목코드 클러스터로 한정하는 가드.
     * 대표 기사의 disclosure_detail.stockCode 가 일치하는 클러스터만 반환.
     */
    private fun filterClustersBySameStock(
        candidates: List<ArticleCluster>,
        stockCode: String,
    ): List<ArticleCluster> {
        if (candidates.isEmpty()) return emptyList()
        val repIds = candidates.map { it.representativeArticleId }
        val details = disclosureDetailRepository.findByArticleIds(repIds).associateBy { it.articleId }
        return candidates.filter { c ->
            details[c.representativeArticleId]?.stockCode == stockCode
        }
    }

    /**
     * 임베딩 유사도 + 임계값만 사용하는 단순 매칭 (NEWS 원래 로직 + DISCLOSURE 폴백).
     */
    private fun assignByEmbedding(
        article: Article,
        embedding: FloatArray,
        contentType: ContentType,
        threshold: Double,
        isTrustedSource: Boolean,
    ): AssignmentOutcome {
        val since = Instant.now().minusSeconds(windowHours * 3600)
        val activeClusters = clusterRepository.findActiveClusters(contentType, since)

        val best = findMostSimilarCluster(embedding, activeClusters)
        return if (best != null && best.second >= threshold) {
            absorbIntoCluster(best.first, article, embedding, best.second, isTrustedSource)
            AssignmentOutcome.Absorbed(best.first.id!!, best.second)
        } else {
            val newCluster = createNewCluster(article, embedding, isTrustedSource)
            AssignmentOutcome.CreatedNew(newCluster.id!!)
        }
    }

    private fun isCorrection(disclosureType: String?): Boolean {
        if (disclosureType.isNullOrBlank()) return false
        return disclosureType.contains("정정") || disclosureType.contains("취소")
    }

    /**
     * 정정공시의 원본 클러스터 탐지 — 동일 종목 + filing_date 윈도우 내 비정정 공시 중 가장 최근 원본의 클러스터.
     */
    private fun findCorrectionTargetCluster(
        detail: DisclosureDetail,
        selfArticleId: Long,
    ): ArticleCluster? {
        val stockCode = detail.stockCode?.takeIf { it.isNotBlank() } ?: return null
        val filingDate = detail.filingDate ?: return null
        val from = filingDate.minusDays(disclosureCorrectionWindowDays)
        val candidates =
            disclosureDetailRepository
                .findByStockCodeAndFilingDateBetween(stockCode, from, filingDate)
                .filter { it.articleId != selfArticleId && !isCorrection(it.disclosureType) }
                .sortedByDescending { it.filingDate }

        for (candidate in candidates) {
            val member = memberRepository.findByArticleId(candidate.articleId) ?: continue
            val cluster = clusterRepository.findById(member.clusterId) ?: continue
            if (cluster.contentType == ContentType.DISCLOSURE) return cluster
        }
        return null
    }

    /**
     * 활성 DISCLOSURE 후보 중 동일 종목 + 동일 유형 일치 클러스터.
     * 대표 기사의 disclosure_detail 로 매칭 (in-memory; 후보 수가 작아 N+1 부담 미미).
     */
    private fun findSameStockAndTypeCluster(
        detail: DisclosureDetail,
        candidates: List<ArticleCluster>,
    ): ArticleCluster? {
        val targetStock = detail.stockCode ?: return null
        val targetType = detail.disclosureType ?: return null
        if (candidates.isEmpty()) return null

        val repArticleIds = candidates.map { it.representativeArticleId }
        val repDetails = disclosureDetailRepository.findByArticleIds(repArticleIds).associateBy { it.articleId }
        for (cluster in candidates) {
            val repDetail = repDetails[cluster.representativeArticleId] ?: continue
            if (repDetail.stockCode == targetStock && repDetail.disclosureType == targetType) {
                return cluster
            }
        }
        return null
    }

    /**
     * 배치 클러스터링 — 미할당 기사들을 순차적으로 처리
     * ※ @Transactional 없음: 건별 assignArticle() 이 각각 독립 트랜잭션 — 1건 실패 시 전체 롤백 방지
     *
     * NEWS / DISCLOSURE 모두 처리 (Area 3). batchSize 는 콘텐츠 타입별로 절반씩 분할.
     */
    fun assignBatch(batchSize: Int = 50): Result {
        val since = Instant.now().minusSeconds(candidateWindowHours * 3600)
        val perTypeBatch = (batchSize / 2).coerceAtLeast(1)
        val news = articleJpaRepository.findUnclusteredArticles(perTypeBatch, since)
        val disclosures = articleJpaRepository.findUnclusteredDisclosures(perTypeBatch, since)
        val unclustered = news + disclosures
        if (unclustered.isEmpty()) return Result(0, 0, 0, 0)

        log.info("클러스터링 대상: news={}건, disclosure={}건", news.size, disclosures.size)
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
        val existingSourceIds =
            existingMembers
                .mapNotNull { mem ->
                    articleRepository.findById(mem.articleId)?.channelId
                }.toSet()

        val updated =
            cluster.addMember(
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
            ),
        )
        articleJpaRepository.updateClusterId(articleId, cluster.id)
    }

    private fun createNewCluster(
        article: Article,
        embedding: FloatArray,
        isTrustedSource: Boolean,
    ): ArticleCluster {
        val articleId = article.id ?: error("article id null")
        val newCluster =
            ArticleCluster.create(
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
            ),
        )
        articleJpaRepository.updateClusterId(articleId, saved.id)
        return saved
    }

    private fun getChannelName(channelId: Long): String = channelRepository.findById(channelId)?.name ?: ""

    private fun isTrusted(channelName: String): Boolean = trustedSources.any { trusted -> channelName.contains(trusted) }

    sealed interface AssignmentOutcome {
        data class Absorbed(
            val clusterId: Long,
            val similarity: Double,
        ) : AssignmentOutcome

        data class CreatedNew(
            val clusterId: Long,
        ) : AssignmentOutcome

        data class Skipped(
            val reason: String,
        ) : AssignmentOutcome
    }
}
