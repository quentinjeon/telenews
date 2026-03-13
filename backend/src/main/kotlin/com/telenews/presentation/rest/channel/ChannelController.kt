package com.telenews.presentation.rest.channel

import com.telenews.application.channel.dto.ChannelResponse
import com.telenews.application.channel.dto.CreateChannelCommand
import com.telenews.application.channel.dto.UpdateChannelCommand
import com.telenews.application.channel.usecase.ManageChannelUseCase
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

/**
 * 채널 관리 REST API
 */
@Tag(name = "Channels", description = "텔레그램 채널 관리 API")
@RestController
@RequestMapping("/api/v1/channels")
class ChannelController(
    private val manageChannelUseCase: ManageChannelUseCase,
) {

    @Operation(summary = "전체 채널 목록 조회")
    @GetMapping
    fun getChannels(): ResponseEntity<ApiResponse<List<ChannelResponse>>> {
        val result = manageChannelUseCase.getAllChannels()
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널 상세 조회")
    @GetMapping("/{id}")
    fun getChannel(@PathVariable id: Long): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.getChannelById(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "새 채널 등록")
    @PostMapping
    fun createChannel(
        @RequestBody command: CreateChannelCommand,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.createChannel(command)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result))
    }

    @Operation(summary = "채널 정보 수정")
    @PutMapping("/{id}")
    fun updateChannel(
        @PathVariable id: Long,
        @RequestBody command: UpdateChannelCommand,
    ): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.updateChannel(id, command)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널 활성화")
    @PatchMapping("/{id}/activate")
    fun activateChannel(@PathVariable id: Long): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.activateChannel(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널 비활성화")
    @PatchMapping("/{id}/deactivate")
    fun deactivateChannel(@PathVariable id: Long): ResponseEntity<ApiResponse<ChannelResponse>> {
        val result = manageChannelUseCase.deactivateChannel(id)
        return ResponseEntity.ok(ApiResponse.success(result))
    }

    @Operation(summary = "채널 삭제")
    @DeleteMapping("/{id}")
    fun deleteChannel(@PathVariable id: Long): ResponseEntity<ApiResponse<Nothing>> {
        manageChannelUseCase.deleteChannel(id)
        return ResponseEntity.noContent().build()
    }
}
