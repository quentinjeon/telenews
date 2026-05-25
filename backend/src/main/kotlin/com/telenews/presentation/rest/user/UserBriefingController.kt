package com.telenews.presentation.rest.user

import com.telenews.domain.briefing.Brief
import com.telenews.domain.briefing.BriefRepository
import com.telenews.infrastructure.security.UserPrincipal
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.Instant
import java.time.LocalDate

/**
 * 사용자 Brief 인박스 API.
 *
 *   GET /api/v1/users/me/briefings?limit=20 — 최근 N개 (SENT 우선)
 *
 * 백엔드는 user_id 강제 — JWT 의 userId 만 조회 가능. tenancy 격리.
 *
 * 프론트 `/me` 인박스 페이지가 useBriefings() 훅으로 호출.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D7
 *      Docs/prd/20260525-roles-and-tenancy-prd.md §4 (per-user 격리)
 */
@Tag(name = "User Briefings", description = "사용자 Brief 인박스 (본인 데이터만)")
@RestController
@RequestMapping("/api/v1/users/me/briefings")
class UserBriefingController(
    private val briefRepository: BriefRepository,
) {

    @Operation(summary = "내 Brief 최근 N개")
    @GetMapping
    fun list(
        @AuthenticationPrincipal principal: UserPrincipal,
        @RequestParam(defaultValue = "20") limit: Int,
    ): ResponseEntity<ApiResponse<List<BriefInboxDto>>> {
        val items = briefRepository
            .findRecentByUserId(principal.requireUserId(), limit.coerceIn(1, 100))
            .map { BriefInboxDto.from(it) }
        return ResponseEntity.ok(ApiResponse.success(items))
    }

    @Operation(summary = "단건 조회 (본인 brief만)")
    @GetMapping("/{id}")
    fun get(
        @AuthenticationPrincipal principal: UserPrincipal,
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<BriefInboxDto>> {
        val userId = principal.requireUserId()
        val brief = briefRepository.findById(id)
        if (brief == null || brief.userId != userId) {
            return ResponseEntity.ok(ApiResponse.error("NOT_FOUND", "brief not found"))
        }
        return ResponseEntity.ok(ApiResponse.success(BriefInboxDto.from(brief)))
    }

    data class BriefInboxDto(
        val id: Long,
        val briefingDate: LocalDate,
        val briefingType: String,
        val deliveryStatus: String,
        val title: String,
        val content: String,
        val shareToken: String?,
        val sentAt: Instant?,
        val createdAt: Instant,
    ) {
        companion object {
            fun from(b: Brief) = BriefInboxDto(
                id = b.id ?: -1,
                briefingDate = b.briefingDate,
                briefingType = b.briefingType.name,
                deliveryStatus = b.deliveryStatus.name,
                title = b.title,
                content = b.content,
                shareToken = b.shareToken,
                sentAt = b.sentAt,
                createdAt = b.createdAt,
            )
        }
    }
}
