package com.telenews.domain.theme

import java.time.Instant

/**
 * 도메인 엔티티: 뉴스 테마/카테고리
 * - 관리자가 커스텀 생성/수정/삭제 가능
 * - 소스(채널)에 매핑하여 해당 소스의 뉴스가 자동으로 테마 분류
 * - 아티클에도 태깅 가능 (AI 자동 + 관리자 수동)
 */
data class Theme(
    val id: Long? = null,
    val name: String,
    val slug: String,
    val description: String?,
    val color: String = "#6B7280",
    val icon: String? = null,
    val displayOrder: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    /**
     * 테마 정보 수정
     */
    fun update(
        name: String? = null,
        slug: String? = null,
        description: String? = null,
        color: String? = null,
        icon: String? = null,
        displayOrder: Int? = null,
    ): Theme =
        copy(
            name = name ?: this.name,
            slug = slug ?: this.slug,
            description = description ?: this.description,
            color = color ?: this.color,
            icon = icon ?: this.icon,
            displayOrder = displayOrder ?: this.displayOrder,
            updatedAt = Instant.now(),
        )

    /**
     * 테마 활성화
     */
    fun activate(): Theme = copy(isActive = true, updatedAt = Instant.now())

    /**
     * 테마 비활성화
     */
    fun deactivate(): Theme = copy(isActive = false, updatedAt = Instant.now())

    companion object {
        /**
         * 새 테마 생성 팩토리 메서드
         */
        fun create(
            name: String,
            slug: String,
            description: String? = null,
            color: String = "#6B7280",
            icon: String? = null,
            displayOrder: Int = 0,
        ): Theme =
            Theme(
                name = name,
                slug = slug.lowercase().replace(Regex("[^a-z0-9-]"), "-"),
                description = description,
                color = color,
                icon = icon,
                displayOrder = displayOrder,
            )
    }
}
