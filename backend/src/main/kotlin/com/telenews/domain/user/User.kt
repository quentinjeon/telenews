package com.telenews.domain.user

import java.time.Instant

/**
 * 사용자 도메인 엔티티
 * - 인증 + 개인화의 기반
 */
data class User(
    val id: Long? = null,
    val username: String,
    val email: String? = null,
    val passwordHash: String,
    val displayName: String? = null,
    val role: UserRole = UserRole.USER,
    val isActive: Boolean = true,
    val lastLoginAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    fun isAdmin(): Boolean = role == UserRole.ADMIN

    fun updateLastLogin(): User =
        copy(
            lastLoginAt = Instant.now(),
            updatedAt = Instant.now(),
        )

    fun deactivate(): User =
        copy(
            isActive = false,
            updatedAt = Instant.now(),
        )

    fun activate(): User =
        copy(
            isActive = true,
            updatedAt = Instant.now(),
        )
}

enum class UserRole {
    USER,
    ADMIN,
    ;

    companion object {
        fun fromString(value: String): UserRole = entries.find { it.name == value.uppercase() } ?: USER
    }
}
