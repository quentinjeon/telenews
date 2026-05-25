package com.telenews.application.classification.usecase

import com.telenews.application.classification.dto.ClassificationResult
import com.telenews.application.classification.dto.ClassificationStats
import com.telenews.application.classification.dto.ThemeClassificationStat
import com.telenews.domain.article.ArticleCategory
import com.telenews.domain.article.ArticleRepository
import com.telenews.domain.article.ArticleStatus
import com.telenews.domain.classification.*
import com.telenews.domain.common.DomainException
import com.telenews.domain.theme.ThemeRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 기사 분류 실행 UseCase
 * - 분류 규칙을 기반으로 기사를 테마에 자동 매핑
 * - 미분류 기사 일괄 분류
 * - 단일 기사 분류
 */
@Service
class ClassifyArticleUseCase(
    private val articleRepository: ArticleRepository,
    private val categoryRuleRepository: CategoryRuleRepository,
    private val articleThemeRepository: ArticleThemeRepository,
    private val themeRepository: ThemeRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 단일 기사 분류
     * - 활성 규칙을 우선순위 순으로 적용
     * - 매칭되는 모든 테마에 매핑 (다중 테마 가능)
     * - 최고 우선순위 매칭 테마의 slug로 Article.category 업데이트
     */
    @Transactional
    fun classifyArticle(articleId: Long): List<ArticleTheme> {
        val article =
            articleRepository.findById(articleId)
                ?: throw DomainException.ArticleNotFound(articleId)

        val rules = categoryRuleRepository.findAllActiveOrderByPriority()
        if (rules.isEmpty()) {
            log.debug("활성 분류 규칙 없음 — 분류 건너뜀")
            return emptyList()
        }

        // 기존 규칙 기반 태그 삭제 (재분류)
        articleThemeRepository.deleteByArticleIdAndTaggedBy(articleId, TaggedBy.RULE)

        val matchedThemes = mutableSetOf<Long>()
        val results = mutableListOf<ArticleTheme>()
        var primaryThemeId: Long? = null

        for (rule in rules) {
            if (rule.matches(article.title, article.originalContent, article.channelId)) {
                // 이미 해당 테마에 매핑되어 있으면 스킵
                if (rule.themeId in matchedThemes) continue
                if (articleThemeRepository.existsByArticleIdAndThemeId(articleId, rule.themeId)) continue

                val articleTheme =
                    ArticleTheme.createFromRule(
                        articleId = articleId,
                        themeId = rule.themeId,
                        ruleId = rule.id!!,
                    )
                results.add(articleThemeRepository.save(articleTheme))
                matchedThemes.add(rule.themeId)

                // 첫 번째 매칭 = 최고 우선순위 테마
                if (primaryThemeId == null) {
                    primaryThemeId = rule.themeId
                }

                // 매칭 횟수 증가
                categoryRuleRepository.save(rule.incrementMatchCount())
            }
        }

        // 최고 우선순위 매칭 테마 → Article.category 업데이트
        if (primaryThemeId != null) {
            val theme = themeRepository.findById(primaryThemeId)
            if (theme != null) {
                val newCategory = ArticleCategory.fromThemeSlug(theme.slug)
                if (newCategory != article.category) {
                    articleRepository.save(article.updateCategory(newCategory))
                    log.debug("기사 [id=$articleId] 카테고리 변경 → ${newCategory.displayName}")
                }
            }
            log.debug("기사 [id=$articleId] → ${results.size}개 테마 분류 완료")
        }

        return results
    }

    /**
     * 미분류 기사 일괄 분류
     * - DRAFT, SUMMARIZED 상태의 기사 중 테마 매핑이 없는 기사 대상
     * - 매칭된 기사의 Article.category도 함께 업데이트
     */
    @Transactional
    fun classifyUnclassifiedArticles(): ClassificationResult {
        val rules = categoryRuleRepository.findAllActiveOrderByPriority()
        if (rules.isEmpty()) {
            log.info("활성 분류 규칙 없음 — 일괄 분류 종료")
            return ClassificationResult(0, 0, 0, emptyMap())
        }

        // 미분류 대상: DRAFT 상태 기사
        val drafts = articleRepository.findDrafts()
        log.info("===== 일괄 분류 시작: ${drafts.size}개 기사, ${rules.size}개 규칙 =====")

        var classified = 0
        var unclassified = 0
        val byTheme = mutableMapOf<String, Int>()

        // 테마 캐시 (이름 + slug)
        val themeCache = mutableMapOf<Long, Pair<String, String>>() // themeId → (name, slug)

        for (article in drafts) {
            val articleId = article.id ?: continue
            var matched = false
            var primaryThemeId: Long? = null

            // 기존 규칙 기반 태그 삭제 (재분류)
            articleThemeRepository.deleteByArticleIdAndTaggedBy(articleId, TaggedBy.RULE)

            val matchedThemes = mutableSetOf<Long>()

            for (rule in rules) {
                if (rule.matches(article.title, article.originalContent, article.channelId)) {
                    if (rule.themeId in matchedThemes) continue
                    if (articleThemeRepository.existsByArticleIdAndThemeId(articleId, rule.themeId)) continue

                    val articleTheme =
                        ArticleTheme.createFromRule(
                            articleId = articleId,
                            themeId = rule.themeId,
                            ruleId = rule.id!!,
                        )
                    articleThemeRepository.save(articleTheme)
                    matchedThemes.add(rule.themeId)

                    // 첫 번째 매칭 = 최고 우선순위 테마
                    if (primaryThemeId == null) {
                        primaryThemeId = rule.themeId
                    }

                    // 매칭 횟수 증가
                    categoryRuleRepository.save(rule.incrementMatchCount())

                    // 테마 이름 조회 (캐시)
                    val (themeName, _) =
                        themeCache.getOrPut(rule.themeId) {
                            val theme = themeRepository.findById(rule.themeId)
                            (theme?.name ?: "알 수 없음") to (theme?.slug ?: "")
                        }
                    byTheme[themeName] = (byTheme[themeName] ?: 0) + 1
                    matched = true
                }
            }

            // 최고 우선순위 매칭 테마 → Article.category 업데이트
            if (primaryThemeId != null) {
                val (_, themeSlug) =
                    themeCache.getOrPut(primaryThemeId) {
                        val theme = themeRepository.findById(primaryThemeId)
                        (theme?.name ?: "알 수 없음") to (theme?.slug ?: "")
                    }
                val newCategory = ArticleCategory.fromThemeSlug(themeSlug)
                if (newCategory != article.category) {
                    articleRepository.save(article.updateCategory(newCategory))
                }
            }

            if (matched) classified++ else unclassified++
        }

        log.info("===== 일괄 분류 완료: 총 ${drafts.size}개 중 ${classified}개 분류, ${unclassified}개 미분류 =====")

        return ClassificationResult(
            totalProcessed = drafts.size,
            classified = classified,
            unclassified = unclassified,
            byTheme = byTheme,
        )
    }

    /**
     * 전체 기사 재분류 (발행 포함 — 백필용)
     * - 모든 상태의 기사를 대상으로 분류 규칙 적용
     * - Article.category도 함께 업데이트
     * - 기존 분류 규칙 → 새 카테고리로 변환하여 실제 사용자 화면에 반영
     */
    @Transactional
    fun reclassifyAllArticles(): ClassificationResult {
        val rules = categoryRuleRepository.findAllActiveOrderByPriority()
        if (rules.isEmpty()) {
            log.info("활성 분류 규칙 없음 — 전체 재분류 종료")
            return ClassificationResult(0, 0, 0, emptyMap())
        }

        val targetStatuses =
            listOf(
                ArticleStatus.DRAFT,
                ArticleStatus.SUMMARIZED,
                ArticleStatus.REVIEW_PENDING,
                ArticleStatus.IN_REVIEW,
                ArticleStatus.PUBLISHED,
                ArticleStatus.ON_HOLD,
            )
        val allArticles = articleRepository.findAllByStatusIn(targetStatuses)
        log.info("===== 전체 재분류 시작: ${allArticles.size}개 기사, ${rules.size}개 규칙 =====")

        var classified = 0
        var unclassified = 0
        val byTheme = mutableMapOf<String, Int>()
        val themeCache = mutableMapOf<Long, Pair<String, String>>()

        for (article in allArticles) {
            val articleId = article.id ?: continue
            var matched = false
            var primaryThemeId: Long? = null

            articleThemeRepository.deleteByArticleIdAndTaggedBy(articleId, TaggedBy.RULE)
            val matchedThemes = mutableSetOf<Long>()

            for (rule in rules) {
                if (rule.matches(article.title, article.originalContent, article.channelId)) {
                    if (rule.themeId in matchedThemes) continue
                    if (articleThemeRepository.existsByArticleIdAndThemeId(articleId, rule.themeId)) continue

                    val articleTheme =
                        ArticleTheme.createFromRule(
                            articleId = articleId,
                            themeId = rule.themeId,
                            ruleId = rule.id!!,
                        )
                    articleThemeRepository.save(articleTheme)
                    matchedThemes.add(rule.themeId)

                    if (primaryThemeId == null) {
                        primaryThemeId = rule.themeId
                    }

                    categoryRuleRepository.save(rule.incrementMatchCount())

                    val (themeName, _) =
                        themeCache.getOrPut(rule.themeId) {
                            val theme = themeRepository.findById(rule.themeId)
                            (theme?.name ?: "알 수 없음") to (theme?.slug ?: "")
                        }
                    byTheme[themeName] = (byTheme[themeName] ?: 0) + 1
                    matched = true
                }
            }

            // 최고 우선순위 매칭 테마 → Article.category 업데이트
            if (primaryThemeId != null) {
                val (_, themeSlug) =
                    themeCache.getOrPut(primaryThemeId) {
                        val theme = themeRepository.findById(primaryThemeId)
                        (theme?.name ?: "알 수 없음") to (theme?.slug ?: "")
                    }
                val newCategory = ArticleCategory.fromThemeSlug(themeSlug)
                if (newCategory != article.category) {
                    articleRepository.save(article.updateCategory(newCategory))
                }
            }

            if (matched) classified++ else unclassified++
        }

        log.info("===== 전체 재분류 완료: 총 ${allArticles.size}개 중 ${classified}개 분류, ${unclassified}개 미분류 =====")

        return ClassificationResult(
            totalProcessed = allArticles.size,
            classified = classified,
            unclassified = unclassified,
            byTheme = byTheme,
        )
    }

    /**
     * 분류 통계 조회
     * - totalClassified: 유니크 기사 수 (article_id 중복 제거)
     * - totalMappings: 전체 테마 매핑 수 (1:N 중복 포함)
     * - byTheme[].classifiedCount: 해당 테마에 매핑된 유니크 기사 수
     */
    @Transactional(readOnly = true)
    fun getClassificationStats(): ClassificationStats {
        val allRules = categoryRuleRepository.findAll()
        val activeRules = allRules.filter { it.isActive }
        val themes = themeRepository.findAllActive()

        val byTheme =
            themes.map { theme ->
                val ruleCount = allRules.count { it.themeId == theme.id }
                val classifiedCount = articleThemeRepository.countByThemeId(theme.id!!)
                ThemeClassificationStat(
                    themeId = theme.id,
                    themeName = theme.name,
                    ruleCount = ruleCount,
                    classifiedCount = classifiedCount,
                )
            }

        // 유니크 분류 기사 수 (COUNT DISTINCT article_id)
        val totalClassified = articleThemeRepository.countDistinctArticleIds()
        // 전체 매핑 수 (1:N 중복 포함 — byTheme 합산)
        val totalMappings = byTheme.sumOf { it.classifiedCount }

        val totalArticles =
            articleRepository.countByStatus(ArticleStatus.DRAFT) +
                articleRepository.countByStatus(ArticleStatus.SUMMARIZED) +
                articleRepository.countByStatus(ArticleStatus.PUBLISHED)

        return ClassificationStats(
            totalRules = allRules.size,
            activeRules = activeRules.size,
            totalClassified = totalClassified,
            unclassifiedArticles = (totalArticles - totalClassified).coerceAtLeast(0),
            totalMappings = totalMappings,
            byTheme = byTheme,
        )
    }
}
