# 🛠️ Shared — agents.md

**역할**: 여러 Feature에서 공통으로 사용하는 API 클라이언트, 레이아웃, 유틸리티, 커스텀 훅  
**의존 규칙**: `shared/`는 `features/`에 의존 **금지** (역방향 의존)  
**최종 업데이트**: 2026-03-14 (Phase 2.8 — useIntersectionObserver callback ref 패턴 리팩터링)

---

## api/ — HTTP 클라이언트

### apiClient.ts ✅

| 항목 | 설명 |
|------|------|
| **라이브러리** | Axios |
| **baseURL** | `NEXT_PUBLIC_API_BASE_URL` 또는 `http://localhost:8080` |
| **timeout** | 10초 |
| **Content-Type** | `application/json` |

**Request 인터셉터 (JWT 자동 주입):**
```
1. localStorage 'telenews-auth' → Zustand persist 상태 파싱
2. accessToken 존재 → Authorization: Bearer {token} 헤더 추가
3. SSR 환경 (typeof window === 'undefined') → 스킵
```

**Response 인터셉터 (401 자동 갱신):**
```
1. 401 응답 + _retry 아직 안 했을 때
2. refreshToken으로 POST /api/v1/auth/refresh 호출
3. 성공 → localStorage 업데이트 + 원래 요청 재시도
4. 실패 → localStorage 삭제 + /login 리다이렉트
```

### apiTypes.ts ✅

| 타입 | 설명 |
|------|------|
| (공유 API 타입 정의 — `entities/common.ts`와 연계) | |

---

## components/layout/ — 레이아웃 컴포넌트

### Header.tsx ✅

| 항목 | 설명 |
|------|------|
| **위치** | sticky top-0, z-50, backdrop-blur |
| **모바일 메뉴** | `Sheet` (좌측 슬라이드) → `Sidebar` 렌더링 |
| **로고** | 📡 TeleNews (/ 링크) |
| **검색** | 아이콘 클릭 → Input 확장 → 디바운스(400ms) → `articleFilterStore.setKeyword` |
| **알림 버튼** | 📋 예정 (Bell 아이콘만 표시) |
| **의존성** | `useArticleFilterStore`, `useDebounce`, `Sidebar` |

### Sidebar.tsx ✅

| 항목 | 설명 |
|------|------|
| **역할** | 카테고리 필터 네비게이션 |
| **전체 뉴스** | `setCategory(null)` — 필터 해제 |
| **카테고리 버튼** | `ALL_CATEGORIES` (10개) — 이모지 + 라벨, 선택 시 highlight |
| **하단 링크** | `/dashboard` (관리자 대시보드), `/dashboard/curation` (뉴스 큐레이션) |
| **스타일** | 선택된 카테고리: `bg-primary text-primary-foreground` |
| **의존성** | `useArticleFilterStore`, `CATEGORY_MAP` |

### Footer.tsx ✅

| 항목 | 설명 |
|------|------|
| **내용** | © 2026 TeleNews + 이용약관/개인정보처리방침 링크 |
| **스타일** | border-t, py-6, 반응형 (col → row) |

---

## components/common/ — 공통 UI 컴포넌트

### LoadingSpinner.tsx ✅

| Props | 타입 | 기본값 | 설명 |
|-------|------|--------|------|
| `className` | `string?` | — | 추가 CSS 클래스 |
| `size` | `'sm' \| 'md' \| 'lg'` | `'md'` | 크기 (4/8/12) |

**렌더링:** `animate-spin rounded-full border-2 border-muted border-t-primary`

### EmptyState.tsx ✅

| Props | 타입 | 설명 |
|-------|------|------|
| `title` | `string` | 제목 텍스트 |
| `description` | `string?` | 설명 텍스트 |

---

## hooks/ — 공용 커스텀 훅

### useDebounce.ts ✅

```typescript
function useDebounce<T>(value: T, delay?: number): T
```

| 파라미터 | 기본값 | 설명 |
|----------|--------|------|
| `value` | — | 디바운스할 값 |
| `delay` | 300ms | 지연 시간 |

**용도:** Header 검색, 필터 입력 등 실시간 API 호출 방지

### useIntersectionObserver.ts ✅

```typescript
function useIntersectionObserver<T extends HTMLElement>(
  options?: { threshold?: number; rootMargin?: string }
): { ref: (node: T | null) => void; isIntersecting: boolean }
```

| 옵션 | 기본값 | 설명 |
|------|--------|------|
| `threshold` | 0.1 | 요소 가시 비율 |
| `rootMargin` | `'100px'` | 미리 감지 마진 |

**구현 패턴:** callback ref — `useCallback`으로 DOM 노드 변경 시 IntersectionObserver 자동 재생성  
**이전 패턴 (버그):** `useRef` + `useEffect` — 조건부 렌더링 시 ref가 null로 남아 observer 미등록  
**용도:** `ArticleList` 무한 스크롤 — 바닥 감지용 sentinel div에 ref 바인딩

---

## lib/ — 유틸리티 함수

### dateUtils.ts ✅

| 함수 | 입력 | 출력 | 예시 |
|------|------|------|------|
| `timeAgo(dateString)` | `string \| null` | `"5분 전"` | null → `"발행 예정"` |
| `formatDate(dateString)` | `string \| null` | `"2026년 3월 13일 14:30"` | null → `"-"` |
| `formatShortDate(dateString)` | `string \| null` | `"3/13 14:30"` | null → `"-"` |

**라이브러리:** `date-fns` + `date-fns/locale/ko` (한국어)
