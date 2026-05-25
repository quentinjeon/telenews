package com.telenews.application.theme.dto

import com.telenews.domain.theme.Theme
import java.time.Instant

/**
 * 테마 응답 DTO
 */
data class ThemeResponse(
    val id: Long,
    val name: String,
    val slug: String,
    val description: String?,
    val color: String,
    val icon: String?,
    val displayOrder: Int,
    val isActive: Boolean,
    val sourceCount: Int = 0,
    val createdAt: Instant,
) {
    companion object {
        fun from(
            theme: Theme,
            sourceCount: Int = 0,
        ): ThemeResponse =
            ThemeResponse(
                id = theme.id ?: 0,
                name = theme.name,
                slug = theme.slug,
                description = theme.description,
                color = theme.color,
                icon = theme.icon,
                displayOrder = theme.displayOrder,
                isActive = theme.isActive,
                sourceCount = sourceCount,
                createdAt = theme.createdAt,
            )
    }
}

/**
 * 테마 생성 요청 DTO
 */
data class CreateThemeCommand(
    val name: String,
    val slug: String,
    val description: String? = null,
    val color: String = "#6B7280",
    val icon: String? = null,
    val displayOrder: Int = 0,
)

/**
 * 테마 수정 요청 DTO
 */
data class UpdateThemeCommand(
    val name: String? = null,
    val slug: String? = null,
    val description: String? = null,
    val color: String? = null,
    val icon: String? = null,
    val displayOrder: Int? = null,
)

/**
 * 소스-테마 매핑 요청 DTO
 */
data class AssignThemeCommand(
    val themeIds: List<Long>,
    val primaryThemeId: Long? = null,
)

/**
 * RSS URL 검증 결과 DTO
 */
data class RssValidationResult(
    val valid: Boolean,
    val url: String,
    val title: String? = null,
    val description: String? = null,
    val itemCount: Int = 0,
    val sampleItems: List<RssSampleItem> = emptyList(),
    val errorMessage: String? = null,
)

/**
 * RSS 피드 샘플 아이템
 */
data class RssSampleItem(
    val title: String,
    val link: String?,
    val publishedAt: String?,
)
