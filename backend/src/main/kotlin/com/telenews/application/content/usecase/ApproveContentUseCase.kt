package com.telenews.application.content.usecase

import com.telenews.application.content.dto.*
import com.telenews.domain.common.DomainException
import com.telenews.domain.content.GeneratedContentRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 생성된 콘텐츠 승인/반려 유즈케이스
 *
 * ※ Prompt Layer 미사용 — 이 단계에서는 AI를 호출하지 않음
 *
 * 콘텐츠는 이미 CreateContentJobUseCase에서 Layer 1+2를 통해 생성 완료된 상태이며,
 * 이 유즈케이스는 관리자의 검토 결과(승인/반려/편집)를 status로 기록하는 역할만 함:
 *   DRAFT → APPROVED  (승인, approve)
 *   DRAFT → REJECTED  (반려, reject)
 *   DRAFT → DRAFT     (내용 수정, edit — status 유지)
 */
@Service
class ApproveContentUseCase(
    private val contentRepository: GeneratedContentRepository,
) {
    @Transactional
    fun approve(request: ApproveContentRequest): GeneratedContentResponse {
        val content =
            contentRepository.findById(request.contentId)
                ?: throw DomainException.GeneratedContentNotFound(request.contentId)
        val approved = contentRepository.save(content.approve(request.approverId))
        return GeneratedContentResponse.from(approved)
    }

    @Transactional
    fun reject(request: RejectContentRequest): GeneratedContentResponse {
        val content =
            contentRepository.findById(request.contentId)
                ?: throw DomainException.GeneratedContentNotFound(request.contentId)
        val rejected = contentRepository.save(content.reject(request.reason))
        return GeneratedContentResponse.from(rejected)
    }

    @Transactional
    fun editContent(request: EditContentRequest): GeneratedContentResponse {
        val content =
            contentRepository.findById(request.contentId)
                ?: throw DomainException.GeneratedContentNotFound(request.contentId)
        val edited = contentRepository.save(content.edit(request.editedBody))
        return GeneratedContentResponse.from(edited)
    }

    /**
     * 생성 콘텐츠 Soft Delete (deleted_at 타임스탬프 기록)
     * - handoff §4.2 followup-content-edit-method (DEV-STAB-PHASE4-002)
     * - 하드 삭제 미제공 — `deleted_at IS NULL` 필터링은 Repository 의 `findAllActive` 에서 처리
     */
    @Transactional
    fun softDelete(contentId: Long): GeneratedContentResponse {
        val content =
            contentRepository.findById(contentId)
                ?: throw DomainException.GeneratedContentNotFound(contentId)
        val deleted = contentRepository.save(content.softDelete())
        return GeneratedContentResponse.from(deleted)
    }

    @Transactional(readOnly = true)
    fun getContents(
        page: Int,
        size: Int,
        statusFilter: String?,
    ): List<GeneratedContentResponse> {
        val status =
            statusFilter?.let {
                com.telenews.domain.content.ContentStatus
                    .fromString(it)
            }
        return contentRepository
            .findAllActive(page, size, status)
            .map { GeneratedContentResponse.from(it) }
    }

    @Transactional(readOnly = true)
    fun getContentById(contentId: Long): GeneratedContentResponse {
        val content =
            contentRepository.findById(contentId)
                ?: throw DomainException.GeneratedContentNotFound(contentId)
        return GeneratedContentResponse.from(content)
    }
}
