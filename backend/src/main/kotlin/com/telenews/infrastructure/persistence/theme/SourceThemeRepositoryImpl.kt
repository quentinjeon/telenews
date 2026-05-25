package com.telenews.infrastructure.persistence.theme

import com.telenews.domain.theme.SourceTheme
import com.telenews.domain.theme.SourceThemeRepository
import org.springframework.stereotype.Repository

/**
 * SourceThemeRepository 포트 구현체
 */
@Repository
class SourceThemeRepositoryImpl(
    private val sourceThemeJpaRepository: SourceThemeJpaRepository,
) : SourceThemeRepository {
    override fun findBySourceId(sourceId: Long): List<SourceTheme> = sourceThemeJpaRepository.findBySourceId(sourceId).map { it.toDomain() }

    override fun findByThemeId(themeId: Long): List<SourceTheme> = sourceThemeJpaRepository.findByThemeId(themeId).map { it.toDomain() }

    override fun save(sourceTheme: SourceTheme): SourceTheme {
        val entity = SourceThemeEntity.fromDomain(sourceTheme)
        return sourceThemeJpaRepository.save(entity).toDomain()
    }

    override fun deleteBySourceIdAndThemeId(
        sourceId: Long,
        themeId: Long,
    ) = sourceThemeJpaRepository.deleteBySourceIdAndThemeId(sourceId, themeId)

    override fun deleteAllBySourceId(sourceId: Long) = sourceThemeJpaRepository.deleteAllBySourceId(sourceId)

    override fun existsBySourceIdAndThemeId(
        sourceId: Long,
        themeId: Long,
    ): Boolean = sourceThemeJpaRepository.existsBySourceIdAndThemeId(sourceId, themeId)
}
