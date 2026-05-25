package com.telenews.infrastructure.persistence.theme

import org.springframework.data.jpa.repository.JpaRepository

/**
 * Spring Data JPA Repository: 소스-테마 매핑
 */
interface SourceThemeJpaRepository : JpaRepository<SourceThemeEntity, Long> {
    fun findBySourceId(sourceId: Long): List<SourceThemeEntity>

    fun findByThemeId(themeId: Long): List<SourceThemeEntity>

    fun findBySourceIdAndThemeId(
        sourceId: Long,
        themeId: Long,
    ): SourceThemeEntity?

    fun deleteBySourceIdAndThemeId(
        sourceId: Long,
        themeId: Long,
    )

    fun deleteAllBySourceId(sourceId: Long)

    fun existsBySourceIdAndThemeId(
        sourceId: Long,
        themeId: Long,
    ): Boolean
}
