package com.telenews.presentation.rest.admin

import com.telenews.application.disclosure.usecase.AutoPublishSettingsDto
import com.telenews.application.disclosure.usecase.DartAutoPublishSettings
import com.telenews.application.disclosure.usecase.DartCollectionJob
import com.telenews.application.disclosure.usecase.DartCollectionJobService
import com.telenews.infrastructure.dart.DartApiClient
import com.telenews.infrastructure.dart.DartApiProperties
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.time.Instant

/**
 * 관리자용 DART 공시 수집 제어 API
 *
 * - POST  /collect              → 공시 수집 트리거 (202 Accepted)
 * - GET   /collect/status       → 수집 상태 조회
 * - GET   /status               → DART 수집기 상태 (API 호출 수 등)
 * - GET   /auto-publish         → 자동 발행 설정 조회
 * - PATCH /auto-publish         → 자동 발행 설정 변경
 */
@Tag(name = "Admin - DART Collection", description = "관리자용 DART 전자공시 수집 관리 API")
@RestController
@RequestMapping("/api/v1/admin/dart")
class AdminDartController(
    private val dartCollectionJobService: DartCollectionJobService,
    private val dartApiClient: DartApiClient,
    private val dartApiProperties: DartApiProperties,
    private val dartAutoPublishSettings: DartAutoPublishSettings,
) {
    @Operation(
        summary = "DART 공시 수집 트리거",
        description =
            "DART 전자공시를 비동기로 수집합니다. " +
                "stockCode를 지정하면 특정 종목만, dateFrom/dateTo를 지정하면 해당 기간의 공시를 수집합니다. " +
                "이미 수집 중이면 409를 반환합니다.",
    )
    @PostMapping("/collect")
    fun triggerCollection(
        @RequestBody(required = false) request: DartCollectRequest?,
    ): ResponseEntity<ApiResponse<DartCollectionJob>> {
        if (!dartApiClient.isConfigured()) {
            return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.error("DART_NOT_CONFIGURED", "DART API Key가 설정되지 않았습니다."))
        }

        val jobId =
            dartCollectionJobService.startCollection(
                stockCode = request?.stockCode,
                dateFrom = request?.dateFrom,
                dateTo = request?.dateTo,
            ) ?: return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("COLLECTION_ALREADY_RUNNING", "이미 DART 수집이 진행 중입니다."))

        val job = dartCollectionJobService.getStatus()
        return ResponseEntity
            .status(HttpStatus.ACCEPTED)
            .body(ApiResponse.success(job))
    }

    @Operation(
        summary = "DART 수집 상태 조회",
        description = "현재 진행 중인 DART 수집 작업의 상태와 진행률을 조회합니다.",
    )
    @GetMapping("/collect/status")
    fun getCollectionStatus(): ResponseEntity<ApiResponse<DartCollectionJob>> {
        val job = dartCollectionJobService.getStatus()
        return ResponseEntity.ok(ApiResponse.success(job))
    }

    @Operation(
        summary = "DART 수집기 상태 조회",
        description =
            "DART 수집기의 전체 상태를 조회합니다. " +
                "API 호출 수, 설정 여부, 마지막 수집 결과 등을 포함합니다.",
    )
    @GetMapping("/status")
    fun getDartCollectorStatus(): ResponseEntity<ApiResponse<DartCollectorStatusResponse>> {
        val job = dartCollectionJobService.getStatus()
        val autoPublish = dartAutoPublishSettings.getSettings()
        val response =
            DartCollectorStatusResponse(
                isConfigured = dartApiClient.isConfigured(),
                dailyApiCallCount = dartApiClient.getDailyApiCallCount(),
                maxDailyApiCalls = dartApiProperties.collection.maxDailyApiCalls,
                collectionIntervalMs = dartApiProperties.collection.intervalMs,
                autoPublishEnabled = autoPublish.enabled ?: true,
                autoPublishThreshold = autoPublish.importanceThreshold ?: 0.8,
                lastJob = job,
                timestamp = Instant.now(),
            )
        return ResponseEntity.ok(ApiResponse.success(response))
    }

    // ─── 자동 발행 설정 API ─────────────────────────

    @Operation(
        summary = "자동 발행 설정 조회",
        description =
            "DART 공시 자동 발행 설정을 조회합니다. " +
                "enabled: 자동 발행 활성 여부, importanceThreshold: 자동 발행 중요도 임계값 (0.0~1.0).",
    )
    @GetMapping("/auto-publish")
    fun getAutoPublishSettings(): ResponseEntity<ApiResponse<AutoPublishSettingsDto>> {
        val settings = dartAutoPublishSettings.getSettings()
        return ResponseEntity.ok(ApiResponse.success(settings))
    }

    @Operation(
        summary = "자동 발행 설정 변경",
        description =
            "DART 공시 자동 발행 설정을 변경합니다. " +
                "enabled: true/false, importanceThreshold: 0.0~1.0 범위. " +
                "null인 필드는 기존 값을 유지합니다.",
    )
    @PatchMapping("/auto-publish")
    fun updateAutoPublishSettings(
        @RequestBody request: AutoPublishSettingsDto,
    ): ResponseEntity<ApiResponse<AutoPublishSettingsDto>> {
        try {
            dartAutoPublishSettings.updateSettings(request)
        } catch (e: IllegalArgumentException) {
            return ResponseEntity
                .badRequest()
                .body(ApiResponse.error("INVALID_SETTINGS", e.message ?: "잘못된 설정값입니다."))
        }
        val updated = dartAutoPublishSettings.getSettings()
        return ResponseEntity.ok(ApiResponse.success(updated))
    }
}

// ==================
// Request / Response DTOs
// ==================

data class DartCollectRequest(
    val stockCode: String? = null,
    val dateFrom: String? = null,
    val dateTo: String? = null,
)

data class DartCollectorStatusResponse(
    val isConfigured: Boolean,
    val dailyApiCallCount: Int,
    val maxDailyApiCalls: Int,
    val collectionIntervalMs: Long,
    val autoPublishEnabled: Boolean,
    val autoPublishThreshold: Double,
    val lastJob: DartCollectionJob?,
    val timestamp: Instant,
)
