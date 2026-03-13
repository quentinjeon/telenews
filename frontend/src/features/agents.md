# 📦 Features — agents.md

**패턴**: Feature-Sliced Design (FSD)  
**규칙**: 각 feature 폴더는 `api/`, `components/`, `hooks/`, `stores/` 하위 구조를 가짐  
**최종 업데이트**: 2026-03-13

---

## articles/ — 뉴스 아티클 기능 ✅

### api/articleApi.ts ✅

| 메서드 | HTTP | 경로 | 응답 타입 | 설명 |
|--------|------|------|----------|------|
| `getList(page, size)` | GET | `/api/v1/articles` | `ApiResponse<ArticleListResponse>` | 페이지네이션 목록 |
| `getById(id)` | GET | `/api/v1/articles/{id}` | `ApiResponse<Article>` | 상세 조회 |
| `search(query)` | GET | `/api/v1/articles/search` | `ApiResponse<ArticleListResponse>` | 검색 (keyword, category, channelId) |

### hooks/useArticleList.ts ✅

| Hook | TanStack Query 타입 | QueryKey | 설명 |
|------|---------------------|----------|------|
| `useArticleInfiniteList(size)` | `useInfiniteQuery` | `['articles', 'list']` | 무한 스크롤 (staleTime: 2분) |
| `useArticleList(page, size)` | `useQuery` | `['articles', 'list', {page, size}]` | 단일 페이지 조회 |
| `useArticleSearch(query)` | `useQuery` | `['articles', 'search', query]` | 조건 검색 (enabled: query 있을 때만) |

**Query Key 팩토리 — `articleKeys`:**
```
all       → ['articles']
lists()   → ['articles', 'list']
list(p,s) → ['articles', 'list', {page, size}]
search(q) → ['articles', 'search', query]
details() → ['articles', 'detail']
detail(id)→ ['articles', 'detail', id]
```

### hooks/useArticleDetail.ts ✅

| Hook | QueryKey | enabled 조건 | staleTime |
|------|----------|-------------|-----------|
| `useArticleDetail(id)` | `['articles', 'detail', id]` | `id > 0` | 5분 |

### stores/articleFilterStore.ts ✅ (Zustand + devtools)

| 상태 | 타입 | 기본값 | 설명 |
|------|------|--------|------|
| `category` | `ArticleCategory \| null` | `null` | 선택된 카테고리 |
| `keyword` | `string` | `''` | 검색 키워드 |

| 액션 | 설명 |
|------|------|
| `setCategory(cat)` | 카테고리 변경 |
| `setKeyword(kw)` | 키워드 변경 |
| `reset()` | 초기화 |

### components/ ✅

| 컴포넌트 | Props | 렌더링 방식 | 설명 |
|----------|-------|------------|------|
| `ArticleCard` | `{ article: Article }` | Client | 뉴스 카드 (카테고리 배지 + 감성 + 중요도 + 제목 + 요약 + 키워드 태그) |
| `ArticleCardSkeleton` | — | Client | 로딩 스켈레톤 |
| `ArticleList` | — | Client | 무한 스크롤 목록 (useIntersectionObserver) |
| `ArticleDetail` | `{ id: number }` | Client | 상세 뷰 (요약 + 원문 + 키워드 + 메타데이터) |
| `ArticleSearch` | — | Client | 카테고리 탭 + 키워드 검색 (디바운스) |

**ArticleCard 표시 정보:**
- 카테고리 배지 (`CATEGORY_MAP[cat].emoji + label`)
- 감성 배지 (`SENTIMENT_MAP[sent].label` + 색상)
- 중요도 ≥ 0.7 → "🔥 중요" 배지
- 제목 (2줄 제한), 요약 (3줄 제한)
- 키워드 태그 (최대 5개, `#keyword`)
- 발행 시간 (`timeAgo`), 중요도 퍼센트

---

## channels/ — 채널 관리 기능 ✅

### api/channelApi.ts ✅

| 메서드 | HTTP | 경로 | 설명 |
|--------|------|------|------|
| `getAll()` | GET | `/api/v1/channels` | 전체 목록 |
| `getById(id)` | GET | `/api/v1/channels/{id}` | 상세 |
| `create(data)` | POST | `/api/v1/channels` | 등록 |
| `update(id, data)` | PUT | `/api/v1/channels/{id}` | 수정 |
| `activate(id)` | PATCH | `/api/v1/channels/{id}/activate` | 활성화 |
| `deactivate(id)` | PATCH | `/api/v1/channels/{id}/deactivate` | 비활성화 |
| `delete(id)` | DELETE | `/api/v1/channels/{id}` | 삭제 |

