package com.telenews.domain.article

/**
 * 아티클 상태 열거형
 */
enum class ArticleStatus {
    DRAFT,       // 초안 (AI 처리 전)
    SUMMARIZED,  // AI 요약 완료
    PUBLISHED,   // 발행됨
    ARCHIVED,    // 보관됨
    ;

    fun isPublished(): Boolean = this == PUBLISHED
    fun canPublish(): Boolean = this == SUMMARIZED
}
