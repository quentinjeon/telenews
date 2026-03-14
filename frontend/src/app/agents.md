# 🗺️ App Router — agents.md

**프레임워크**: Next.js App Router  
**렌더링 기본**: CSR (`'use client'` 컴포넌트 중심)  
**인증 보호**: `(admin)` 그룹 → `useAuthStore` 기반 클라이언트 가드  
**최종 업데이트**: 2026-03-14 (Phase 2.7 — 분류 규칙 관리 라우트 추가)

---

## 라우트 맵

```
/                               → page.tsx          (뉴스 피드 메인)
/articles/[id]                  → articles/[id]/page.tsx  (뉴스 상세)
/login                          → login/page.tsx    (관리자 로그인)
/(admin)/dashboard              → (admin)/dashboard/page.tsx  (대시보드)
/(admin)/dashboard/channels     → (admin)/dashboard/channels/page.tsx  (소스·테마 관리)
/(admin)/dashboard/themes      → (admin)/dashboard/themes/page.tsx    (→ /dashboard/channels 리다이렉트)
/(admin)/dashboard/curation    → (admin)/dashboard/curation/page.tsx  (뉴스 큐레이션)
/(admin)/dashboard/classification → (admin)/dashboard/classification/page.tsx (분류 규칙 관리)
```

---

## 루트 파일

### layout.tsx ✅ (Server Component)

| 항목 | 설명 |
|------|------|
| **역할** | 전체 앱 루트 레이아웃 |
| **폰트** | `Geist Sans` + `Geist Mono` (Google Fonts) |
| **메타데이터** | `TeleNews — 텔레그램 금융 뉴스 AI 큐레이션` |
| **구조** | `Providers` > `Header` + `Sidebar(데스크톱)` + `main` + `Footer` |
| **Sidebar** | 데스크톱만 표시 (`hidden md:block`), sticky, 너비 60 (w-60) |
| **lang** | `ko` |

### providers.tsx ✅ (Client Component)

| Provider | 설정 |
|----------|------|
| `QueryClientProvider` | staleTime: 2분, retry: 2, refetchOnWindowFocus: false |
| `Toaster` (sonner) | position: top-right, richColors, closeButton, duration: 3초 |

### loading.tsx ✅

| 내용 | `LoadingSpinner size="lg"`, min-h-[60vh] 중앙 정렬 |

### error.tsx ✅ (Client Component)

| 내용 | `AlertTriangle` 아이콘 + 에러 메시지 + "다시 시도" 버튼 (`reset()`) |

---

## / — 뉴스 피드 메인 (page.tsx) ✅

| 항목 | 설명 |
|------|------|
| **렌더링** | Client (`'use client'`) |
| **레이아웃** | max-w-6xl, 패딩 |
| **구성 요소** | 페이지 헤더 + `ArticleCategoryTabs` + `Separator` + 필터 상태 표시 + `ArticleList` |
| **의존성** | `useArticleFilterStore` (keyword, category 감지) |

**필터 상태 표시:** keyword/category 중 하나라도 있으면 "검색: {keyword}" / "카테고리: {cat}" 표시

---

## /articles/[id] — 뉴스 상세 (page.tsx) ✅

| 항목 | 설명 |
|------|------|
| **렌더링** | Client (`'use client'`) |
| **동적 라우트** | `params: Promise<{ id: string }>` → `use(params)` |
| **유효성 검사** | `parseInt(id, 10)` → NaN 또는 ≤ 0 → 에러 메시지 |
| **위임** | `<ArticleDetail articleId={articleId} />` |

---

## /login — 관리자 로그인 (page.tsx) ✅

| 항목 | 설명 |
|------|------|
| **렌더링** | Client (`'use client'`) |
| **폼** | react-hook-form + Zod (`username: min(1)`, `password: min(1)`) |
| **인증** | `useLogin()` mutation → 성공 시 토큰 저장 → `/dashboard` 리다이렉트 |
| **이미 로그인** | `useEffect` → `isAuthenticated` → `/dashboard` 리다이렉트 |
| **UI** | Card + Lock 아이콘 + User/Lock 아이콘 Input + 로그인 버튼 |

---

## (admin)/ — 관리자 영역 (Route Group)

### layout.tsx ✅ (Client Component)

