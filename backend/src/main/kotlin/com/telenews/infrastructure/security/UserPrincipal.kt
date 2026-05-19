package com.telenews.infrastructure.security

import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

/**
 * Spring Security 인증 컨텍스트에 저장되는 사용자 정보.
 * `@AuthenticationPrincipal UserPrincipal` 로 컨트롤러에서 주입받는다.
 *
 * userId == null 인 경우는 env 기반 admin (DB 미연동) 하위호환 경로.
 */
data class UserPrincipal(
    val userId: Long?,
    private val _username: String,
    val role: String,
) : UserDetails {

    override fun getAuthorities(): Collection<GrantedAuthority> =
        listOf(SimpleGrantedAuthority("ROLE_$role"))

    override fun getPassword(): String = ""

    override fun getUsername(): String = _username

    override fun isAccountNonExpired(): Boolean = true

    override fun isAccountNonLocked(): Boolean = true

    override fun isCredentialsNonExpired(): Boolean = true

    override fun isEnabled(): Boolean = true
}
