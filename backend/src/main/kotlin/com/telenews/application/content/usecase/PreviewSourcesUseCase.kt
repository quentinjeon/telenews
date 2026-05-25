package com.telenews.application.content.usecase

import com.telenews.application.content.dto.*
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ContentType
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class PreviewSourcesUseCase(
    private val articleRepository: ArticleRepository,
) {
    @Transactional(readOnly = true)
    fun previewSources(request: PreviewSourcesRequest): PreviewSourcesResponse {
        val articles =
            articleRepository.findForContentGeneration(
                contentType = request.filterContentType?.let { ContentType.fromString(it) },
                category = request.filterCategory?.let { ArticleCategory.fromString(it) },
                minImportanceScore = request.filterMinScore,
                hoursAgo = request.filterHoursAgo,
                limit = request.filterN,
            )

        val sources =
            articles.mapIndexed { index, article ->
                ContentJobSourceResponse(
                    rank = index + 1,
                    articleId = article.id!!,
                    title = article.title,
                    summary = article.summary,
                    contentType = article.contentType.name,
                    category = article.category.name,
                    importanceScore = article.importanceScore,
                    sentiment = article.sentiment.name,
                    publishedAt = article.publishedAt?.toString(),
                )
            }

        return PreviewSourcesResponse(
            totalCount = sources.size,
            sources = sources,
        )
    }
}
