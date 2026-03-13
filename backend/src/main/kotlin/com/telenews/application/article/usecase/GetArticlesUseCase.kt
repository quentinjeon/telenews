package com.telenews.application.article.usecase

import com.telenews.application.article.dto.ArticleListResponse
import com.telenews.application.article.dto.ArticleResponse
import com.telenews.application.article.dto.ArticleSearchQuery
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.common.DomainException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 아티클 조회 UseCase
 * - 발행된 뉴스 목록 조회, 검색, 상세 조회
 */
@Service
@Transactional(readOnly = true)
class GetArticlesUseCase(
    private val articleRepository: ArticleRepository,
) {
    /**
     * 발행된 아티클 목록 조회 (페이지네이션)
     */
    fun getPublishedArticles(page: Int, size: Int): ArticleListResponse {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "publishedAt"))
        val result = articleRepository.findAllPublished(pageable)
        return ArticleListResponse(
            articles = result.content.map { ArticleResponse.from(it) },
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            currentPage = result.number,
            size = result.size,
        )
    }

    /**
     * 카테고리별 발행된 아티클 목록 조회 (페이지네이션)
     */
    fun getPublishedArticles(page: Int, size: Int, category: ArticleCategory): ArticleListResponse {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "publishedAt"))
        val result = articleRepository.findByCategory(category, pageable)
        return ArticleListResponse(
            articles = result.content.map { ArticleResponse.from(it) },
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            currentPage = result.number,
            size = result.size,
        )
    }

    /**
     * 아티클 검색
     */
    fun searchArticles(query: ArticleSearchQuery): ArticleListResponse {
        val pageable = PageRequest.of(query.page, query.size, Sort.by(Sort.Direction.DESC, "publishedAt"))

        val result = when {
            query.keyword != null -> articleRepository.findByKeyword(query.keyword, pageable)
            query.category != null -> articleRepository.findByCategory(query.category, pageable)
            query.channelId != null -> articleRepository.findByChannelId(query.channelId, pageable)
            else -> articleRepository.findAllPublished(pageable)
        }

        return ArticleListResponse(
            articles = result.content.map { ArticleResponse.from(it) },
            totalElements = result.totalElements,
            totalPages = result.totalPages,
            currentPage = result.number,
            size = result.size,
        )
    }

    /**
     * 아티클 상세 조회
     */
    fun getArticleById(id: Long): ArticleResponse {
        val article = articleRepository.findById(id)
            ?: throw DomainException.ArticleNotFound(id)
        return ArticleResponse.from(article)
    }
}
