package com.telenews.presentation.rest.admin

import com.telenews.application.classification.dto.CategoryAnchorResponse
import com.telenews.application.classification.dto.CategoryScoreResponse
import com.telenews.application.classification.dto.CategoryStat
import com.telenews.application.classification.dto.HybridClassificationStatsResponse
import com.telenews.application.classification.dto.HybridReclassifyResponse
import com.telenews.application.classification.dto.UpdateAnchorRequest
import com.telenews.application.classification.usecase.HybridClassifyArticleUseCase
import com.telenews.application.classification.usecase.ManageCategoryAnchorUseCase
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.classification.CategoryScoreRepository
import com.telenews.presentation.common.ApiResponse
import jakarta.persistence.EntityManager
import jakarta.persistence.PersistenceContext
import org.slf4j.LoggerFactory
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/admin/category-anchors")
class AdminCategoryAnchorController(
    private val manageCategoryAnchorUseCase: ManageCategoryAnchorUseCase,
    private val hybridClassifyArticleUseCase: HybridClassifyArticleUseCase,
    private val articleRepository: ArticleRepository,
    private val categoryScoreRepository: CategoryScoreRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @PersistenceContext
    private lateinit var entityManager: EntityManager

    @GetMapping
    fun list(): ApiResponse<List<CategoryAnchorResponse>> = ApiResponse.success(manageCategoryAnchorUseCase.listAll())

    @GetMapping("/{category}")
    fun get(
        @PathVariable category: String,
    ): ApiResponse<CategoryAnchorResponse> = ApiResponse.success(manageCategoryAnchorUseCase.get(category))

    @PutMapping("/{category}")
    fun update(
        @PathVariable category: String,
        @RequestBody request: UpdateAnchorRequest,
    ): ApiResponse<CategoryAnchorResponse> = ApiResponse.success(manageCategoryAnchorUseCase.update(category, request))

    @PostMapping("/reembed-all")
    fun reembedAll(): ApiResponse<Map<String, Any>> = ApiResponse.success(manageCategoryAnchorUseCase.reembedAll())

    /**
     * 전체 재분류 — 임베딩 완료된 모든 기사 대상
     * @param limit 최대 처리 건수 (안전 가드)
     */
    @PostMapping("/reclassify")
    fun reclassify(
        @RequestParam(defaultValue = "5000") limit: Int,
    ): ApiResponse<HybridReclassifyResponse> {
        log.info("===== 전체 재분류 트리거: limit={} =====", limit)
        val ids = articleRepository.findAllReclassifyTargetIds().take(limit)
        val result = hybridClassifyArticleUseCase.classifyBatch(ids)
        return ApiResponse.success(
            HybridReclassifyResponse(
                totalProcessed = result.total,
                classified = result.classified,
                lowConfidenceOrOthers = result.lowConfidenceOrOthers,
                skipped = result.skipped,
            ),
        )
    }

    /**
     * 단일 기사의 13개 카테고리 점수 조회 (디버그)
     */
    @GetMapping("/articles/{articleId}/scores")
    fun articleScores(
        @PathVariable articleId: Long,
    ): ApiResponse<List<CategoryScoreResponse>> {
        val scores = categoryScoreRepository.findByArticleId(articleId)
        return ApiResponse.success(scores.map { CategoryScoreResponse.from(it) })
    }

    /**
     * 분류 통계
     */
    @GetMapping("/stats")
    @Transactional(readOnly = true)
    fun stats(): ApiResponse<HybridClassificationStatsResponse> {
        val raw =
            entityManager
                .createNativeQuery(
                    """
                    SELECT 
                      SUM(CASE WHEN 1=1 THEN 1 ELSE 0 END) AS total,
                      SUM(CASE WHEN classified_by = 'HYBRID' THEN 1 ELSE 0 END) AS hybrid_cnt,
                      SUM(CASE WHEN classified_by = 'RULE' THEN 1 ELSE 0 END) AS rule_cnt,
                      SUM(CASE WHEN classified_by = 'AI' THEN 1 ELSE 0 END) AS ai_cnt,
                      SUM(CASE WHEN classified_by = 'NONE' THEN 1 ELSE 0 END) AS none_cnt,
                      AVG(category_confidence) AS avg_conf
                    FROM articles
                    WHERE embedding_status = 'COMPLETED'
                    """.trimIndent(),
                ).singleResult as Array<*>

        val total = (raw[0] as? Number)?.toLong() ?: 0L
        val hybridCnt = (raw[1] as? Number)?.toLong() ?: 0L
        val ruleCnt = (raw[2] as? Number)?.toLong() ?: 0L
        val aiCnt = (raw[3] as? Number)?.toLong() ?: 0L
        val noneCnt = (raw[4] as? Number)?.toLong() ?: 0L
        val avgConf = (raw[5] as? Number)?.toDouble() ?: 0.0

        @Suppress("UNCHECKED_CAST")
        val byCategoryRaw =
            entityManager
                .createNativeQuery(
                    """
                    SELECT category, COUNT(*) AS cnt, AVG(category_confidence) AS avg_conf
                    FROM articles
                    GROUP BY category
                    ORDER BY cnt DESC
                    """.trimIndent(),
                ).resultList as List<Array<*>>

        val totalAll = byCategoryRaw.sumOf { (it[1] as? Number)?.toLong() ?: 0L }
        val distribution =
            byCategoryRaw.map { row ->
                val catStr = row[0] as String
                val cnt = (row[1] as? Number)?.toLong() ?: 0L
                val avg = (row[2] as? Number)?.toDouble() ?: 0.0
                val pct = if (totalAll > 0) cnt.toDouble() / totalAll * 100.0 else 0.0
                val display = runCatching { ArticleCategory.valueOf(catStr).displayName }.getOrDefault(catStr)
                CategoryStat(catStr, display, cnt, avg, pct)
            }

        return ApiResponse.success(
            HybridClassificationStatsResponse(
                totalArticles = total,
                classifiedHybrid = hybridCnt,
                classifiedRule = ruleCnt,
                classifiedAi = aiCnt,
                notClassified = noneCnt,
                avgConfidence = avgConf,
                categoryDistribution = distribution,
            ),
        )
    }
}
