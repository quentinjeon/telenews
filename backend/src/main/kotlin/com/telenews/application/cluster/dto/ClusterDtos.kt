package com.telenews.application.cluster.dto

import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.domain.cluster.ArticleCluster
import com.telenews.domain.cluster.ClusterIntradayImpact
import com.telenews.domain.cluster.ClusterStatus
import com.telenews.domain.cluster.ImpactDirection
import java.time.Instant
import java.time.LocalDateTime

/**
 * 클러스터 분봉 임팩트 응답 — 카드 배지 + 상세 노출용 (Area 7).
 */
data class ClusterIntradayImpactResponse(
    val priceChangePct: Double,
    val volumeAmplification: Double,
    val peakVolumeMinute: Int,
    val impactDirection: ImpactDirection,
    val impactScore: Double,
    val memberSampleSize: Int,
    val windowMinutes: Int,
    val updatedAt: Instant,
) {
    companion object {
        fun from(impact: ClusterIntradayImpact?): ClusterIntradayImpactResponse? =
            impact?.let {
                ClusterIntradayImpactResponse(
                    priceChangePct = it.priceChangePct,
                    volumeAmplification = it.volumeAmplification,
                    peakVolumeMinute = it.peakVolumeMinute,
                    impactDirection = it.impactDirection,
                    impactScore = it.impactScore,
                    memberSampleSize = it.memberSampleSize,
                    windowMinutes = it.windowMinutes,
                    updatedAt = it.updatedAt,
                )
            }
    }
}

/**
 * 클러스터 응답 DTO (목록용)
 */
data class ClusterSummaryResponse(
    val id: Long,
    val representativeArticleId: Long,
    val label: String?,
    val contentType: ContentType,
    val category: ArticleCategory,
    val categoryDisplayName: String,
    val memberCount: Int,
    val sourceCount: Int,
    val avgImportance: Double,
    val hasTrustedSource: Boolean,
    val status: ClusterStatus,
    val statusDisplayName: String,
    val firstSeenAt: Instant,
    val lastUpdatedAt: Instant,
    val publishedAt: Instant?,
    val isAutoPublishEligible: Boolean,
    val trendingScore: Double,
    val intradayImpact: ClusterIntradayImpactResponse? = null,
) {
    companion object {
        fun from(cluster: ArticleCluster): ClusterSummaryResponse =
            ClusterSummaryResponse(
                id = cluster.id ?: 0,
                representativeArticleId = cluster.representativeArticleId,
                label = cluster.label,
                contentType = cluster.contentType,
                category = cluster.category,
                categoryDisplayName = cluster.category.displayName,
                memberCount = cluster.memberCount,
                sourceCount = cluster.sourceCount,
                avgImportance = cluster.avgImportance,
                hasTrustedSource = cluster.hasTrustedSource,
                status = cluster.status,
                statusDisplayName = cluster.status.displayName,
                firstSeenAt = cluster.firstSeenAt,
                lastUpdatedAt = cluster.lastUpdatedAt,
                publishedAt = cluster.publishedAt,
                isAutoPublishEligible = cluster.isEligibleForAutoPublish(),
                trendingScore = cluster.trendingScore,
                intradayImpact = ClusterIntradayImpactResponse.from(cluster.intradayImpact),
            )
    }
}

/**
 * 트렌딩 클러스터 응답 — 메인 피드 "지금 뜨는 이슈" 카드용
 */
data class TrendingClusterResponse(
    val id: Long,
    val label: String?,
    val representativeArticleId: Long,
    val representativeTitle: String,
    val representativeSummary: String?,
    val category: ArticleCategory,
    val categoryDisplayName: String,
    val contentType: ContentType,
    val memberCount: Int,
    val sourceCount: Int,
    val avgImportance: Double,
    val hasTrustedSource: Boolean,
    val firstSeenAt: Instant,
    val lastUpdatedAt: Instant,
    val trendingScore: Double,
    val topSourceNames: List<String>,
    val aiHook: String? = null,
    val intradayImpact: ClusterIntradayImpactResponse? = null,
    /**
     * 공시 클러스터 전용 감성 (DISCLOSURE contentType 일 때만 채워짐).
     * intradayImpact 가 "공시 후 분봉 가격 변화"라면, disclosureSentiment 는 "공시 자체의 호재/악재 분류".
     * 둘은 독립적인 신호:
     *   - 합병 공시(direction=NEUTRAL 또는 UP) + 시장 반응 음전(priceChangePct < 0) 같은 케이스도 있음.
     */
    val disclosureSentiment: DisclosureSentimentResponse? = null,
)

