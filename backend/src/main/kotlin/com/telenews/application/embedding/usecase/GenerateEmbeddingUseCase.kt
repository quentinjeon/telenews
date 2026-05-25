package com.telenews.application.embedding.usecase

import com.telenews.application.embedding.port.EmbeddingPort
import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.embedding.ArticleEmbedding
import com.telenews.domain.embedding.ArticleEmbeddingRepository
import com.telenews.domain.embedding.EmbeddingStatus
import com.telenews.infrastructure.persistence.article.ArticleJpaRepository
import kotlinx.coroutines.runBlocking
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 기사 임베딩 생성 UseCase
 * - SUMMARIZED 상태 기사의 title + summary 를 임베딩 벡터로 변환
 * - embedding_status: PENDING → COMPLETED / FAILED
 */
@Service
class GenerateEmbeddingUseCase(
    private val articleRepository: ArticleRepository,
    private val embeddingRepository: ArticleEmbeddingRepository,
    private val embeddingPort: EmbeddingPort,
    private val articleJpaRepository: ArticleJpaRepository, // status 컬럼 직접 업데이트용
) {
    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        const val DEFAULT_BATCH_SIZE = 20
        const val MAX_TEXT_LEN = 1200
    }

    data class Result(
        val total: Int,
        val succeeded: Int,
        val failed: Int,
    )

    /**
     * 단일 기사 임베딩 생성
     */
    @Transactional
    fun generateForArticle(articleId: Long): Boolean =
        runBlocking {
            val article =
                articleRepository.findById(articleId)
                    ?: run {
                        log.warn("기사 [{}] 없음", articleId)
                        return@runBlocking false
                    }
            if (embeddingRepository.existsByArticleId(articleId)) {
                log.debug("기사 [{}] 이미 임베딩 존재", articleId)
                return@runBlocking true
            }
            return@runBlocking embedAndSave(article)
        }

    /**
     * PENDING 상태인 SUMMARIZED 기사 일괄 임베딩 생성
     */
    @Transactional
    fun processPendingEmbeddings(batchSize: Int = DEFAULT_BATCH_SIZE): Result =
        runBlocking {
            val candidates = articleJpaRepository.findPendingEmbeddingArticles(batchSize)
            if (candidates.isEmpty()) {
                log.debug("임베딩 대상 기사 없음")
                return@runBlocking Result(0, 0, 0)
            }
            log.info("임베딩 생성 시작: {}건", candidates.size)

            var succeeded = 0
            var failed = 0
            for (entity in candidates) {
                try {
                    val article = entity.toDomain()
                    if (embedAndSave(article)) succeeded++ else failed++
                } catch (e: Exception) {
                    log.error("임베딩 실패: articleId={}, error={}", entity.id, e.message)
                    markFailed(entity.id ?: continue)
                    failed++
                }
            }

            log.info("임베딩 생성 완료: 총={}, 성공={}, 실패={}", candidates.size, succeeded, failed)
            return@runBlocking Result(candidates.size, succeeded, failed)
        }

    private suspend fun embedAndSave(article: Article): Boolean {
        val articleId = article.id ?: return false
        try {
            val text = buildEmbeddingText(article)
            if (text.isBlank()) {
                log.warn("기사 [{}] 임베딩 텍스트 비어있음", articleId)
                markFailed(articleId)
                return false
            }
            val vector = embeddingPort.embed(text)
            require(vector.size == embeddingPort.dimensions) {
                "Embedding dimension mismatch: expected ${embeddingPort.dimensions}, got ${vector.size}"
            }
            embeddingRepository.save(
                ArticleEmbedding(
                    articleId = articleId,
                    embedding = vector,
                    model = embeddingPort.modelName,
                    dimensions = vector.size,
                ),
            )
            markCompleted(articleId)
            log.debug(
                "임베딩 저장: articleId={}, model={}, dim={}",
                articleId,
                embeddingPort.modelName,
                vector.size,
            )
            return true
        } catch (e: Exception) {
            log.error("임베딩 실패: articleId={}, error={}", articleId, e.message, e)
            markFailed(articleId)
            return false
        }
    }

    /**
     * 임베딩 입력 텍스트 구성: title + "\n" + summary (최대 1200자)
     * - bge-m3는 8192 토큰까지 받지만, 짧을수록 의미 응집도가 높음
     */
    private fun buildEmbeddingText(article: Article): String {
        val title = article.title.trim()
        val summary = article.summary.trim().take(MAX_TEXT_LEN - title.length - 1)
        return if (summary.isBlank()) title else "$title\n$summary"
    }

    private fun markCompleted(articleId: Long) {
        articleJpaRepository.updateEmbeddingStatus(articleId, EmbeddingStatus.COMPLETED)
    }

    private fun markFailed(articleId: Long) {
        try {
            articleJpaRepository.updateEmbeddingStatus(articleId, EmbeddingStatus.FAILED)
        } catch (e: Exception) {
            log.error("FAILED 상태 업데이트 실패: articleId={}", articleId)
        }
    }
}
