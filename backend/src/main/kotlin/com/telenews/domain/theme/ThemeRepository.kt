package com.telenews.domain.theme

/**
 * 테마 Repository 포트 (인터페이스)
 * - 도메인 레이어에 정의, 인프라 레이어에서 구현
 */
interface ThemeRepository {
    fun findById(id: Long): Theme?

    fun findBySlug(slug: String): Theme?

    fun findAll(): List<Theme>

    fun findAllActive(): List<Theme>

    fun findBySourceId(sourceId: Long): List<Theme>

    fun save(theme: Theme): Theme

    fun deleteById(id: Long)

    fun existsByName(name: String): Boolean

    fun existsBySlug(slug: String): Boolean
}
