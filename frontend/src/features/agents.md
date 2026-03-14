# 📦 Features — agents.md

**패턴**: Feature-Sliced Design (FSD)  
**규칙**: 각 feature 폴더는 `api/`, `components/`, `hooks/`, `stores/` 하위 구조를 가짐  
**최종 업데이트**: 2026-03-14 (Phase 2.8 — RSS 수집 안정화 + 무한스크롤 수정 + 토스트 개선)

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
| `ArticleCard` | `{ article: Article }` | Client | 뉴스 카드 (**썸네일 이미지** + 카테고리 배지 + 감성 + 중요도 + 제목 + 요약 + 키워드 태그) |
| `ArticleCardSkeleton` | — | Client | 로딩 스켈레톤 (**이미지 스켈레톤 포함**) |
| `ArticleList` | — | Client | 무한 스크롤 목록 (useIntersectionObserver) |
| `ArticleDetail` | `{ id: number }` | Client | 상세 뷰 (**히어로 이미지** + 요약 + 원문 + 키워드 + **원문 보기 링크** + 메타데이터) |
| `ArticleSearch` | — | Client | 카테고리 탭 + 키워드 검색 (디바운스) |

**ArticleCard 표시 정보:**
- **썸네일 이미지** (`next/image`, h-48, 없으면 카테고리 이모지 그라데이션 플레이스홀더, `onError` fallback)
- 카테고리 배지 (`CATEGORY_MAP[cat].emoji + label`)
- 감성 배지 (`SENTIMENT_MAP[sent].label` + 색상)
- 중요도 ≥ 0.7 → "🔥 중요" 배지
- 제목 (2줄 제한), 요약 (2줄 제한)
- 키워드 태그 (최대 4개, `#keyword`)
- 발행 시간 (`timeAgo`), 중요도 퍼센트

**ArticleDetail 표시 정보:**
- **히어로 이미지** (`next/image`, max-h-400px, 없으면 숨김, `onError` fallback)
- AI 요약 카드, 핵심 키워드
- 원본 메시지 (단락 분리 렌더링)
- **원문 보기 링크** (`originalUrl` 존재 시 외부 링크 버튼)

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

## curation/ — 뉴스 큐레이션 기능 ✅

### api/curationApi.ts ✅

| 메서드 | HTTP | 경로 | 설명 |
|--------|------|------|------|
| `getCurationQueue(page, size)` | GET | `/api/v1/admin/articles/curation` | 큐레이션 대기 아티클 목록 |
| `getByStatus(status, page, size)` | GET | `/api/v1/admin/articles/by-status` | 상태별 아티클 목록 |
| `getCurationStats()` | GET | `/api/v1/admin/articles/stats` | 큐레이션 통계 |
| `startReview(id, data)` | PATCH | `/api/v1/admin/articles/{id}/review` | 검토 시작 |
| `publish(id)` | PATCH | `/api/v1/admin/articles/{id}/publish` | 발행 |
| `batchPublish(data)` | POST | `/api/v1/admin/articles/batch-publish` | 일괄 발행 |
| `reject(id, data)` | PATCH | `/api/v1/admin/articles/{id}/reject` | 반려 |
| `putOnHold(id, data)` | PATCH | `/api/v1/admin/articles/{id}/hold` | 보류 |
| `editArticle(id, data)` | PATCH | `/api/v1/admin/articles/{id}/edit` | 아티클 편집 |
| `updateEditorNote(id, data)` | PATCH | `/api/v1/admin/articles/{id}/note` | 편집자 노트 수정 |
| `collectRss()` | POST | `/api/v1/admin/rss/collect?force=true` | 수동 RSS 피드 수집 실행 (force=true: needsScraping 바이패스) |

### hooks/useCuration.ts ✅

| Hook | 타입 | 성공 시 동작 | 설명 |
|------|------|------------|------|
| `useCurationQueue(page, size)` | `useQuery` | — | 큐레이션 대기 목록 (staleTime: 30초) |
| `useCurationByStatus(status, page, size)` | `useQuery` | — | 상태별 목록 (enabled: status 존재) |
| `useCurationStats()` | `useQuery` | — | 큐레이션 통계 (staleTime: 15초) |
| `useStartReview()` | `useMutation` | invalidate + toast | 검토 시작 |
| `usePublishArticle()` | `useMutation` | invalidate + toast | 발행 |
| `useBatchPublish()` | `useMutation` | invalidate + toast | 일괄 발행 |
| `useRejectArticle()` | `useMutation` | invalidate + toast | 반려 |
| `useHoldArticle()` | `useMutation` | invalidate + toast | 보류 |
| `useEditArticle()` | `useMutation` | invalidate + toast | 편집 |
| `useUpdateEditorNote()` | `useMutation` | invalidate + toast | 편집자 노트 수정 |
| `useCollectRss()` | `useMutation` | invalidate + toast.loading→toast.success | 수동 RSS 피드 수집 (force=true, 상세 결과 표시) |

**Query Key 팩토리 — `curationKeys`:**
```
all            → ['curation']
queue(p, s)    → ['curation', 'queue', {page, size}]
byStatus(st,p) → ['curation', 'by-status', status, {page, size}]
stats()        → ['curation', 'stats']
```

### components/ ✅