### hooks/useChannels.ts ✅

| Hook | 타입 | 성공 시 동작 | 설명 |
|------|------|------------|------|
| `useChannelList()` | `useQuery` | — | 전체 목록 (staleTime: 1분) |
| `useChannelDetail(id)` | `useQuery` | — | 상세 (enabled: id > 0) |
| `useCreateChannel()` | `useMutation` | invalidate + toast.success | 등록 |
| `useUpdateChannel()` | `useMutation` | invalidate + toast.success | 수정 |
| `useActivateChannel()` | `useMutation` | invalidate + toast.success | 활성화 |
| `useDeactivateChannel()` | `useMutation` | invalidate + toast.success | 비활성화 |
| `useDeleteChannel()` | `useMutation` | invalidate + toast.success | 삭제 |

**Query Key 팩토리 — `channelKeys`:**
```
all        → ['channels']
list()     → ['channels', 'list']
detail(id) → ['channels', 'detail', id]
```

### components/ ✅

| 컴포넌트 | 설명 |
|----------|------|
| `ChannelTable` | 채널 목록 테이블 (반응형 그리드) — 이름, 상태(배지), 스크래핑 주기, 마지막 수집, 활성화/비활성화 토글, 삭제(확인 단계) |
| `ChannelRow` | 개별 채널 행 — 아이콘 + 이름 + username + 설명 |
| `ChannelTableSkeleton` | 로딩 스켈레톤 (3행) |
| `AddChannelDialog` | 채널 등록 폼 — react-hook-form + Zod 유효성 검사 |

**AddChannelDialog 유효성 규칙:**
| 필드 | Zod 규칙 |
|------|---------|
| `name` | `min(1) + max(100)` |
| `telegramUrl` | `min(1) + regex(https://t.me/{username})` |
| `description` | `max(500), optional` |
| `scrapeIntervalSeconds` | `number, min(60), max(86400)`, 기본값 300 |

---

## auth/ — 인증 기능 ✅

### api/authApi.ts ✅

| 메서드 | HTTP | 경로 | 설명 |
|--------|------|------|------|
| `login(data)` | POST | `/api/v1/auth/login` | 로그인 → `LoginResponse` (accessToken, refreshToken) |

### stores/authStore.ts ✅ (Zustand + persist)

| 상태 | 타입 | 기본값 | 설명 |
|------|------|--------|------|
| `accessToken` | `string \| null` | `null` | JWT Access Token |
| `refreshToken` | `string \| null` | `null` | JWT Refresh Token |
| `isAuthenticated` | `boolean` | `false` | 인증 여부 |
| `user` | `{ username } \| null` | `null` | 로그인 사용자 정보 |

| 액션 | 설명 |
|------|------|
| `setTokens(access, refresh)` | 토큰 저장 + isAuthenticated=true |
| `clearTokens()` | 토큰/사용자 초기화 (로그아웃) |
| `setUser(username)` | 사용자 정보 설정 |

**영속화:** `localStorage` (`auth-storage` 키), `zustand/middleware/persist` 사용

### hooks/useAuth.ts ✅

| 반환 값 | 타입 | 설명 |
|---------|------|------|
| `accessToken` | `string \| null` | 현재 Access Token |
| `refreshToken` | `string \| null` | 현재 Refresh Token |
| `isAuthenticated` | `boolean` | 인증 여부 |
| `user` | `object \| null` | 사용자 정보 |
| `isLoading` | `boolean` | localStorage 리하이드레이션 완료 여부 |
| `setTokens` | `function` | 토큰 저장 |
| `clearTokens` | `function` | 로그아웃 |
| `setUser` | `function` | 사용자 설정 |

**초기화:** `useEffect` → `useAuthStore.persist.rehydrate()` → `isLoading=false`

---

## 📋 예정 기능

| 기능 | 폴더 | 설명 |
|------|------|------|
| 북마크 | `features/bookmarks/` | 뉴스 저장/관리 |
| 알림 | `features/notifications/` | 키워드/채널 알림 |
| 대시보드 통계 | `features/dashboard/` | 차트, 실시간 모니터링 |
