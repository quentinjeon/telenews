package com.telenews.application.article.dto

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import java.time.Instant

/**
 * 아티클 응답 DTO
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
    val importanceScore: Double,
    val sentiment: String,
    val sentimentDisplayName: String,
    val sourceType: String,
    val channelId: Long,
    val publishedAt: Instant?,
    val createdAt: Instant,
) {
    companion object {
        fun from(article: Article): ArticleResponse = ArticleResponse(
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
            importanceScore = article.importanceScore,
            sentiment = article.sentiment.name,
            sentimentDisplayName = article.sentiment.displayName,
            sourceType = article.sourceType.name,
            channelId = article.channelId,
            publishedAt = article.publishedAt,
            createdAt = article.createdAt,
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
 * 아티클 검색 요청 DTO
 */
data class ArticleSearchQuery(
    val keyword: String? = null,
    val category: ArticleCategory? = null,
    val channelId: Long? = null,
    val page: Int = 0,
    val size: Int = 20,
)
