package com.telenews.presentation.common

import java.time.Instant

/**
 * 표준 API 응답 Wrapper
 * - 모든 REST 응답이 이 형태로 통일됨
 */
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ErrorDetail? = null,
    val timestamp: Instant = Instant.now(),
) {
    companion object {
        fun <T> success(data: T): ApiResponse<T> =
            ApiResponse(
                success = true,
                data = data,
            )

        fun <T> error(
            code: String,
            message: String,
        ): ApiResponse<T> =
            ApiResponse(
                success = false,
                error = ErrorDetail(code = code, message = message),
            )
    }
}

data class ErrorDetail(
    val code: String,
    val message: String,
)
