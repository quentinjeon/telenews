package com.telenews.infrastructure.persistence.theme

import com.telenews.domain.theme.Theme
import com.telenews.domain.theme.ThemeRepository
import org.springframework.stereotype.Repository

/**
 * ThemeRepository 포트 구현체
 */
@Repository
class ThemeRepositoryImpl(
    private val themeJpaRepository: ThemeJpaRepository,
) : ThemeRepository {

    override fun findById(id: Long): Theme? =
        themeJpaRepository.findById(id).orElse(null)?.toDomain()

    override fun findBySlug(slug: String): Theme? =
        themeJpaRepository.findBySlug(slug)?.toDomain()

    override fun findAll(): List<Theme> =
        themeJpaRepository.findAllByOrderByDisplayOrderAsc().map { it.toDomain() }

    override fun findAllActive(): List<Theme> =
        themeJpaRepository.findAllByIsActiveTrueOrderByDisplayOrderAsc().map { it.toDomain() }

    override fun findBySourceId(sourceId: Long): List<Theme> =
        themeJpaRepository.findBySourceId(sourceId).map { it.toDomain() }

    override fun save(theme: Theme): Theme {
        val entity = ThemeEntity.fromDomain(theme)
        return themeJpaRepository.save(entity).toDomain()
    }

    override fun deleteById(id: Long) =
        themeJpaRepository.deleteById(id)

    override fun existsByName(name: String): Boolean =
        themeJpaRepository.existsByName(name)

    override fun existsBySlug(slug: String): Boolean =
        themeJpaRepository.existsBySlug(slug)
}
