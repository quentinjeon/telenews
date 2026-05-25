package com.telenews.domain.user

/**
 * User Repository 포트 (인터페이스)
 */
interface UserRepository {
    fun findById(id: Long): User?

    fun findByUsername(username: String): User?

    fun findByEmail(email: String): User?

    fun save(user: User): User

    fun existsByUsername(username: String): Boolean

    fun existsByEmail(email: String): Boolean
}
