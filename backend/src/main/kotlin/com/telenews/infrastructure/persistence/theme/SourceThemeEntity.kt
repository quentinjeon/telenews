package com.telenews.infrastructure.persistence.theme

import com.telenews.domain.theme.SourceTheme
import jakarta.persistence.*
import java.time.Instant

/**
 * JPA 엔티티: 소스-테마 매핑
 */
@Entity
@Table(
    name = "source_themes",
    uniqueConstraints = [UniqueConstraint(columnNames = ["source_id", "theme_id"])],
)
class SourceThemeEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(name = "source_id", nullable = false)
    val sourceId: Long,
    @Column(name = "theme_id", nullable = false)
    val themeId: Long,
    @Column(name = "is_primary", nullable = false)
    var isPrimary: Boolean = false,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
) {
    fun toDomain(): SourceTheme =
        SourceTheme(
            id = id,
            sourceId = sourceId,
            themeId = themeId,
            isPrimary = isPrimary,
            createdAt = createdAt,
        )

    companion object {
        fun fromDomain(sourceTheme: SourceTheme): SourceThemeEntity =
            SourceThemeEntity(
                id = sourceTheme.id,
                sourceId = sourceTheme.sourceId,
                themeId = sourceTheme.themeId,
                isPrimary = sourceTheme.isPrimary,
                createdAt = sourceTheme.createdAt,
            )
    }
}
