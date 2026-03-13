package com.telenews.infrastructure.security

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * 관리자 인증 프로퍼티
 * - Phase 2에서 DB 기반 User 엔티티로 전환 예정
 * - MVP 단계에서는 환경변수 기반 단일 관리자 인증
 */
@ConfigurationProperties(prefix = "telenews.admin")
data class AdminProperties(
    val username: String = "admin",
    val password: String = "admin1234!",
)
