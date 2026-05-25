package com.telenews.domain.theme

/**
 * 소스-테마 매핑 Repository 포트
 */
interface SourceThemeRepository {
    fun findBySourceId(sourceId: Long): List<SourceTheme>

    fun findByThemeId(themeId: Long): List<SourceTheme>

    fun save(sourceTheme: SourceTheme): SourceTheme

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
