# 🔵 Presentation Layer — agents.md

**레이어**: 프레젠테이션 (외부 인터페이스)  
**의존성**: Application 레이어의 UseCase 호출  
**최종 업데이트**: 2026-03-13

---

## 설계 원칙

- `@RestController` + Swagger `@Operation` 어노테이션 필수
- 모든 응답은 `ApiResponse<T>` 래퍼로 통일
- Controller → UseCase 직접 호출 (Service 계층 없음)
- 예외는 `GlobalExceptionHandler`에서 일괄 처리
- 인증이 필요한 API는 SecurityConfig에서 제어

---

## rest/article/ — 뉴스 아티클 API

### ArticleController.kt ✅

| 항목 | 설명 |
|------|------|
| **기본 경로** | `/api/v1/articles` |
| **인증** | 불필요 (공개 API) |
| **의존성** | `GetArticlesUseCase` |
| **Swagger Tag** | `Articles` |

| Method | Path | 파라미터 | 응답 | 설명 |
|--------|------|---------|------|------|
| `GET` | `/api/v1/articles` | `page`(0), `size`(20) | `ApiResponse<ArticleListResponse>` | 발행 뉴스 목록 |
| `GET` | `/api/v1/articles/search` | `keyword?`, `category?`, `channelId?`, `page`, `size` | `ApiResponse<ArticleListResponse>` | 검색 |
| `GET` | `/api/v1/articles/{id}` | `id` (PathVariable) | `ApiResponse<ArticleResponse>` | 상세 조회 |

---

## rest/channel/ — 채널 관리 API

### ChannelController.kt ✅

| 항목 | 설명 |
|------|------|
| **기본 경로** | `/api/v1/channels` |
| **인증** | GET: 공개 / POST,PUT,PATCH,DELETE: `ROLE_ADMIN` 필요 |
| **의존성** | `ManageChannelUseCase` |
| **Swagger Tag** | `Channels` |

| Method | Path | Body/Param | 응답 | 인증 | 설명 |
|--------|------|-----------|------|------|------|
| `GET` | `/api/v1/channels` | — | `ApiResponse<List<ChannelResponse>>` | 공개 | 전체 목록 |
| `GET` | `/api/v1/channels/{id}` | id | `ApiResponse<ChannelResponse>` | 공개 | 상세 조회 |
| `POST` | `/api/v1/channels` | `CreateChannelCommand` | `ApiResponse<ChannelResponse>` (201) | ADMIN | 등록 |
| `PUT` | `/api/v1/channels/{id}` | `UpdateChannelCommand` | `ApiResponse<ChannelResponse>` | ADMIN | 수정 |
| `PATCH` | `/api/v1/channels/{id}/activate` | — | `ApiResponse<ChannelResponse>` | ADMIN | 활성화 |
| `PATCH` | `/api/v1/channels/{id}/deactivate` | — | `ApiResponse<ChannelResponse>` | ADMIN | 비활성화 |
| `DELETE` | `/api/v1/channels/{id}` | — | `204 No Content` | ADMIN | 삭제 |

---

## rest/auth/ — 인증 API

### AuthController.kt ✅

| 항목 | 설명 |
|------|------|
| **기본 경로** | `/api/v1/auth` |
| **인증** | 불필요 (공개 API) |
| **의존성** | `JwtTokenProvider`, `AdminProperties` |
| **Swagger Tag** | `Auth` |

| Method | Path | Body | 응답 | 설명 |
|--------|------|------|------|------|
| `POST` | `/api/v1/auth/login` | `LoginRequest` | `ApiResponse<LoginResponse>` | 관리자 로그인 |
| `POST` | `/api/v1/auth/refresh` | `RefreshRequest` | `ApiResponse<LoginResponse>` | 토큰 갱신 |

**LoginRequest:** `{ username: String, password: String }`  
**LoginResponse:** `{ accessToken, refreshToken, expiresIn, username, role }`  
**RefreshRequest:** `{ refreshToken: String }`

**로그인 플로우:**
```
1. username/password 검증 (AdminProperties와 비교)
2. 불일치 → 401 + error 응답
3. 일치 → Access Token + Refresh Token 발급
```

**토큰 갱신 플로우:**
```
1. refreshToken 유효성 검증
2. 토큰 타입이 "refresh"인지 확인
3. 새 Access Token + Refresh Token 발급
```

---

## rest/admin/ — 관리자 전용 API (📋 예정)

| Method | Path | 설명 | 상태 |
|--------|------|------|------|
| `POST` | `/api/v1/admin/scrape` | 수동 스크래핑 실행 | 📋 예정 |
| `GET` | `/api/v1/admin/stats` | 시스템 통계 조회 | 📋 예정 |

---

## config/ — 설정

### SecurityConfig.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | Spring Security 필터 체인 구성 |
| **JWT 필터** | `JwtAuthenticationFilter` → `UsernamePasswordAuthenticationFilter` 앞에 추가 |
| **세션** | STATELESS (JWT 기반) |
| **CSRF** | 비활성화 (REST API) |

**권한 규칙:**

| 패턴 | 접근 | 설명 |
|------|------|------|
| `/swagger-ui/**`, `/v3/api-docs/**` | 공개 | Swagger 문서 |
| `/actuator/**` | 공개 | 모니터링 |
| `/api/v1/auth/**` | 공개 | 인증 API |
| `/api/v1/articles/**` | 공개 | 뉴스 조회 |
| `GET /api/v1/channels/**` | 공개 | 채널 목록/상세 조회 |
| `POST/PUT/PATCH/DELETE /api/v1/channels/**` | `ROLE_ADMIN` | 채널 변경 |
| `/api/v1/admin/**` | `ROLE_ADMIN` | 관리자 기능 |
| 나머지 | 인증 필요 | 기본 정책 |

### OpenApiConfig.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | Swagger/OpenAPI 문서 설정 |
| **접근** | `/swagger-ui.html` |
| **API 문서** | `/api-docs` |

### WebConfig.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | CORS 설정 |
| **허용 Origin** | `http://localhost:3000` (Next.js 프론트엔드) |
| **허용 Methods** | GET, POST, PUT, PATCH, DELETE, OPTIONS |
| **Credentials** | 허용 |
| **Max Age** | 3600초 (1시간) |

---

## common/ — 공통 유틸리티

### ApiResponse.kt ✅

```kotlin
data class ApiResponse<T>(
    val success: Boolean,
    val data: T? = null,
    val error: ErrorDetail? = null,
    val timestamp: Instant = Instant.now(),
)
```

| 팩토리 메서드 | 용도 |
|-------------|------|
| `ApiResponse.success(data)` | 성공 응답 |
| `ApiResponse.error(code, message)` | 에러 응답 |

### GlobalExceptionHandler.kt ✅

| 예외 | HTTP 상태 |
|------|----------|
| `ArticleNotFound` / `ChannelNotFound` / `MessageNotFound` | **404** Not Found |
| `ArticleAlreadyPublished` / `ChannelAlreadyExists` / `MessageAlreadyProcessed` | **409** Conflict |
| `InvalidChannelUrl` | **400** Bad Request |
| `SummarizationFailed` | **500** Internal Server Error |
| `Unauthorized` | **401** Unauthorized |
| `AccessDenied` | **403** Forbidden |
| `IllegalArgumentException` | **400** Bad Request |
| 기타 `Exception` | **500** Internal Server Error |
