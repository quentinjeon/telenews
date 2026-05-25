package com.telenews.presentation.rest.admin

import com.telenews.application.channel.dto.ChannelResponse
import com.telenews.application.channel.dto.CreateNewsOutletCommand
import com.telenews.application.channel.dto.UpdateLicensePolicyCommand
import com.telenews.application.channel.usecase.ManageChannelUseCase
import com.telenews.domain.channel.SourceType
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@Tag(name = "Admin - Sources", description = "어드민 뉴스소스 관리 API")
@RestController
@RequestMapping("/api/v1/admin/sources")
class AdminSourceController(
    private val manageChannelUseCase: ManageChannelUseCase,
) {
    @Operation(summary = "전체 뉴스소스 목록")
    @GetMapping
    fun getAllSources(): ResponseEntity<ApiResponse<List<ChannelResponse>>> {
        val sources = manageChannelUseCase.getAllChannels()
        return ResponseEntity.ok(ApiResponse.success(sources))
    }

    @Operation(summary = "소스 타입별 목록")
    @GetMapping("/by-type")
    fun getBySourceType(
        @RequestParam type: String,
    ): ResponseEntity<ApiResponse<List<ChannelResponse>>> {
        val sourceType = SourceType.fromString(type)
        val sources = manageChannelUseCase.getChannelsBySourceType(sourceType)
        return ResponseEntity.ok(ApiResponse.success(sources))
    }

    @Operation(summary = "텔레그램 소스 목록")
    @GetMapping("/telegram")
    fun getTelegramSources(): ResponseEntity<ApiResponse<List<ChannelResponse>>> {
        val sources = manageChannelUseCase.getChannelsBySourceType(SourceType.TELEGRAM)
        return ResponseEntity.ok(ApiResponse.success(sources))
    }

    @Operation(summary = "신문사 소스 목록")
    @GetMapping("/news-outlets")
    fun getNewsOutlets(): ResponseEntity<ApiResponse<List<ChannelResponse>>> {
        val sources = manageChannelUseCase.getChannelsBySourceType(SourceType.NEWS_OUTLET)
        return ResponseEntity.ok(ApiResponse.success(sources))
    }

    @Operation(summary = "신문사 소스 등록")
    @PostMapping("/news-outlets")
    fun createNewsOutlet(
        @RequestBody command: CreateNewsOutletCommand,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val source = manageChannelUseCase.createNewsOutlet(command)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(source))
    }

    @Operation(
        summary = "채널 저작권 정책 변경",
        description =
            "tier만 지정하면 권장 옵션이 자동 적용되고, 세부 옵션을 함께 보내면 덮어쓴다. " +
                "tier 값: OPEN | STANDARD | AI_RESTRICTED | HEADLINE_ONLY | BLOCKED",
    )
    @PutMapping("/{id}/license-policy")
    fun updateLicensePolicy(
        @PathVariable id: Long,
        @RequestBody command: UpdateLicensePolicyCommand,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val updated = manageChannelUseCase.updateLicensePolicy(id, command)
        return ResponseEntity.ok(ApiResponse.success(updated))
    }
}
