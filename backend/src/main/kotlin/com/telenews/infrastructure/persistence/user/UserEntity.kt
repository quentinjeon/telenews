package com.telenews.infrastructure.persistence.user

import com.telenews.domain.user.User
import com.telenews.domain.user.UserRole
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "users")
class UserEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,
    @Column(nullable = false, unique = true, length = 50)
    val username: String,
    @Column(unique = true, length = 200)
    var email: String? = null,
    @Column(name = "password_hash", nullable = false, length = 255)
    var passwordHash: String,
    @Column(name = "display_name", length = 100)
    var displayName: String? = null,
    @Column(nullable = false, length = 20)
    var role: String = "USER",
    @Column(name = "is_active", nullable = false)
    var isActive: Boolean = true,
    @Column(name = "last_login_at")
    var lastLoginAt: Instant? = null,
    @Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
) {
    fun toDomain(): User =
        User(
            id = id,
            username = username,
            email = email,
            passwordHash = passwordHash,
            displayName = displayName,
            role = UserRole.fromString(role),
            isActive = isActive,
            lastLoginAt = lastLoginAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    companion object {
        fun fromDomain(domain: User): UserEntity =
            UserEntity(
                id = domain.id,
                username = domain.username,
                email = domain.email,
                passwordHash = domain.passwordHash,
                displayName = domain.displayName,
                role = domain.role.name,
                isActive = domain.isActive,
                lastLoginAt = domain.lastLoginAt,
                createdAt = domain.createdAt,
                updatedAt = domain.updatedAt,
            )
    }
}
