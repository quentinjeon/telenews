package com.telenews.domain.article

import java.time.Instant

/**
 * 기사 열람 히스토리 도메인 엔티티
 * - 동일 사용자(viewerId)가 같은 기사를 재열람하면 view_count 증가 + last_viewed_at 갱신
 * - 익명 사용자: localStorage 기반 sessionId
 */
data class ArticleViewHistory(
    val id: Long? = null,
    val articleId: Long,
    val viewerId: String,
    val viewerType: ViewerType = ViewerType.ANONYMOUS,
    val viewCount: Int = 1,
    val firstViewedAt: Instant = Instant.now(),
    val lastViewedAt: Instant = Instant.now(),
    val referrer: ViewReferrer? = null,
) {
    fun incrementView(): ArticleViewHistory =
        copy(
            viewCount = viewCount + 1,
            lastViewedAt = Instant.now(),
        )
}

/**
 * 열람자 유형
 */
enum class ViewerType {
    ADMIN,
    USER,
    ANONYMOUS,
}

/**
 * 열람 유입 경로
 */
enum class ViewReferrer {
    FEED,
    SEARCH,
    DIRECT,
    THEME,
}
