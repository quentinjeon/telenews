package com.telenews.infrastructure.persistence.theme

import com.telenews.domain.theme.Theme
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 뉴스 테마/카테고리
 */
@Entity
@Table(name = "themes")
class ThemeEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false, unique = true, length = 100)
    var name: String,
    @Column(nullable = false, unique = true, length = 100)
    var slug: String,
    @Column(columnDefinition = "TEXT")
    var description: String? = null,
    @Column(nullable = false, length = 7)
    var color: String = "#6B7280",
    @Column(length = 50)
    var icon: String? = null,
    @Column(name = "display_order", nullable = false)
    var displayOrder: Int = 0,
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): Theme =
        Theme(
            id = id,
            name = name,
            slug = slug,
            description = description,
            color = color,
            icon = icon,
            displayOrder = displayOrder,
            isActive = isActive,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(theme: Theme): ThemeEntity =
            ThemeEntity(
                id = theme.id,
                name = theme.name,
                slug = theme.slug,
                description = theme.description,
                color = theme.color,
                icon = theme.icon,
                displayOrder = theme.displayOrder,
                isActive = theme.isActive,
                createdAt = theme.createdAt,
                updatedAt = theme.updatedAt,
            )
    }
}
