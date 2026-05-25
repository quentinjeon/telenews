package com.telenews.presentation.rest.channel

import com.telenews.application.channel.dto.ChannelResponse
import com.telenews.application.channel.dto.CreateChannelCommand
import com.telenews.application.channel.dto.CreateNewsOutletCommand
import com.telenews.application.channel.dto.UpdateChannelCommand
import com.telenews.application.channel.dto.UpdateLicensePolicyCommand
import com.telenews.application.channel.usecase.ManageChannelUseCase
import com.telenews.application.theme.dto.RssValidationResult
import com.telenews.domain.channel.SourceType
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * 채널/뉴스소스 관리 REST API
 */
@Tag(name = "Channels", description = "채널/뉴스소스 관리 API")
@RestController
@RequestMapping("/api/v1/channels")
class ChannelController(
    private val manageChannelUseCase: ManageChannelUseCase,
) {
    @Operation(summary = "전체 채널/소스 목록 조회")
    @GetMapping
    fun getChannels(
        @RequestParam(required = false) sourceType: String?,
    ): ResponseEntity<ApiResponse<List<ChannelResponse>>> {
        val result =
            if (sourceType != null) {
                manageChannelUseCase.getChannelsBySourceType(SourceType.fromString(sourceType))
            } else {
                manageChannelUseCase.getAllChannels()
            }
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널/소스 상세 조회")
    @GetMapping("/{id}")
    fun getChannel(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.getChannelById(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "텔레그램 채널 등록")
    @PostMapping
    fun createChannel(
        @RequestBody command: CreateChannelCommand,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.createChannel(command)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result))
    }

    @Operation(summary = "신문사/RSS 소스 등록")
    @PostMapping("/news-outlets")
    fun createNewsOutlet(
        @RequestBody command: CreateNewsOutletCommand,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.createNewsOutlet(command)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result))
    }

    @Operation(summary = "RSS URL 유효성 검증 + 미리보기")
    @PostMapping("/validate-rss")
    fun validateRssUrl(
        @RequestBody request: Map<String, String>,
    ): ResponseEntity<ApiResponse<RssValidationResult>> {
        val url =
            request["url"] ?: return ResponseEntity
                .badRequest()
                .body(ApiResponse.success(RssValidationResult(valid = false, url = "", errorMessage = "URL이 필요합니다")))

        val result = manageChannelUseCase.validateRssUrl(url)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널/소스 정보 수정")
    @PutMapping("/{id}")
    fun updateChannel(
        @PathVariable id: Long,
        @RequestBody command: UpdateChannelCommand,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.updateChannel(id, command)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널/소스 활성화")
    @PatchMapping("/{id}/activate")
    fun activateChannel(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.activateChannel(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널/소스 비활성화")
    @PatchMapping("/{id}/deactivate")
    fun deactivateChannel(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.deactivateChannel(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널/소스 삭제")
    @DeleteMapping("/{id}")
    fun deleteChannel(
        @PathVariable id: Long,
    ): ResponseEntity<ApiResponse<Nothing>> {
        manageChannelUseCase.deleteChannel(id)
        return ResponseEntity.noContent().build()
    }

    @Operation(
        summary = "채널 저작권 라이선스 정책 변경",
        description =
            "tier만 보내면 권장 옵션이 자동 적용되고, 세부 옵션을 함께 보내면 덮어쓴다. " +
                "tier 값: OPEN | STANDARD | AI_RESTRICTED | HEADLINE_ONLY | BLOCKED",
    )
    @PutMapping("/{id}/license-policy")
    fun updateLicensePolicy(
        @PathVariable id: Long,
        @RequestBody command: UpdateLicensePolicyCommand,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.updateLicensePolicy(id, command)
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
