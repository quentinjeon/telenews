package com.telenews.application.classification.usecase

import com.telenews.domain.article.Article
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.classification.AnchorWeights
import com.telenews.domain.classification.CategoryAnchor
import com.telenews.domain.classification.CategoryAnchorRepository
import com.telenews.domain.classification.CategoryRule
import com.telenews.domain.classification.CategoryRuleRepository
import com.telenews.domain.classification.CategoryScore
import com.telenews.domain.classification.CategoryScoreRepository
import com.telenews.domain.classification.ClassifiedBy
import com.telenews.domain.classification.RuleConfig
import com.telenews.domain.classification.RuleType
import com.telenews.domain.embedding.ArticleEmbeddingRepository
import com.telenews.domain.embedding.VectorMath
import com.telenews.domain.theme.ThemeRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 하이브리드 분류 — 키워드 + 임베딩 + 소스 + (선택) AI 점수 합산
 *
 * 동작 흐름:
 *   1. anchor 13개(임베딩 완료) 로드
 *   2. 활성 KEYWORD/SOURCE_BASED 규칙 로드
 *   3. 기사 임베딩 로드
 *   4. 카테고리별 4가지 점수 계산 → total_score
 *   5. top1.score 기준 결정
 *   6. (저신뢰) → AI 백업 호출은 별도 유즈케이스에서
 */
