package com.telenews.infrastructure.persistence.theme

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query

/**
 * Spring Data JPA Repository: 테마
 */
interface ThemeJpaRepository : JpaRepository<ThemeEntity, Long> {
    fun findBySlug(slug: String): ThemeEntity?

    fun findAllByIsActiveTrueOrderByDisplayOrderAsc(): List<ThemeEntity>

    fun findAllByOrderByDisplayOrderAsc(): List<ThemeEntity>

    fun existsByName(name: String): Boolean

    fun existsBySlug(slug: String): Boolean

    @Query(
        "SELECT t FROM ThemeEntity t JOIN SourceThemeEntity st ON t.id = st.themeId WHERE st.sourceId = :sourceId ORDER BY t.displayOrder",
    )
    fun findBySourceId(sourceId: Long): List<ThemeEntity>
}