| 항목 | 설명 |
|------|------|
| **인증 가드** | `useAuthStore.isAuthenticated` → false면 `router.replace('/login')` |
| **사이드바** | 관리자 전용 네비게이션 (대시보드, 채널 관리) — Settings 아이콘 + 활성 라우트 하이라이트 |
| **하단** | 사용자 이름 표시 + "뉴스 피드로 돌아가기" + "로그아웃" 버튼 |
| **네비** | `adminNavItems` 배열 → `pathname` 비교로 active 판별 |

**adminNavItems:**
| href | label | icon |
|------|-------|------|
| `/dashboard` | 대시보드 | LayoutDashboard |
| `/dashboard/channels` | 소스·테마 관리 | Radio |
| `/dashboard/curation` | 뉴스 큐레이션 | FileSearch |
| `/dashboard/classification` | 분류 규칙 관리 | ListTree |

### dashboard/page.tsx ✅

| 항목 | 설명 |
|------|------|
| **역할** | 관리자 메인 대시보드 |
| **통계 카드** (4개) | 전체 채널, 활성 채널, 비활성 채널, 수집된 뉴스(📋 예정) |
| **등록 채널 목록** | 최대 5개 표시 + "전체 보기" 링크 (`/dashboard/channels`) |
| **시스템 상태** | 백엔드 API, DB, Kafka, Redis — 각각 상태 표시 (현재 미확인/예정) |
| **의존성** | `useChannelList()` |

**StatCard 컴포넌트:**
| Props | 타입 | 설명 |
|-------|------|------|
| `title` | `string` | 통계 제목 |
| `value` | `number \| undefined` | 수치 (undefined → Skeleton) |
| `icon` | `ReactNode` | 아이콘 |
| `description` | `string` | 설명 |
| `placeholder` | `string?` | value 없을 때 대체 텍스트 |

**SystemStatusRow 컴포넌트:**
| status | 색상 | 텍스트 |
|--------|------|--------|
| `online` | 초록 | 온라인 |
| `offline` | 빨강 | 오프라인 |
| `unknown` | 노랑 | 미확인 |
| `planned` | 회색 | 예정 |

### dashboard/channels/page.tsx ✅ (소스·테마 관리 통합)

| 항목 | 설명 |
|------|------|
| **역할** | 소스·테마 통합 관리 (5개 탭) |
| **구성** | 페이지 헤더 + `Tabs`: 소스 목록, 텔레그램, RSS 소스, 테마 관리, 소스-테마 매핑 |
| **기능** | 채널 등록/활성화·비활성화/삭제, RSS 소스 등록, 테마 CRUD, 소스-테마 매핑 |
| **의존성** | `ChannelTable`, `AddChannelDialog`, `AddRssSourceDialog`, `ThemeManager`, `SourceThemeOverview` |

### dashboard/themes/page.tsx ✅ (리다이렉트)

| 항목 | 설명 |
|------|------|
| **역할** | `/dashboard/channels`로 자동 리다이렉트 (테마 관리가 채널 관리에 통합됨) |

### dashboard/curation/page.tsx ✅

| 항목 | 설명 |
|------|------|
| **역할** | 뉴스 큐레이션 (AI 수집 뉴스 검토 → 발행/반려/보류) + 수동 수집 |
| **구성** | 페이지 헤더 + `CurationQueue` (통계 카드 + 수집하기 버튼 + 탭 필터 + 아티클 카드 목록) |
| **기능** | 수동 RSS 수집(수집하기 버튼), 검토 시작, 발행, 반려(사유 입력), 보류(노트 입력), 일괄 발행, 상태별 필터링, 페이지네이션 |
| **헤더 안내** | "RSS 뉴스는 자동 수집됩니다" |
| **의존성** | `CurationQueue`, `CurationStatsCards`, `CurationArticleCard`, `useCuration` hooks |

---

### dashboard/classification/page.tsx ✅

| 항목 | 설명 |
|------|------|
| **역할** | 분류 규칙 관리 (CRUD + 일괄 분류 + 통계) |
| **구성** | 페이지 헤더 + `ClassificationRuleManager` |
| **기능** | 규칙 목록 카드, 규칙 생성/수정/삭제, 활성/비활성 토글, 미분류 기사 일괄 분류, 분류 통계 |
| **의존성** | `ClassificationRuleManager`, `useClassification` hooks |

---

## 📋 예정 라우트

| 라우트 | 설명 |
|--------|------|
| `/bookmarks` | 북마크한 뉴스 목록 |
| `/settings` | 사용자 설정 |
| `/(admin)/dashboard/scrape` | 수동 스크래핑 실행 |
| `/(admin)/dashboard/stats` | 상세 통계/모니터링 |
