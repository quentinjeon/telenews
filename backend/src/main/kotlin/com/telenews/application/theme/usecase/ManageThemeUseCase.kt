package com.telenews.application.theme.usecase

import com.telenews.application.theme.dto.*
import com.telenews.domain.channel.ChannelRepository
import com.telenews.domain.common.DomainException
import com.telenews.domain.theme.*
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 테마/카테고리 관리 UseCase
 * - 테마 CRUD
 * - 소스-테마 매핑
 */
@Service
class ManageThemeUseCase(
    private val themeRepository: ThemeRepository,
    private val sourceThemeRepository: SourceThemeRepository,
    private val channelRepository: ChannelRepository,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 전체 테마 목록 조회
     */
    @Transactional(readOnly = true)
    fun getAllThemes(): List<ThemeResponse> =
        themeRepository.findAll().map { theme ->
            val sourceCount = sourceThemeRepository.findByThemeId(theme.id!!).size
            ThemeResponse.from(theme, sourceCount)
        }

    /**
     * 활성 테마만 조회
     */
    @Transactional(readOnly = true)
    fun getActiveThemes(): List<ThemeResponse> =
        themeRepository.findAllActive().map { theme ->
            val sourceCount = sourceThemeRepository.findByThemeId(theme.id!!).size
            ThemeResponse.from(theme, sourceCount)
        }

    /**
     * 테마 상세 조회
     */
    @Transactional(readOnly = true)
    fun getThemeById(id: Long): ThemeResponse {
        val theme =
            themeRepository.findById(id)
                ?: throw DomainException.ThemeNotFound(id)
        val sourceCount = sourceThemeRepository.findByThemeId(theme.id!!).size
        return ThemeResponse.from(theme, sourceCount)
    }

    /**
     * 소스에 매핑된 테마 목록 조회
     */
    @Transactional(readOnly = true)
    fun getThemesBySourceId(sourceId: Long): List<ThemeResponse> = themeRepository.findBySourceId(sourceId).map { ThemeResponse.from(it) }

    /**
     * 테마 생성
     */
    @Transactional
    fun createTheme(command: CreateThemeCommand): ThemeResponse {
        if (themeRepository.existsByName(command.name)) {
            throw DomainException.ThemeAlreadyExists(command.name)
        }
        if (themeRepository.existsBySlug(command.slug)) {
            throw DomainException.ThemeSlugAlreadyExists(command.slug)
        }

        val theme =
            Theme.create(
                name = command.name,
                slug = command.slug,
                description = command.description,
                color = command.color,
                icon = command.icon,
                displayOrder = command.displayOrder,
            )

        val saved = themeRepository.save(theme)
        log.info("테마 생성 완료: ${saved.name} (${saved.slug})")
        return ThemeResponse.from(saved)
    }

    /**
     * 테마 수정
     */
    @Transactional
    fun updateTheme(
        id: Long,
        command: UpdateThemeCommand,
    ): ThemeResponse {
        val theme =
            themeRepository.findById(id)
                ?: throw DomainException.ThemeNotFound(id)

        // 이름 중복 체크 (다른 테마와)
        if (command.name != null && command.name != theme.name && themeRepository.existsByName(command.name)) {
            throw DomainException.ThemeAlreadyExists(command.name)
        }
        if (command.slug != null && command.slug != theme.slug && themeRepository.existsBySlug(command.slug)) {
            throw DomainException.ThemeSlugAlreadyExists(command.slug)
        }

        val updated =
            theme.update(
                name = command.name,
                slug = command.slug,
                description = command.description,
                color = command.color,
                icon = command.icon,
                displayOrder = command.displayOrder,
            )

        val saved = themeRepository.save(updated)
        return ThemeResponse.from(saved)
    }

    /**
     * 테마 활성화/비활성화 토글
     */
    @Transactional
    fun toggleThemeActive(id: Long): ThemeResponse {
        val theme =
            themeRepository.findById(id)
                ?: throw DomainException.ThemeNotFound(id)

        val toggled = if (theme.isActive) theme.deactivate() else theme.activate()
        val saved = themeRepository.save(toggled)
        return ThemeResponse.from(saved)
    }

    /**
     * 테마 삭제
     */
    @Transactional
    fun deleteTheme(id: Long) {
        if (themeRepository.findById(id) == null) {
            throw DomainException.ThemeNotFound(id)
        }
        themeRepository.deleteById(id)
        log.info("테마 삭제 완료: id=$id")
    }

    /**
     * 소스에 테마 할당 (기존 매핑 전체 교체)
     */
    @Transactional
    fun assignThemesToSource(
        sourceId: Long,
        command: AssignThemeCommand,
    ) {
        // 소스 존재 확인
        channelRepository.findById(sourceId)
            ?: throw DomainException.ChannelNotFound(sourceId)

        // 기존 매핑 삭제
        sourceThemeRepository.deleteAllBySourceId(sourceId)

        // 새 매핑 생성
        command.themeIds.forEach { themeId ->
            themeRepository.findById(themeId)
                ?: throw DomainException.ThemeNotFound(themeId)

            val sourceTheme =
                SourceTheme(
                    sourceId = sourceId,
                    themeId = themeId,
                    isPrimary = themeId == command.primaryThemeId,
                )
            sourceThemeRepository.save(sourceTheme)
        }

        log.info("소스 테마 할당 완료: sourceId=$sourceId, themeIds=${command.themeIds}")
    }
}
