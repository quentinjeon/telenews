package com.telenews.application.user.usecase

import com.telenews.domain.user.User
import com.telenews.domain.user.UserRepository
import com.telenews.domain.user.UserRole
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional
class RegisterUserUseCase(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
) {
    fun register(
        username: String,
        password: String,
        email: String? = null,
        displayName: String? = null,
    ): User {
        require(username.length in 3..50) { "사용자명은 3~50자여야 합니다." }
        require(password.length >= 8) { "비밀번호는 8자 이상이어야 합니다." }
        require(!userRepository.existsByUsername(username)) { "이미 사용 중인 사용자명입니다." }
        if (email != null) {
            require(!userRepository.existsByEmail(email)) { "이미 사용 중인 이메일입니다." }
        }

        val user =
            User(
                username = username,
                email = email,
                passwordHash = passwordEncoder.encode(password),
                displayName = displayName,
                role = UserRole.USER,
            )
        return userRepository.save(user)
    }
}
