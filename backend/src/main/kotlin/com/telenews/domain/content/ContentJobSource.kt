package com.telenews.domain.content

import java.time.Instant

/**
 * 도메인 엔티티: 콘텐츠 생성 작업에 사용된 article 소스 스냅샷 (N:M 매핑)
 * - articles 데이터가 변경되더라도 생성 당시 상태를 보존하기 위한 스냅샷 패턴
 */
data class ContentJobSource(
    val id: Long? = null,
    val jobId: Long,
    val articleId: Long,

    val articleTitle: String,
    val articleSummary: String,
    /** 선택 당시 원문 발췌 (originalContent 기반, Layer 1/2 증강용) */
    val articleOriginalExcerpt: String? = null,
    val articleContentType: String,
    val articleCategory: String,
    val articleImportance: Double,
    val articleSentiment: String,
    val articlePublishedAt: Instant?,

    val priorityRank: Int = 1,
    val clusterId: String? = null,

    val createdAt: Instant = Instant.now(),
)
