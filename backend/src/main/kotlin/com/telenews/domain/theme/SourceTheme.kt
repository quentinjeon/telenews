package com.telenews.domain.theme

import java.time.Instant

/**
 * 소스-테마 매핑 도메인 엔티티
 * - 뉴스 소스(채널)에 테마를 할당
 * - isPrimary: 해당 소스의 주요 테마 여부
 */
data class SourceTheme(
    val id: Long? = null,
    val sourceId: Long,
    val themeId: Long,
    val isPrimary: Boolean = false,
    val createdAt: Instant = Instant.now(),
)
