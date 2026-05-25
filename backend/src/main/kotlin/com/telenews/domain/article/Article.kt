package com.telenews.domain.article

import com.telenews.domain.channel.ChannelLicensePolicy
import com.telenews.domain.channel.LicenseTier
import com.telenews.domain.channel.SourceType
import com.telenews.domain.common.DomainException
import com.telenews.domain.embedding.EmbeddingStatus
import java.time.Instant

/**
 * 도메인 엔티티: 통합 콘텐츠 아티클
 * - 뉴스/공시/리서치 등 모든 콘텐츠를 통합 관리
 * - AI 요약/분석 파이프라인의 대상
 * - 순수 Kotlin, 외부 의존성 없음
 */
data class Article(
    val id: Long? = null,
    val rawMessageId: Long? = null,
    val channelId: Long,
    val sourceType: SourceType = SourceType.TELEGRAM,
    val contentType: ContentType = ContentType.NEWS,
    val contentHash: String? = null,
    val title: String,
    val summary: String,
    /** AI 파이프라인에 사용되는 최종 본문 (fullContent 우선, 없으면 rssDescription) */
    val originalContent: String,
    /** RSS 피드 원본 description/요약 (불변 원본 보존) */
    val rssDescription: String? = null,
    /** 전문 수집 결과 — content:encoded 또는 웹 스크래핑 */
    val fullContent: String? = null,
    /** 콘텐츠 수집 출처 */
    val contentSource: ContentSource = ContentSource.LEGACY,
    /** originalContent 글자 수 (품질 모니터링) */
    val contentLength: Int = 0,
    val originalUrl: String? = null,
    val author: String? = null,
    val thumbnailUrl: String? = null,
    val keywords: List<String> = emptyList(),
    val category: ArticleCategory = ArticleCategory.OTHERS,
    val importanceScore: Double = 0.0,
    val sentiment: Sentiment = Sentiment.NEUTRAL,
    val status: ArticleStatus = ArticleStatus.DRAFT,
    val reviewedBy: String? = null,
    val reviewedAt: Instant? = null,
    val rejectReason: String? = null,
    val editorNote: String? = null,
    val publishedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
    /** 총 조회수 */
    val viewCount: Int = 0,
    /** 발행 주체 (AUTO, SEMI_AUTO, MANUAL) */
    val publishedBy: PublishedBy = PublishedBy.MANUAL,
    /** 피드 노출 점수 (랭킹용) */
    val feedScore: Double = 0.0,
    /** 분류 신뢰도 (0.0~1.0) — Phase 4.9 하이브리드 분류 */
    val categoryConfidence: Double = 0.0,
    /** 분류 결정 주체 — RULE/EMBEDDING/HYBRID/AI/ADMIN_MANUAL/NONE */
    val classifiedBy: String = "NONE",
    /** 분류 실행 시각 */
    val classifiedAt: Instant? = null,
    /** 소속 클러스터 ID (Phase 4.8 클러스터링, articles.cluster_id) — DB_CLEAN_ARCH_AUDIT.md §2.2 */
    val clusterId: Long? = null,
    /** 임베딩 처리 상태 (articles.embedding_status) — DB_CLEAN_ARCH_AUDIT.md §2.2 */
    val embeddingStatus: EmbeddingStatus = EmbeddingStatus.PENDING,
) {
    /**
     * AI 요약 결과 적용
     */
    fun applySummary(
        title: String,
        summary: String,
        keywords: List<String>,
        category: ArticleCategory,
        importanceScore: Double,
        sentiment: Sentiment,
    ): Article =
        copy(
            title = title,
            summary = summary,
            keywords = keywords,
            category = category,
            importanceScore = importanceScore.coerceIn(0.0, 1.0),
            sentiment = sentiment,
            status = ArticleStatus.SUMMARIZED,
            updatedAt = Instant.now(),
        )

    /**
     * 검토 대기로 전환 (AI 요약 후 자동 전환, DRAFT에서도 가능)
     */
    fun submitForReview(): Article {
        if (status != ArticleStatus.SUMMARIZED && status != ArticleStatus.DRAFT) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0,
                status.name,
                ArticleStatus.REVIEW_PENDING.name,
            )
        }
        return copy(
            status = ArticleStatus.REVIEW_PENDING,
            updatedAt = Instant.now(),
        )
    }

    /**
     * 검토 시작 (어드민이 검토 시작)
     */
    fun startReview(reviewer: String): Article {
        if (!status.canReview()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0,
                status.name,
                ArticleStatus.IN_REVIEW.name,
            )
        }
        return copy(
            status = ArticleStatus.IN_REVIEW,
            reviewedBy = reviewer,
            updatedAt = Instant.now(),
        )
    }

    /**
     * 아티클 발행 (수동 — 뉴스)
     */
    fun publish(): Article {
        if (status.isPublished()) {
            throw DomainException.ArticleAlreadyPublished(id ?: 0)
        }
        if (!status.canPublish()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0,
                status.name,
                ArticleStatus.PUBLISHED.name,
            )
        }
        return copy(
            status = ArticleStatus.PUBLISHED,
            publishedAt = Instant.now(),
            reviewedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
    }

    /**
     * 자동 발행 (공시 HIGH / 리서치)
     * - AI 요약 후 중요도 HIGH 공시 또는 리서치는 큐레이션 스킵
     */
    fun autoPublish(): Article {
        if (!status.canAutoPublish()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0,
                status.name,
                ArticleStatus.AUTO_PUBLISHED.name,
            )
        }
        return copy(
            status = ArticleStatus.AUTO_PUBLISHED,
            publishedBy = PublishedBy.AUTO,
            publishedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
    }

    /**
     * 뉴스 기사 자동 발행 (RSS NEWS_OUTLET)
     * - 자동 발행 규칙 엔진에 의해 트리거
     */
    fun autoPublishNews(): Article {
        if (!status.canAutoPublish()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0,
                status.name,
                ArticleStatus.AUTO_PUBLISHED.name,
            )
        }
        return copy(
            status = ArticleStatus.AUTO_PUBLISHED,
            publishedBy = PublishedBy.AUTO,
            publishedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
    }

    /**
     * 조회수 증가
     */
    fun incrementViewCount(): Article =
        copy(
            viewCount = viewCount + 1,
            updatedAt = Instant.now(),
        )

    /**
     * 피드 랭킹 점수 계산 및 업데이트
     * score = (importanceScore * 0.4) + (recencyScore * 0.3) + (viewScore * 0.2) + (sourceReliability * 0.1)
     * @param maxViewCount 전체 기사 중 최대 조회수 (정규화용)
     * @param sourceReliabilityScore 소스 신뢰도 점수
     */
    fun computeFeedScore(
        maxViewCount: Int,
        sourceReliabilityScore: Double,
    ): Article {
        val now = java.time.Instant.now()
        val publishedInstant = publishedAt ?: createdAt
        val ageHours =
            java.time.Duration
                .between(publishedInstant, now)
                .toHours()
        val recencyScore =
            when {
                ageHours <= 24 -> 1.0
                ageHours <= 48 -> 0.5
                else -> 0.2
            }
        val viewScore =
            if (maxViewCount > 0) {
                Math.log((viewCount + 1).toDouble()) / Math.log((maxViewCount + 1).toDouble())
            } else {
                0.0
            }

        val computed = (importanceScore * 0.4) + (recencyScore * 0.3) + (viewScore * 0.2) + (sourceReliabilityScore * 0.1)
        return copy(feedScore = computed.coerceIn(0.0, 1.0))
    }

    /**
     * 자동 발행 대상인지 판단
     * - DISCLOSURE: 중요도 HIGH (0.8 이상)
     * - RESEARCH: 항상 자동 발행
     */
    fun shouldAutoPublish(): Boolean =
        when (contentType) {
            ContentType.DISCLOSURE -> importanceScore >= AUTO_PUBLISH_IMPORTANCE_THRESHOLD
            ContentType.RESEARCH -> true
            ContentType.NEWS -> false
        }

    /**
     * 반려
     */
    fun reject(
        reason: String,
        reviewer: String,
    ): Article {
        if (!status.canReject()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0,
                status.name,
                ArticleStatus.REJECTED.name,
            )
        }
        return copy(
            status = ArticleStatus.REJECTED,
            rejectReason = reason,
            reviewedBy = reviewer,
            reviewedAt = Instant.now(),
            updatedAt = Instant.now(),
        )
    }

    /**
     * 보류
     */
    fun putOnHold(note: String? = null): Article {
        if (!status.canHold()) {
            throw DomainException.InvalidArticleTransition(
                id ?: 0,
                status.name,
                ArticleStatus.ON_HOLD.name,
            )
        }
        return copy(
            status = ArticleStatus.ON_HOLD,
            editorNote = note ?: editorNote,
            updatedAt = Instant.now(),
        )
    }

    /**
     * 편집자 노트 업데이트
     */
    fun updateEditorNote(note: String): Article =
        copy(
            editorNote = note,
            updatedAt = Instant.now(),
        )

    /**
     * 제목/요약 수정 (큐레이션 중 편집)
     */
    fun editContent(
        title: String? = null,
        summary: String? = null,
        category: ArticleCategory? = null,
    ): Article =
        copy(
            title = title ?: this.title,
            summary = summary ?: this.summary,
            category = category ?: this.category,
            updatedAt = Instant.now(),
        )

    /**
     * 분류 규칙 기반 카테고리 업데이트
     * - 가장 높은 우선순위의 매칭된 테마 slug를 기반으로 결정
     */
    fun updateCategory(newCategory: ArticleCategory): Article =
        copy(
            category = newCategory,
            updatedAt = Instant.now(),
        )

    /**
     * 하이브리드 분류 결과 적용 (Phase 4.9)
     */
    fun applyClassification(
        newCategory: ArticleCategory,
        confidence: Double,
        classifiedBy: String,
    ): Article =
        copy(
            category = newCategory,
            categoryConfidence = confidence.coerceIn(0.0, 1.0),
            classifiedBy = classifiedBy,
            classifiedAt = Instant.now(),
            updatedAt = Instant.now(),
        )

    /**
     * 보관 처리
     */
    fun archive(): Article =
        copy(
            status = ArticleStatus.ARCHIVED,
            updatedAt = Instant.now(),
        )

    /**
     * 중요도가 높은 아티클인지 확인
     */
    fun isHighImportance(): Boolean = importanceScore >= HIGH_IMPORTANCE_THRESHOLD

    companion object {
        const val HIGH_IMPORTANCE_THRESHOLD = 0.7
        const val AUTO_PUBLISH_IMPORTANCE_THRESHOLD = 0.8

        /**
         * 원본 메시지로부터 초안 아티클 생성 (텔레그램)
         */
        fun createDraft(
            rawMessageId: Long,
            channelId: Long,
            originalContent: String,
        ): Article =
            Article(
                rawMessageId = rawMessageId,
                channelId = channelId,
                title = "",
                summary = "",
                originalContent = originalContent,
                sourceType = SourceType.TELEGRAM,
                contentType = ContentType.NEWS,
                status = ArticleStatus.DRAFT,
            )

        /**
         * RSS 뉴스로부터 초안 아티클 생성. [policy]에 따라 본문/이미지를 마스킹한다.
         *
         * @param rssDescription RSS 피드 원본 요약
         * @param fullContent 웹 스크래핑 또는 content:encoded 전문 (없으면 null)
         * @param contentSource 콘텐츠 수집 출처
         * @param policy 채널 저작권 정책 (필수)
         */
        fun createFromRss(
            channelId: Long,
            title: String,
            rssDescription: String,
            fullContent: String? = null,
            contentSource: ContentSource = ContentSource.RSS_FEED,
            originalUrl: String,
            author: String? = null,
            thumbnailUrl: String? = null,
            policy: ChannelLicensePolicy = ChannelLicensePolicy.DEFAULT,
        ): Article {
            require(policy.allowsCollection()) {
                "Channel licensePolicy=BLOCKED: 수집 불가 (channelId=$channelId)"
            }

            // 1) 본문 결정 — tier별 마스킹
            val effectiveFullContent = if (policy.storesFullContent()) fullContent else null
            val storedQuote =
                when {
                    policy.tier == LicenseTier.HEADLINE_ONLY -> ""
                    rssDescription.length <= policy.maxQuoteChars -> rssDescription
                    else -> rssDescription.take(policy.maxQuoteChars)
                }
            val bestContent =
                effectiveFullContent?.takeIf { it.isNotBlank() }
                    ?: storedQuote.ifBlank { title }

            // 2) 이미지 마스킹
            val effectiveThumbnail = if (policy.allowImageStorage) thumbnailUrl else null

            // 3) ContentSource 강등 (저장한 내용이 본문 전문이 아니라면 RSS_FEED로 표기)
            val effectiveSource =
                when {
                    effectiveFullContent != null -> contentSource
                    else -> ContentSource.RSS_FEED
                }

            return Article(
                channelId = channelId,
                title = title,
                summary = "",
                originalContent = bestContent,
                rssDescription = if (policy.tier == LicenseTier.HEADLINE_ONLY) null else storedQuote,
                fullContent = effectiveFullContent,
                contentSource = effectiveSource,
                contentLength = bestContent.length,
                originalUrl = originalUrl,
                author = author,
                thumbnailUrl = effectiveThumbnail,
                sourceType = SourceType.NEWS_OUTLET,
                contentType = ContentType.NEWS,
                status = ArticleStatus.DRAFT,
            )
        }

        /**
         * DART 공시로부터 초안 아티클 생성
         */
        fun createFromDisclosure(
            channelId: Long,
            title: String,
            content: String,
            originalUrl: String,
            contentHash: String? = null,
        ): Article =
            Article(
                channelId = channelId,
                title = title,
                summary = "",
                originalContent = content,
                originalUrl = originalUrl,
                contentHash = contentHash,
                sourceType = SourceType.DART,
                contentType = ContentType.DISCLOSURE,
                status = ArticleStatus.DRAFT,
            )
    }
}

/**
 * 감성 분석 결과
 */
enum class Sentiment(
    val displayName: String,
) {
    POSITIVE("긍정"),
    NEGATIVE("부정"),
    NEUTRAL("중립"),
    ;

    companion object {
        fun fromString(value: String): Sentiment = entries.find { it.name.equals(value, ignoreCase = true) } ?: NEUTRAL
    }
}
