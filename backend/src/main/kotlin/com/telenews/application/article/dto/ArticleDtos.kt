package com.telenews.application.article.dto

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.DisclosureDetail
import com.telenews.domain.article.ResearchDetail
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.LicenseTier
import java.time.Instant

/**
 * 아티클 응답 DTO (통합 콘텐츠 모델)
 */
data class ArticleResponse(
    val id: Long,
    val title: String,
    val summary: String,
    val originalContent: String,
    val originalUrl: String?,
    val author: String?,
    val thumbnailUrl: String?,
    val keywords: List<String>,
    val category: String,
    val categoryDisplayName: String,
    val contentType: String,
    val contentTypeDisplayName: String,
    val importanceScore: Double,
    val sentiment: String,
    val sentimentDisplayName: String,
    val sourceType: String,
    val status: String,
    val channelId: Long,
    val clusterId: Long? = null,
    val publishedAt: Instant?,
    val createdAt: Instant,
    val viewCount: Int = 0,
    val publishedBy: String = "MANUAL",
    val feedScore: Double = 0.0,
    val disclosureDetail: DisclosureDetailResponse? = null,
    val researchDetail: ResearchDetailResponse? = null,
    /** 소스 매체명 (라이선스 표기 + UI 출처 표시용) */
    val sourceName: String? = null,
    /** 소스 채널의 저작권 라이선스 등급 — UI는 이 값으로 카드 노출 방식을 분기한다. */
    val sourceLicenseTier: String = LicenseTier.STANDARD.name,
) {
    companion object {
        fun from(
            article: Article,
            disclosureDetail: DisclosureDetail? = null,
            researchDetail: ResearchDetail? = null,
            channel: Channel? = null,
        ): ArticleResponse =
            ArticleResponse(
                id = article.id ?: 0,
                title = article.title,
                summary = article.summary,
                originalContent = article.originalContent,
                originalUrl = article.originalUrl,
                author = article.author,
                thumbnailUrl = article.thumbnailUrl,
                keywords = article.keywords,
                category = article.category.name,
                categoryDisplayName = article.category.displayName,
                contentType = article.contentType.name,
                contentTypeDisplayName = article.contentType.displayName,
                importanceScore = article.importanceScore,
                sentiment = article.sentiment.name,
                sentimentDisplayName = article.sentiment.displayName,
                sourceType = article.sourceType.name,
                status = article.status.name,
                channelId = article.channelId,
                clusterId = article.clusterId,
                publishedAt = article.publishedAt,
                createdAt = article.createdAt,
                viewCount = article.viewCount,
                publishedBy = article.publishedBy.name,
                feedScore = article.feedScore,
                disclosureDetail = disclosureDetail?.let { DisclosureDetailResponse.from(it) },
                researchDetail = researchDetail?.let { ResearchDetailResponse.from(it) },
                sourceName = channel?.name,
                sourceLicenseTier = (channel?.licensePolicy?.tier ?: LicenseTier.STANDARD).name,
            )
    }
}

/**
 * 증권사 리서치 상세 응답 DTO
 * - article.contentType == RESEARCH 일 때만 채워서 응답한다.
 * - DEV-STAB-PHASE4-002 / handoff §4.1 followup-research-section
 */
data class ResearchDetailResponse(
    val securitiesFirm: String?,
    val analystName: String?,
    val targetPrice: Long?,
    val investmentOpinion: String?,
    val reportDate: String?,
    val stockCode: String?,
    val stockName: String?,
) {
    companion object {
        fun from(detail: ResearchDetail): ResearchDetailResponse =
            ResearchDetailResponse(
                securitiesFirm = detail.securitiesFirm,
                analystName = detail.analystName,
                targetPrice = detail.targetPrice,
                investmentOpinion = detail.investmentOpinion,
                reportDate = detail.reportDate?.toString(),
                stockCode = detail.stockCode,
                stockName = detail.stockName,
            )
    }
}

/**
 * 공시 상세 응답 DTO
 */
data class DisclosureDetailResponse(
    val dartRceptNo: String?,
    val dartCorpCode: String?,
    val disclosureType: String?,
    val filingDate: String?,
    val reporterName: String?,
    val stockCode: String?,
    val stockName: String?,
    /** HIGH / MEDIUM / LOW — 공시 유형별 임팩트 수준 (DisclosureTypeWeights) */
    val impactLevel: String?,
    /** UP / DOWN / NEUTRAL — 공시 자체의 호재/악재/중립 방향 */
    val impactDirection: String?,
) {
    companion object {
        fun from(detail: DisclosureDetail): DisclosureDetailResponse =
            DisclosureDetailResponse(
                dartRceptNo = detail.dartRceptNo,
                dartCorpCode = detail.dartCorpCode,
                disclosureType = detail.disclosureType,
                filingDate = detail.filingDate?.toString(),
                reporterName = detail.reporterName,
                stockCode = detail.stockCode,
                stockName = detail.stockName,
                impactLevel = detail.impactLevel,
                impactDirection = detail.impactDirection,
            )
    }
}

/**
 * 아티클 목록 응답 DTO
 */
data class ArticleListResponse(
    val articles: List<ArticleResponse>,
    val totalElements: Long,
    val totalPages: Int,
    val currentPage: Int,
    val size: Int,
)

/**
 * 아티클 검색 요청 DTO (통합 콘텐츠 모델: contentType 필터)
 */
data class ArticleSearchQuery(
    val keyword: String? = null,
    val category: ArticleCategory? = null,
    val contentType: ContentType? = null,
    val channelId: Long? = null,
    val page: Int = 0,
    val size: Int = 20,
)