@Service
class HybridClassifyArticleUseCase(
    private val articleRepository: ArticleRepository,
    private val anchorRepository: CategoryAnchorRepository,
    private val embeddingRepository: ArticleEmbeddingRepository,
    private val categoryRuleRepository: CategoryRuleRepository,
    private val themeRepository: ThemeRepository,
    private val categoryScoreRepository: CategoryScoreRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 단일 기사 분류
     */
    @Transactional
    fun classify(articleId: Long): Decision? {
        val article = articleRepository.findById(articleId) ?: return null
        return classifyInternal(article)
    }

    /**
     * 배치 분류 — SUMMARIZED & embedding COMPLETED 기사 대상
     */
    @Transactional
    fun classifyBatch(articleIds: List<Long>): BatchResult {
        if (articleIds.isEmpty()) return BatchResult(0, 0, 0, 0)

        val anchors = anchorRepository.findAllReady()
        if (anchors.isEmpty()) {
            log.warn("anchor 임베딩이 준비되지 않음 — 분류 스킵")
            return BatchResult(articleIds.size, 0, 0, articleIds.size)
        }

        val rules = categoryRuleRepository.findAllActiveOrderByPriority()
        val themesById = themeRepository.findAll().associateBy { it.id!! }
        val ruleCategoryMap =
            rules.associate { rule ->
                val theme = themesById[rule.themeId]
                rule.id!! to (theme?.let { ArticleCategory.fromThemeSlug(it.slug) } ?: ArticleCategory.OTHERS)
            }

        var classified = 0
        var aiNeeded = 0
        var others = 0
        var skipped = 0

        for (id in articleIds) {
            val article = articleRepository.findById(id) ?: continue
            val decision = computeDecision(article, anchors, rules, ruleCategoryMap)
            if (decision == null) {
                skipped++
                continue
            }
            applyDecision(article, decision)
            when {
                decision.needsAiBackup -> aiNeeded++
                decision.finalCategory == ArticleCategory.OTHERS -> others++
                else -> classified++
            }
        }

        log.info(
            "하이브리드 분류 배치: total={}, classified={}, ai_needed={}, others={}, skipped={}",
            articleIds.size,
            classified,
            aiNeeded,
            others,
            skipped,
        )
        return BatchResult(articleIds.size, classified, aiNeeded + others, skipped)
    }

    @Transactional
    fun classifyInternal(article: Article): Decision? {
        val anchors = anchorRepository.findAllReady()
        if (anchors.isEmpty()) return null

        val rules = categoryRuleRepository.findAllActiveOrderByPriority()
        val themesById = themeRepository.findAll().associateBy { it.id!! }
        val ruleCategoryMap =
            rules.associate { rule ->
                val theme = themesById[rule.themeId]
                rule.id!! to (theme?.let { ArticleCategory.fromThemeSlug(it.slug) } ?: ArticleCategory.OTHERS)
            }

        val decision = computeDecision(article, anchors, rules, ruleCategoryMap) ?: return null
        applyDecision(article, decision)
        return decision
    }

    /**
     * 핵심: 카테고리별 점수 계산 → 결정
     */
    private fun computeDecision(
        article: Article,
        anchors: List<CategoryAnchor>,
        rules: List<CategoryRule>,
        ruleCategoryMap: Map<Long, ArticleCategory>,
    ): Decision? {
        val articleId = article.id ?: return null

        // 1) 기사 임베딩 로드 (Tier 2)
        val articleEmbedding = embeddingRepository.findByArticleId(articleId)?.embedding

        // 2) 각 카테고리별 점수 계산
        val scores = mutableListOf<CategoryScore>()
        for (anchor in anchors) {
            val weights = AnchorWeights.fromAnchor(anchor)
            val kwScore = computeKeywordScore(article, anchor.category, rules, ruleCategoryMap)
            val embScore =
                if (articleEmbedding != null && anchor.anchorEmbedding != null) {
                    val cos = VectorMath.cosineSimilarity(articleEmbedding, anchor.anchorEmbedding!!)
                    (cos + 1.0) / 2.0 // -1~1 → 0~1
                } else {
                    0.0
                }
            val srcScore = computeSourceScore(article, anchor.category, rules, ruleCategoryMap)

            scores +=
                CategoryScore.compute(
                    articleId = articleId,
                    category = anchor.category,
                    keyword = kwScore,
                    embedding = embScore,
                    source = srcScore,
                    ai = 0.0,
                    weights = weights,
                    rankPosition = 0, // 정렬 후 갱신
                )
        }

        // 3) 정렬 + rank 부여
        scores.sortByDescending { it.totalScore }
        val ranked = scores.mapIndexed { idx, s -> s.copy(rankPosition = idx + 1) }

        // 4) 결정 로직
        val top1 = ranked.firstOrNull() ?: return null
        val top2 = ranked.getOrNull(1)
        val gap = top1.totalScore - (top2?.totalScore ?: 0.0)

        val (finalCategory, confidence, classifiedBy, needsAi) =
            when {
                top1.totalScore >= CONFIDENCE_HIGH ->
                    Quad(top1.category, top1.totalScore, ClassifiedBy.HYBRID, false)
                top1.totalScore >= CONFIDENCE_LOW && gap >= MIN_GAP ->
                    Quad(top1.category, top1.totalScore, ClassifiedBy.HYBRID, false)
                top1.totalScore >= AI_BACKUP_THRESHOLD ->
                    Quad(top1.category, top1.totalScore, ClassifiedBy.HYBRID, true) // 후속 AI 필요
                else ->
                    Quad(ArticleCategory.OTHERS, top1.totalScore, ClassifiedBy.NONE, false)
            }

        // 5) DB에 점수 저장
        categoryScoreRepository.deleteByArticleId(articleId)
        categoryScoreRepository.saveAll(ranked)

        return Decision(
            articleId = articleId,
            finalCategory = finalCategory,
            confidence = confidence,
            classifiedBy = classifiedBy,
            needsAiBackup = needsAi,
            rankedScores = ranked,
        )
    }

    private fun applyDecision(
        article: Article,
        decision: Decision,
    ) {
        val updated =
            article.applyClassification(
                newCategory = decision.finalCategory,
                confidence = decision.confidence,
                classifiedBy = decision.classifiedBy.name,
            )
        articleRepository.save(updated)
    }

    /**
     * 키워드 점수 (Tier 1)
     * - 해당 카테고리에 매핑된 활성 KEYWORD 규칙 중 매칭된 규칙의 가중치 합
     * - 우선순위가 낮은 규칙(숫자 작음)일수록 가중치 큼
     * - 최대 1.0으로 saturate
     */
    private fun computeKeywordScore(
        article: Article,
        category: ArticleCategory,
        rules: List<CategoryRule>,
        ruleCategoryMap: Map<Long, ArticleCategory>,
    ): Double {
        val matched =
            rules.filter { rule ->
                rule.ruleType == RuleType.KEYWORD &&
                    ruleCategoryMap[rule.id] == category &&
                    rule.matches(article.title, article.originalContent, article.channelId)
            }
        if (matched.isEmpty()) return 0.0

        // 우선순위가 작을수록 가중치 큼: priority 50 → 0.7, 100 → 0.5, 200 → 0.3
        var score = 0.0
        for (rule in matched) {
            val weight =
                when {
                    rule.priority <= 30 -> 0.9
                    rule.priority <= 70 -> 0.7
                    rule.priority <= 120 -> 0.5
                    else -> 0.3
                }
            // KeywordConfig.matchMode == AND 인 경우 가중치 +0.1 (더 신뢰)
            val cfg = rule.config as? RuleConfig.KeywordConfig
            val modeBonus = if (cfg?.matchMode == com.telenews.domain.classification.MatchMode.AND) 0.1 else 0.0
            score += weight + modeBonus
        }
        return score.coerceAtMost(1.0)
    }

    /**
     * 소스 점수 (Tier 1)
     * - 해당 카테고리에 매핑된 SOURCE_BASED 규칙이 매칭되면 1.0
     */
    private fun computeSourceScore(
        article: Article,
        category: ArticleCategory,
        rules: List<CategoryRule>,
        ruleCategoryMap: Map<Long, ArticleCategory>,
    ): Double {
        val matched =
            rules.any { rule ->
                rule.ruleType == RuleType.SOURCE_BASED &&
                    ruleCategoryMap[rule.id] == category &&
                    rule.matches(article.title, article.originalContent, article.channelId)
            }
        return if (matched) 1.0 else 0.0
    }

    data class Decision(
        val articleId: Long,
        val finalCategory: ArticleCategory,
        val confidence: Double,
        val classifiedBy: ClassifiedBy,
        val needsAiBackup: Boolean,
        val rankedScores: List<CategoryScore>,
    )

    data class BatchResult(
        val total: Int,
        val classified: Int,
        val lowConfidenceOrOthers: Int,
        val skipped: Int,
    )

    /** 4-tuple helper (Kotlin standard에 없음) */
    private data class Quad<A, B, C, D>(
        val a: A,
        val b: B,
        val c: C,
        val d: D,
    )

    companion object {
        const val CONFIDENCE_HIGH = 0.55
        const val CONFIDENCE_LOW = 0.30
        const val MIN_GAP = 0.10
        const val AI_BACKUP_THRESHOLD = 0.20
    }
}
