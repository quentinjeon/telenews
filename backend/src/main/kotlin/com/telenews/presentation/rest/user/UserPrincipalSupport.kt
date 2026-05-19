package com.telenews.presentation.rest.user

import com.telenews.domain.common.DomainException
import com.telenews.infrastructure.security.UserPrincipal

/**
 * env-admin 하위호환(userId == null)을 막아 사용자 API 엔드포인트가
 * 항상 DB users 행에 매핑되도록 보장한다.
 */
internal fun UserPrincipal.requireUserId(): Long =
    userId ?: throw DomainException.Unauthorized(
        "이 API는 DB 가입 사용자(USER 역할)만 사용할 수 있습니다.",
    )
