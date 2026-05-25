package com.telenews.application.disclosure.usecase

import org.springframework.stereotype.Service
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * DART 자동 발행 런타임 설정 서비스
 *
 * - 앱 시작 시 DartApiProperties의 기본값으로 초기화
 * - 관리자 API를 통해 런타임에 켜기/끄기/임계값 변경 가능
 * - 재시작 시 설정 파일(application.yml) 기본값으로 복원됨
 */
@Service
class DartAutoPublishSettings {
    private val enabled = AtomicBoolean(true)
    private val importanceThreshold = AtomicReference(0.8)

    /** 자동 발행 활성 여부 */
    fun isEnabled(): Boolean = enabled.get()

    /** 자동 발행 활성/비활성 토글 */
    fun setEnabled(value: Boolean) {
        enabled.set(value)
    }

    /** 자동 발행 중요도 임계값 (이 값 이상이면 자동 발행) */
    fun getImportanceThreshold(): Double = importanceThreshold.get()

    /** 자동 발행 중요도 임계값 변경 */
    fun setImportanceThreshold(value: Double) {
        require(value in 0.0..1.0) { "임계값은 0.0~1.0 범위여야 합니다." }
        importanceThreshold.set(value)
    }

    /** 현재 설정 조회 */
    fun getSettings(): AutoPublishSettingsDto =
        AutoPublishSettingsDto(
            enabled = enabled.get(),
            importanceThreshold = importanceThreshold.get(),
        )

    /** 설정 업데이트 */
    fun updateSettings(request: AutoPublishSettingsDto) {
        request.enabled?.let { enabled.set(it) }
        request.importanceThreshold?.let { setImportanceThreshold(it) }
    }
}

/**
 * 자동 발행 설정 DTO
 */
data class AutoPublishSettingsDto(
    val enabled: Boolean? = null,
    val importanceThreshold: Double? = null,
)
