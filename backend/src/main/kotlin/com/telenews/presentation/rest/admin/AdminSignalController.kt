package com.telenews.presentation.rest.admin

import com.telenews.application.insight.usecase.SignalAccuracyTrackingResult
import com.telenews.application.insight.usecase.TrackSignalAccuracyUseCase
import com.telenews.presentation.common.ApiResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

// 시그널 적중률 수동 트리거 API (DEV-BE-INF-005, ADR-030)
// - 평일 19:30 KST 자동 cron 외에 운영자가 수동/백필 실행하기 위한 엔드포인트
// - "/api/v1/admin/..." 경로이므로 SecurityConfig 에 의해 ADMIN 권한 필수
@Tag(name = "Admin - Signal Accuracy", description = "시그널 적중률 수동 추적 트리거")
@RestController
@RequestMapping("/api/v1/admin/signals/accuracy")
class AdminSignalController(
    private val trackSignalAccuracyUseCase: TrackSignalAccuracyUseCase,
) {
    @Operation(
        summary = "시그널 적중률 추적 실행",
        description = "date 파라미터 미지정 시 오늘(KST) 기준 평가. 백필 용도로 과거 날짜 지정 가능.",
    )
    @PostMapping("/track")
    fun trigger(
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        date: LocalDate?,
    ): ResponseEntity<ApiResponse<SignalAccuracyTrackingResult>> {
        val result =
            if (date == null) {
                trackSignalAccuracyUseCase.trackForToday()
            } else {
                trackSignalAccuracyUseCase.trackOn(date)
            }
        return ResponseEntity.ok(ApiResponse.success(result))
    }
}
