package com.telenews.application.article.usecase

import com.telenews.application.article.dto.ArticleListResponse
import com.telenews.application.article.dto.ArticleResponse
import com.telenews.application.article.dto.ArticleSearchQuery
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import com.telenews.domain.article.DisclosureDetailRepository
import com.telenews.domain.article.ResearchDetailRepository
import com.telenews.domain.channel.Channel
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.common.DomainException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 아티클 조회 UseCase (통합 콘텐츠 모델)
 * - 발행된 뉴스/공시/리서치 목록 조회, 검색, 상세 조회
 * - contentType 2차 필터 지원
 */
@Service
@Transactional(readOnly = true)
class GetArticlesUseCase(
    private val articleRepository: ArticleRepository,
    private val disclosureDetailRepository: DisclosureDetailRepository,
    private val researchDetailRepository: ResearchDetailRepository,
    private val channelRepository: ChannelRepository,
) {
    /**
     * 채널 ID → Channel 매핑 (라이선스 tier 결정용). 채널 수는 ~20개로 적어 매 요청마다
     * findAll()을 호출해도 비용이 미미하다.
     */
    private fun loadChannelMap(): Map<Long, Channel> = channelRepository.findAll().associateBy { it.id ?: 0 }

    private fun List<Article>.toResponses(channelMap: Map<Long, Channel>): List<ArticleResponse> =
        map { ArticleResponse.from(it, channel = channelMap[it.channelId]) }

    /**
     * 발행된 아티클 목록 조회 (페이지네이션 + contentType 필터 + 정렬)
     * @param sort 정렬 기준: latest(기본), ranked(피드점수순), popular(조회수순), important(중요도순)
     */
    fun getPublishedArticles(
        page: Int,
        size: Int,
        contentType: ContentType? = null,
        sort: String = "latest",
    ): ArticleListResponse {
        val pageable = buildPageable(page, size, sort)
        val result =
            if (contentType != null) {
                articleRepository.findAllPublishedByContentType(contentType, pageable)
            } else {
                articleRepository.findAllPublished(pageable)
            }
        val channelMap = loadChannelMap()
        return ArticleListResponse(
            articles = result.content.toResponses(channelMap),
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            currentPage = result.number,
            size = result.size,
        )
    }

    /**
     * 카테고리별 발행된 아티클 목록 조회 (+ contentType 2차 필터 + 정렬)
     */
    fun getPublishedArticles(
        page: Int,
        size: Int,
        category: ArticleCategory,
        contentType: ContentType? = null,
        sort: String = "latest",
    ): ArticleListResponse {
        val pageable = buildPageable(page, size, sort)
        val result =
            if (contentType != null) {
                articleRepository.findByCategoryAndContentType(category, contentType, pageable)
            } else {
                articleRepository.findByCategory(category, pageable)
            }
        val channelMap = loadChannelMap()
        return ArticleListResponse(
            articles = result.content.toResponses(channelMap),
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            currentPage = result.number,
            size = result.size,
        )
    }

    private fun buildPageable(
        page: Int,
        size: Int,
        sort: String,
    ): org.springframework.data.domain.Pageable {
        val sortOrder =
            when (sort.lowercase()) {
                "ranked" -> Sort.by(Sort.Direction.DESC, "feedScore")
                "popular" -> Sort.by(Sort.Direction.DESC, "viewCount")
                "important" -> Sort.by(Sort.Direction.DESC, "importanceScore")
                else -> Sort.by(Sort.Direction.DESC, "publishedAt") // latest
            }
        return PageRequest.of(page, size, sortOrder)
    }

    /**
     * 아티클 검색 (contentType 필터 포함)
     */
    fun searchArticles(query: ArticleSearchQuery): ArticleListResponse {
        val pageable = PageRequest.of(query.page, query.size, Sort.by(Sort.Direction.DESC, "publishedAt"))

        val result =
            when {
                query.keyword != null ->
                    articleRepository.findByKeywordAndContentType(
                        query.keyword,
                        query.contentType,
                        pageable,
                    )
                query.category != null && query.contentType != null ->
                    articleRepository.findByCategoryAndContentType(query.category, query.contentType, pageable)
                query.category != null -> articleRepository.findByCategory(query.category, pageable)
                query.contentType != null ->
                    articleRepository.findAllPublishedByContentType(query.contentType, pageable)
                query.channelId != null -> articleRepository.findByChannelId(query.channelId, pageable)
                else -> articleRepository.findAllPublished(pageable)
            }

        val channelMap = loadChannelMap()
        return ArticleListResponse(
            articles = result.content.toResponses(channelMap),
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            currentPage = result.number,
            size = result.size,
        )
    }

    /**
     * 아티클 상세 조회 (공시/리서치 상세 포함)
     * - DISCLOSURE → disclosure_details 조인
     * - RESEARCH → research_details 조인 (DEV-STAB-PHASE4-002 / handoff §4.1 followup-research-section)
     */
    fun getArticleById(id: Long): ArticleResponse {
        val article =
            articleRepository.findById(id)
                ?: throw DomainException.ArticleNotFound(id)

        val disclosureDetail =
            if (article.contentType == ContentType.DISCLOSURE) {
                disclosureDetailRepository.findByArticleId(id)
            } else {
                null
            }

        val researchDetail =
            if (article.contentType == ContentType.RESEARCH) {
                researchDetailRepository.findByArticleId(id)
            } else {
                null
            }

        val channel = channelRepository.findById(article.channelId)
        return ArticleResponse.from(article, disclosureDetail, researchDetail, channel)
    }
}