/**
 * 공시 클러스터 감성 응답 — 멤버 공시들의 (impactLevel, impactDirection) 가중 집계.
 * 프론트 카드에 "호재/악재/중립 + 강도" 배지로 표시.
 *
 * 집계 로직: [com.telenews.domain.cluster.DisclosureClusterSentimentAggregator]
 */
data class DisclosureSentimentResponse(
    /** HIGH / MEDIUM / LOW — 멤버 중 최고 레벨 */
    val level: String,
    /** UP / DOWN / NEUTRAL — 가중 다수결 */
    val direction: String,
    /** 집계에 참여한 멤버 공시 수 */
    val sampleSize: Int,
    /** 순신호 (UP 가중 총합 - DOWN 가중 총합). 디버깅/투명성용 */
    val netSignal: Double,
)

/**
 * 클러스터 멤버 분봉 임팩트 — 종목 코드 + 발행 시각 + 분봉 시계열 + 메트릭.
 *
 * `GET /api/v1/clusters/{id}/intraday` 응답 항목.
 */
data class ClusterMemberIntradayResponse(
    val articleId: Long,
    val title: String,
    val stockCode: String,
    val stockName: String?,
    val disclosureType: String?,
    val filingTime: LocalDateTime,
    val candles: List<IntradayCandlePoint>,
    val priceChangePct: Double,
    val volumeAmplification: Double,
    val peakVolumeMinute: Int,
    val baselineAvgVolume: Double,
    val avgVolumeAfter: Double,
    val interval: String,
)

/**
 * 분봉 1개 캔들 — 차트 렌더링용.
 */
data class IntradayCandlePoint(
    val time: LocalDateTime,
    val open: Long,
    val high: Long,
    val low: Long,
    val close: Long,
    val volume: Long,
    val afterPublish: Boolean,
)

/**
 * 클러스터 분봉 임팩트 응답 (멤버별 캔들 묶음 + 클러스터 단위 집계).
 */
data class ClusterIntradayResponse(
    val clusterId: Long,
    val impact: ClusterIntradayImpactResponse?,
    val members: List<ClusterMemberIntradayResponse>,
)

/**
 * 클러스터 멤버 응답 DTO
 */
data class ClusterMemberResponse(
    val articleId: Long,
    val title: String,
    val sourceName: String,
    val publishedAt: Instant?,
    val importanceScore: Double,
    val similarity: Double,
    val isRepresentative: Boolean,
    val articleStatus: String,
    /**
     * 원문 URL. agent-wallet이 글을 작성할 때 URL을 fetch해 본문을 *신호*로 사용.
     * 저작권 safe-by-design 원칙(P2): 본문 직접 노출 ❌, AI paraphrase 결과만 노출.
     * See: Docs/prd/20260525-disclosure-briefing-wedge-prd.md §3
     *      Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §5 Loop 1
     */
    val url: String? = null,
)

/**
 * 클러스터 상세 응답 DTO
 */
data class ClusterDetailResponse(
    val cluster: ClusterSummaryResponse,
    val members: List<ClusterMemberResponse>,
)

/**
 * 클러스터 통계 응답 DTO
 */
data class ClusterStatsResponse(
    val pendingReview: Long,
    val autoPublishedToday: Long,
    val publishedToday: Long,
    val rejected: Long,
    val archived: Long,
    val totalActive: Long,
    val avgMembersPerCluster: Double,
)

/**
 * 클러스터 발행 요청 DTO
 */
data class PublishClusterRequest(
    val reviewer: String,
    val note: String? = null,
)

/**
 * 클러스터 반려 요청 DTO
 */
data class RejectClusterRequest(
    val reviewer: String,
    val reason: String,
)
