package com.telenews.domain.cluster

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import java.time.Instant

/**
 * 도메인 엔티티: 기사 클러스터
 * - 비슷한 주제의 기사들을 묶는 단위
 * - centroid: 멤버 기사들의 임베딩 평균 벡터
 * - 순수 Kotlin, 외부 의존성 없음
 */
data class ArticleCluster(
    val id: Long? = null,
    val representativeArticleId: Long,
    val contentType: ContentType,
    val category: ArticleCategory = ArticleCategory.OTHERS,
    val label: String? = null,
    val centroid: FloatArray,
    val dimensions: Int = 1024,
    val memberCount: Int = 1,
    val sourceCount: Int = 1,
    val avgImportance: Double = 0.0,
    val hasTrustedSource: Boolean = false,
    val status: ClusterStatus = ClusterStatus.PENDING_REVIEW,
    val reviewNote: String? = null,
    val reviewedBy: String? = null,
    val reviewedAt: Instant? = null,
    val firstSeenAt: Instant = Instant.now(),
    val lastUpdatedAt: Instant = Instant.now(),
    val publishedAt: Instant? = null,
    val trendingScore: Double = 0.0,
    val aiHook: String? = null,
    val aiHookGeneratedAt: Instant? = null,
    val aiHookModel: String? = null,
    val velocity1h: Int = 0,
    val velocity30m: Int = 0,
    val avgMemberView24h: Double = 0.0,
    val stockImpactScore: Double = 0.0,
    val advancedScore: Double = 0.0,
    val signalsUpdatedAt: Instant? = null,
    val intradayImpact: ClusterIntradayImpact? = null,
) {
    /**
     * 시그널 컬럼 일괄 갱신 (RecomputeClusterSignalsUseCase 전용)
     */
    fun withSignals(
        velocity1h: Int,
        velocity30m: Int,
        avgMemberView24h: Double,
        stockImpactScore: Double,
        advancedScore: Double,
    ): ArticleCluster =
        copy(
            velocity1h = velocity1h,
            velocity30m = velocity30m,
            avgMemberView24h = avgMemberView24h,
            stockImpactScore = stockImpactScore,
            advancedScore = advancedScore,
            signalsUpdatedAt = Instant.now(),
        )

    /**
     * 분봉 임팩트 시그널 적용 (RecomputeClusterIntradayImpactUseCase 전용).
     * - null 적용 가능 (분봉 데이터 미적재 케이스)
     */
    fun withIntradayImpact(impact: ClusterIntradayImpact?): ArticleCluster = copy(intradayImpact = impact)

    /**
     * AI 헤드라인 훅 적용
     * - hook이 null이면 실패 케이스 — generatedAt만 기록해 1시간 백오프
     */
    fun withHook(
        hook: String?,
        model: String?,
    ): ArticleCluster =
        copy(
            aiHook = hook,
            aiHookGeneratedAt = Instant.now(),
            aiHookModel = model,
        )

    /**
     * 트렌딩 점수 계산
     * - log(member_count + 1) × exp(-decay × hours_since_last_update)
     * - 멤버 많고 최근일수록 점수 ↑
     */
    fun computeTrendingScore(now: Instant = Instant.now()): Double {
        val hoursSinceUpdate =
            java.time.Duration
                .between(lastUpdatedAt, now)
                .toMinutes()
                .toDouble() / 60.0
        val decay = kotlin.math.exp(-TRENDING_DECAY_PER_HOUR * hoursSinceUpdate.coerceAtLeast(0.0))
        val sourceBonus = if (sourceCount >= 3) 1.2 else 1.0
        val trustBonus = if (hasTrustedSource) 1.15 else 1.0
        return kotlin.math.ln((memberCount + 1).toDouble()) * decay * sourceBonus * trustBonus
    }

    fun withRecomputedTrendingScore(now: Instant = Instant.now()): ArticleCluster = copy(trendingScore = computeTrendingScore(now))

    /**
     * 새 멤버 추가 후 centroid 갱신 (가중 평균)
     * - 기존 centroid * memberCount + 신규 vector → / (memberCount + 1)
     */
    fun addMember(
        newEmbedding: FloatArray,
        newSourceId: Long,
        existingSourceIds: Set<Long>,
        newImportance: Double,
        isTrustedSource: Boolean,
    ): ArticleCluster {
        require(newEmbedding.size == centroid.size) {
            "Embedding dimensions mismatch: expected $dimensions, got ${newEmbedding.size}"
        }

        val updatedCentroid =
            FloatArray(centroid.size) { i ->
                (centroid[i] * memberCount + newEmbedding[i]) / (memberCount + 1)
            }

        val newSourceCount = if (newSourceId in existingSourceIds) sourceCount else sourceCount + 1
        val updatedAvgImportance = (avgImportance * memberCount + newImportance) / (memberCount + 1)

        val now = Instant.now()
        val updated =
            copy(
                centroid = updatedCentroid,
                memberCount = memberCount + 1,
                sourceCount = newSourceCount,
                avgImportance = updatedAvgImportance,
                hasTrustedSource = hasTrustedSource || isTrustedSource,
                lastUpdatedAt = now,
            )
        return updated.withRecomputedTrendingScore(now)
    }

    /**
     * 자동 발행 조건 평가
     * - C1: memberCount ≥ 3
     * - C2: hasTrustedSource
     * - C3: avgImportance ≥ 0.5
     * - C4: category가 자동 발행 화이트리스트
     *
     * 또는 단일 멤버: 신뢰 매체 + 중요도 0.7 이상
     */
    fun isEligibleForAutoPublish(): Boolean {
        if (!category.isAutoPublishWhitelist()) return false
        if (status != ClusterStatus.PENDING_REVIEW) return false

        // 다중 멤버 조건
        if (memberCount >= MIN_MEMBERS_FOR_AUTO && hasTrustedSource && avgImportance >= MIN_AVG_IMPORTANCE) {
            return true
        }
        // 단일 멤버 조건 (신뢰 매체 + 높은 중요도)
        if (memberCount == 1 && hasTrustedSource && avgImportance >= SINGLE_MEMBER_IMPORTANCE_THRESHOLD) {
            return true
        }
        return false
    }

    /**
     * 자동 발행 처리
     */
    fun autoPublish(): ArticleCluster =
        copy(
            status = ClusterStatus.AUTO_PUBLISHED,
            publishedAt = Instant.now(),
            lastUpdatedAt = Instant.now(),
        )

    /**
     * 수동 발행 처리
     */
    fun publish(
        reviewer: String,
        note: String? = null,
    ): ArticleCluster {
        check(status.canPublish()) { "Cluster $id cannot be published from status $status" }
        return copy(
            status = ClusterStatus.PUBLISHED,
            reviewedBy = reviewer,
            reviewedAt = Instant.now(),
            publishedAt = Instant.now(),
            reviewNote = note ?: reviewNote,
            lastUpdatedAt = Instant.now(),
        )
    }

    /**
     * 반려
     */
    fun reject(
        reviewer: String,
        reason: String,
    ): ArticleCluster {
        check(status.canReject()) { "Cluster $id cannot be rejected from status $status" }
        return copy(
            status = ClusterStatus.REJECTED,
            reviewedBy = reviewer,
            reviewedAt = Instant.now(),
            reviewNote = reason,
            lastUpdatedAt = Instant.now(),
        )
    }

    /**
     * 보관 (12시간 신규 멤버 없을 때)
     */
    fun archive(): ArticleCluster =
        copy(
            status = ClusterStatus.ARCHIVED,
            lastUpdatedAt = Instant.now(),
        )

    /**
     * 라벨/카테고리 갱신
     */
    fun updateMetadata(
        label: String? = null,
        category: ArticleCategory? = null,
    ): ArticleCluster =
        copy(
            label = label ?: this.label,
            category = category ?: this.category,
            lastUpdatedAt = Instant.now(),
        )

    // equals/hashCode/toString 커스텀 — FloatArray 비교를 contentEquals로
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ArticleCluster) return false
        return id == other.id
    }

    override fun hashCode(): Int = id?.hashCode() ?: 0

    companion object {
        const val MIN_MEMBERS_FOR_AUTO = 3
        const val MIN_AVG_IMPORTANCE = 0.5
        const val SINGLE_MEMBER_IMPORTANCE_THRESHOLD = 0.7
        const val SIMILARITY_THRESHOLD = 0.70
        const val CLUSTER_WINDOW_HOURS = 12L
        const val ARCHIVE_AFTER_INACTIVE_HOURS = 12L

        // 시간 감쇠 계수: 12시간 후 점수 약 35% (exp(-0.087 * 12) ≈ 0.35)
        const val TRENDING_DECAY_PER_HOUR = 0.087

        /**
         * 새 클러스터 생성 (대표 기사 1건으로 시작)
         */
        fun create(
            representativeArticleId: Long,
            contentType: ContentType,
            category: ArticleCategory,
            label: String,
            centroid: FloatArray,
            avgImportance: Double,
            hasTrustedSource: Boolean,
        ): ArticleCluster =
            ArticleCluster(
                representativeArticleId = representativeArticleId,
                contentType = contentType,
                category = category,
                label = label.take(500),
                centroid = centroid,
                dimensions = centroid.size,
                memberCount = 1,
                sourceCount = 1,
                avgImportance = avgImportance,
                hasTrustedSource = hasTrustedSource,
                status = ClusterStatus.PENDING_REVIEW,
                trendingScore = kotlin.math.ln(2.0), // log(1+1) 초기값
            )
    }
}
