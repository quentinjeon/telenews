package com.telenews.application.classification.usecase

import com.telenews.application.classification.dto.CategoryAnchorResponse
import com.telenews.application.classification.dto.UpdateAnchorRequest
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.classification.CategoryAnchor
import com.telenews.domain.classification.CategoryAnchorRepository
import com.telenews.domain.common.DomainException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ManageCategoryAnchorUseCase(
    private val anchorRepository: CategoryAnchorRepository,
    private val embedCategoryAnchorsUseCase: EmbedCategoryAnchorsUseCase,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Transactional(readOnly = true)
    fun listAll(): List<CategoryAnchorResponse> =
        anchorRepository
            .findAllActive()
            .sortedBy { it.category.ordinal }
            .map { CategoryAnchorResponse.from(it) }

    @Transactional(readOnly = true)
    fun get(category: String): CategoryAnchorResponse {
        val cat = ArticleCategory.fromString(category)
        val anchor =
            anchorRepository.findByCategory(cat)
                ?: throw DomainException.ResourceNotFound("CategoryAnchor", category)
        return CategoryAnchorResponse.from(anchor)
    }

    @Transactional
    fun update(
        category: String,
        request: UpdateAnchorRequest,
    ): CategoryAnchorResponse {
        val cat = ArticleCategory.fromString(category)
        val existing =
            anchorRepository.findByCategory(cat)
                ?: throw DomainException.ResourceNotFound("CategoryAnchor", category)

        var updated: CategoryAnchor = existing

        if (request.anchorText != null && request.anchorText != existing.anchorText) {
            updated = updated.updateText(request.anchorText)
        }
        if (request.keywordWeight != null ||
            request.embeddingWeight != null ||
            request.sourceWeight != null ||
            request.aiWeight != null
        ) {
            updated =
                updated.updateWeights(
                    keyword = request.keywordWeight,
                    embedding = request.embeddingWeight,
                    source = request.sourceWeight,
                    ai = request.aiWeight,
                )
        }
        if (request.isActive != null && request.isActive != existing.isActive) {
            updated = updated.copy(isActive = request.isActive, updatedAt = java.time.Instant.now())
        }

        val saved = anchorRepository.save(updated)

        // 텍스트가 바뀌면 즉시 재임베딩 시도 (실패 시 PENDING 유지 → 스케줄러가 재시도)
        if (saved.embeddingStatus == com.telenews.domain.embedding.EmbeddingStatus.PENDING) {
            try {
                embedCategoryAnchorsUseCase.execute(forceAll = false)
            } catch (e: Exception) {
                log.warn("anchor 즉시 재임베딩 실패: ${e.message}")
            }
        }

        return CategoryAnchorResponse.from(anchorRepository.findByCategory(cat)!!)
    }

    @Transactional
    fun reembedAll(): Map<String, Any> {
        val result = embedCategoryAnchorsUseCase.execute(forceAll = true)
        return mapOf(
            "total" to result.total,
            "succeeded" to result.succeeded,
            "failed" to result.failed,
        )
    }
}