| 컴포넌트 | Props | 설명 |
|----------|-------|------|
| `CurationQueue` | — | 큐레이션 메인 컨테이너 (통계 카드 + 수집하기 버튼 + 탭 필터 + 아티클 카드 목록 + 일괄 작업 바 + 페이지네이션) |
| `CurationStatsCards` | `{ stats, isLoading }` | 7개 통계 카드 (초안/요약완료/검토대기/검토중/발행/반려/보류) |
| `CurationArticleCard` | `{ article, onStartReview, onPublish, onReject, onHold, isSelected?, onSelect? }` | 아티클 카드 (상태 배지 + 제목 + 요약 + 키워드 + 메타 + 액션 버튼) |

**CurationQueue 탭:**
| value | label |
|-------|-------|
| `all` | 전체 대기 |
| `REVIEW_PENDING` | 검토 대기 |
| `IN_REVIEW` | 검토 중 |
| `ON_HOLD` | 보류 |
| `PUBLISHED` | 발행됨 |
| `REJECTED` | 반려됨 |

---

## classification/ — 분류 규칙 관리 기능 ✅

### api/classificationApi.ts ✅

| 메서드 | HTTP | 경로 | 설명 |
|--------|------|------|------|
| `getAllRules()` | GET | `/api/v1/admin/classification/rules` | 전체 규칙 목록 |
| `getRuleById(id)` | GET | `/api/v1/admin/classification/rules/{id}` | 규칙 상세 |
| `createRule(data)` | POST | `/api/v1/admin/classification/rules` | 규칙 생성 |
| `updateRule(id, data)` | PUT | `/api/v1/admin/classification/rules/{id}` | 규칙 수정 |
| `toggleRule(id)` | PATCH | `/api/v1/admin/classification/rules/{id}/toggle` | 활성/비활성 토글 |
| `deleteRule(id)` | DELETE | `/api/v1/admin/classification/rules/{id}` | 규칙 삭제 |
| `classifyUnclassifiedArticles()` | POST | `/api/v1/admin/classification/classify` | 미분류 기사 일괄 분류 |
| `classifyArticle(articleId)` | POST | `/api/v1/admin/classification/classify/{articleId}` | 단일 기사 분류 |
| `getClassificationStats()` | GET | `/api/v1/admin/classification/stats` | 분류 통계 |

### hooks/useClassification.ts ✅

| Hook | 타입 | 성공 시 동작 | 설명 |
|------|------|------------|------|
| `useClassificationRules()` | `useQuery` | — | 전체 규칙 목록 (staleTime: 30초) |
| `useClassificationStats()` | `useQuery` | — | 분류 통계 (staleTime: 30초) |
| `useCreateRule()` | `useMutation` | invalidate + toast.success | 규칙 생성 |
| `useUpdateRule()` | `useMutation` | invalidate + toast.success | 규칙 수정 |
| `useToggleRule()` | `useMutation` | invalidate + toast.success | 규칙 토글 |
| `useDeleteRule()` | `useMutation` | invalidate + toast.success | 규칙 삭제 |
| `useClassifyArticles()` | `useMutation` | invalidate + toast.success | 일괄 분류 |
| `useClassifySingleArticle()` | `useMutation` | invalidate + toast.success | 단건 분류 |

**Query Key 팩토리 — `classificationKeys`:**
```
all       → ['classification']
rules()   → ['classification', 'rules']
rule(id)  → ['classification', 'rules', id]
stats()   → ['classification', 'stats']
```

### components/ ✅

| 컴포넌트 | 설명 |
|----------|------|
| `ClassificationRuleManager` | 분류 규칙 메인 컨테이너 (통계 카드 + 일괄 분류 버튼 + 규칙 카드 목록 + 생성/수정 다이얼로그) |
| `RuleCard` (내부) | 개별 규칙 카드 — 이름, 타입 아이콘, 테마 배지, 우선순위, 매칭 수, 활성/비활성 토글, 수정/삭제 버튼 |
| `CreateRuleDialog` (내부) | 규칙 생성 다이얼로그 — react-hook-form + Zod, ruleType에 따라 동적 config 폼 |
| `EditRuleDialog` (내부) | 규칙 수정 다이얼로그 — 기존 값 pre-fill |
| `RuleTypeIcon` (내부) | 규칙 타입별 아이콘 (KEYWORD→Tags, SOURCE_BASED→Database, AI_PROMPT→Brain) |
| `RuleConfigDisplay` (내부) | 규칙 config 상세 표시 (키워드 태그, 소스 ID 목록 등) |

**CreateRuleDialog 유효성 규칙 (Zod):**
| 필드 | 규칙 |
|------|------|
| `name` | `min(1) + max(200)` |
| `ruleType` | `enum: KEYWORD, SOURCE_BASED` |
| `themeId` | `number, min(1)` |
| `priority` | `number, min(1), max(1000)`, 기본 100 |
| `keywords` (KEYWORD) | 쉼표 구분 문자열 → 배열 변환 |
| `matchField` (KEYWORD) | `enum: TITLE_ONLY, CONTENT_ONLY, TITLE_AND_CONTENT` |
| `matchMode` (KEYWORD) | `enum: OR, AND` |
| `sourceIds` (SOURCE_BASED) | 쉼표 구분 숫자 → 배열 변환 |

---

## 📋 예정 기능

| 기능 | 폴더 | 설명 |
|------|------|------|
| 북마크 | `features/bookmarks/` | 뉴스 저장/관리 |
| 알림 | `features/notifications/` | 키워드/채널 알림 |
| 대시보드 통계 | `features/dashboard/` | 차트, 실시간 모니터링 |
