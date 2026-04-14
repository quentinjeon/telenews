# 🌐 FRONTEND AGENTS.MD — 프론트엔드 인덱스

**프로젝트**: TeleNews Frontend  
**기술 스택**: Next.js 16.1.6 + React 19.2.3 + TypeScript 5.x  
**최초 작성**: 2026-03-13  
**최종 업데이트**: 2026-04-14 (Phase 4.5 예정 — AI 콘텐츠 생성 UI: content/ feature 모듈 추가)

> 📌 이 문서는 **프론트엔드 인덱스**입니다.  
> 각 폴더별 상세 `agents.md`를 참조하세요.

---

## agents.md 맵

```
frontend/
├── AGENTS.md                            <- 이 파일 (인덱스)
└── src/
    ├── app/agents.md                    라우트별 페이지 상세
    ├── features/agents.md               기능별 API/Hook/Store/Component 상세
    └── shared/agents.md                 공용 컴포넌트, 훅, 유틸리티 상세
```

---

## 패키지 구조 (Feature-Sliced Design)

```
frontend/src/
├── app/                                 # Next.js App Router
│   ├── layout.tsx                       ✅ 루트 레이아웃 (Header + Sidebar + Footer)
│   ├── page.tsx                         ✅ 뉴스 피드 메인 (무한 스크롤)
│   ├── providers.tsx                    ✅ QueryClient + Toaster
│   ├── loading.tsx                      ✅ 로딩 스피너
│   ├── error.tsx                        ✅ 에러 페이지
│   ├── login/page.tsx                   ✅ 관리자 로그인
│   ├── articles/[id]/page.tsx           ✅ 뉴스 상세
│   └── (admin)/                         ✅ 관리자 영역 (인증 보호)
│       ├── layout.tsx                   ✅ 관리자 레이아웃 + 인증 가드
│       ├── dashboard/page.tsx           ✅ 대시보드 (통계, 시스템 상태)
│       ├── dashboard/channels/page.tsx  ✅ 소스·테마 통합 관리 (5탭)
│       ├── dashboard/curation/page.tsx  ✅ 뉴스 큐레이션 (수집+검토+발행)
│       ├── dashboard/themes/page.tsx    ✅ → /dashboard/channels 리다이렉트
│       ├── dashboard/contents/page.tsx          📋 예정 (Phase 4.5) 콘텐츠 생성 3-Step Wizard
│       └── dashboard/contents/list/page.tsx     📋 예정 (Phase 4.5) 생성 콘텐츠 목록
│
├── features/                            # 기능별 모듈
│   ├── articles/                        ✅ API + 무한스크롤 Hook + 필터 Store + 카드/목록/상세/검색 컴포넌트
│   ├── channels/                        ✅ API + CRUD Hook + 테이블 + RSS 소스 등록 다이얼로그
│   ├── curation/                        ✅ 큐레이션 대기열 + 통계 + 검토/발행/반려/보류 + 수동 수집
│   ├── themes/                          ✅ 테마 CRUD + 소스-테마 매핑 + RSS URL 검증
│   ├── classification/                  ✅ 분류 규칙 CRUD + 일괄/단건 분류 + 통계
│   ├── content/                         📋 예정 (Phase 4.5) AI 콘텐츠 생성 전체 모듈
│   │   ├── api/contentApi.ts            📋 POST(생성) + GET(목록/상세/상태) + PUT(수정) + 승인/반려
│   │   ├── components/
│   │   │   ├── ContentJobWizard.tsx     📋 3-Step Wizard 컨테이너
│   │   │   ├── SourceSelector.tsx       📋 수동/LATEST_N 소스 선택
│   │   │   ├── SourcePreviewList.tsx    📋 미리보기 기사 목록
│   │   │   ├── OutputFormatSelector.tsx 📋 출력 포맷 + 작업 제목 입력
│   │   │   ├── ContentResultPanel.tsx   📋 생성 결과 + 편집/승인/반려/재생성
│   │   │   ├── TwitterThreadPreview.tsx 📋 트위터 스레드 렌더링 (트윗별 카드)
│   │   │   ├── BlogPostPreview.tsx      📋 블로그 마크다운 렌더링
│   │   │   ├── ContentJobCard.tsx       📋 목록 페이지 카드
│   │   │   └── ContentJobStatusBadge.tsx 📋 상태 뱃지 (폴링 포함)
│   │   ├── hooks/
│   │   │   ├── useContentJobs.ts        📋 TanStack Query (목록/상세/상태폴링 3초)
│   │   │   ├── usePreviewSources.ts     📋 소스 미리보기 훅
│   │   │   └── useContentActions.ts     📋 승인/반려/수정 뮤테이션
│   │   ├── stores/
│   │   │   └── contentJobStore.ts       📋 Zustand: 위저드 단계 + 선택 소스 + 출력 설정
│   │   └── types/
│   │       └── content.types.ts         📋 ContentJob, GeneratedContent, OutputFormat 타입
│   └── auth/                            ✅ API + Zustand persist Store + useAuth Hook
│
├── shared/                              # 공통 모듈
│   ├── api/apiClient.ts                 ✅ Axios (JWT 자동 주입 + 401 갱신)
│   ├── components/layout/               ✅ Header, Sidebar, Footer
│   ├── components/common/               ✅ LoadingSpinner, EmptyState
│   ├── hooks/                           ✅ useDebounce, useIntersectionObserver
│   ├── lib/dateUtils.ts                 ✅ timeAgo, formatDate, formatShortDate
│   └── lib/htmlUtils.ts                 ✅ isHtmlContent, stripHtmlToText, contentToParagraphs
│
├── entities/                            # 도메인 타입 정의
│   ├── article.ts                       ✅ Article, ArticleCategory, CATEGORY_MAP 등
│   ├── channel.ts                       ✅ Channel, CreateChannelRequest 등
│   ├── auth.ts                          ✅ LoginRequest, LoginResponse
│   ├── classification.ts                ✅ CategoryRule, RuleConfig, ArticleTheme, ClassificationStats
│   ├── enums.ts                         ✅ RuleType, MatchField, MatchMode, TaggedBy
│   ├── common.ts                        ✅ ApiResponse<T>, ErrorDetail
│   └── content.ts                       📋 예정 ContentJob, GeneratedContent, OutputFormat, SelectionMode, ContentJobStatus, ContentStatus
│
├── components/ui/                       # shadcn/ui 컴포넌트
│   └── (badge, button, card, dialog, input, label, ...)  ✅ 18개
│
└── lib/utils.ts                         ✅ cn() 유틸리티
```

---

## 핵심 의존성

| 패키지 | 버전 | 용도 |
|---------|------|------|
| next | 16.1.6 | App Router 프레임워크 |
| react / react-dom | 19.2.3 | UI 라이브러리 |
| typescript | ^5 | 타입 안전성 |
| tailwindcss | ^4 | 스타일링 |
| @tanstack/react-query | 5.x | 서버 상태 관리 |
| zustand | 5.x | 클라이언트 상태 |
| axios | 1.x | HTTP 클라이언트 |
| react-hook-form + zod | 7.x / 3.x | 폼 관리 + 검증 |
| shadcn/ui | latest | UI 컴포넌트 |
| sonner | latest | Toast 알림 |
| date-fns | latest | 날짜 유틸리티 |
| lucide-react | latest | 아이콘 |

---

## 라우트 요약

| 라우트 | 인증 | 설명 | 상세 |
|--------|------|------|------|
| `/` | 공개 | 뉴스 피드 (무한 스크롤 + 카테고리) | `app/agents.md` |
| `/articles/[id]` | 공개 | 뉴스 상세 (AI 요약 + 원문) | `app/agents.md` |
| `/login` | 공개 | 관리자 로그인 폼 | `app/agents.md` |
| `/dashboard` | ADMIN | 통계 대시보드 | `app/agents.md` |
| `/dashboard/channels` | ADMIN | 소스·테마 통합 관리 (5탭) | `app/agents.md` |
| `/dashboard/curation` | ADMIN | 뉴스 큐레이션 (수집+검토+발행) | `app/agents.md` |
| `/dashboard/classification` | ADMIN | 분류 규칙 관리 (CRUD+일괄 분류) | `app/agents.md` |
| `/dashboard/themes` | ADMIN | → /dashboard/channels 리다이렉트 | `app/agents.md` |
| `/dashboard/contents` | ADMIN | 콘텐츠 생성 3-Step Wizard (Phase 4.5 예정) | `app/agents.md` |
| `/dashboard/contents/list` | ADMIN | 생성 콘텐츠 목록/관리 (Phase 4.5 예정) | `app/agents.md` |

---

## 개발 상태

### 완료 ✅
- [x] Next.js 프로젝트 초기화 + shadcn/ui + 핵심 패키지
- [x] 뉴스 피드 메인 (무한 스크롤, 카테고리 탭, 키워드 검색)
- [x] 뉴스 상세 페이지 (AI 요약 + 원본 + 키워드)
- [x] 뉴스 카드/상세 이미지 표시 (썸네일 + 히어로 이미지)
- [x] HTML/텍스트 콘텐츠 안전 렌더링 (htmlUtils.ts)
- [x] 무한 스크롤 중복 기사 제거 (id 기반 dedup)
- [x] TanStack Query staleTime 최적화 (30초 + refetchOnWindowFocus)
- [x] 관리자 로그인 + JWT 인증 상태 관리 (Zustand persist)
- [x] API 클라이언트 JWT 토큰 자동 주입 + 401 갱신 인터셉터
- [x] 관리자 대시보드 (통계 카드, 채널 목록, 시스템 상태)
- [x] 채널/소스 관리 (등록/활성화/비활성화/삭제 + RSS 소스 등록)
- [x] 소스·테마 통합 관리 UI (5개 탭)
- [x] 테마 CRUD UI (생성/수정/삭제/활성화·비활성화)
- [x] 소스-테마 매핑 UI (체크박스 다이얼로그)
- [x] RSS URL 검증 + 미리보기 UI
- [x] 뉴스 큐레이션 UI (통계 카드 + 아티클 카드 + 일괄 발행)
- [x] 큐레이션 수동 수집 버튼 ("수집하기")
- [x] 큐레이션 아티클 카드에 소스명 배지 표시
- [x] 공통 레이아웃 (Header + Sidebar + Footer) + 반응형
- [x] SPA 라우팅 수정 (Sidebar/Header Link 컴포넌트화)
- [x] 로딩/에러 페이지
- [x] 비동기 RSS 수집 UI (폴링 기반 진행 상태, 완료/실패 배지)
- [x] 수집 상태 폴링 Hook (3초 간격, RUNNING 시만 활성)
- [x] 수집 완료/실패 토스트 + 중복 토스트 방지 (ref 기반)
- [x] 중복 수집 요청 차단 (409 처리 + 경고 토스트)
- [x] 분류 규칙 CRUD UI (ClassificationRuleManager — 규칙 카드 + 생성/수정 다이얼로그)
- [x] 분류 규칙 API 클라이언트 + React Query hooks (classificationApi, useClassification)
- [x] 분류 규칙 타입별 동적 폼 (KEYWORD, SOURCE_BASED)
- [x] 미분류 기사 일괄 분류 트리거 + 통계 카드
- [x] 분류 규칙 엔티티/열거형 타입 정의 (classification.ts, enums.ts)

### 예정 📋 — Phase 4.5: AI 콘텐츠 생성 UI
- [ ] `entities/content.ts` — ContentJob, GeneratedContent, OutputFormat, SelectionMode, ContentJobStatus, ContentStatus 타입 정의
- [ ] `features/content/api/contentApi.ts` — POST 생성 + GET 목록/상세/상태 + PUT 수정 + 승인/반려 API
- [ ] `features/content/stores/contentJobStore.ts` — Zustand: 위저드 단계(1/2/3) + 선택 소스 + 출력 설정
- [ ] `features/content/hooks/useContentJobs.ts` — TanStack Query (목록/상세/상태 폴링 3초)
- [ ] `features/content/hooks/useContentActions.ts` — 승인/반려/수정 mutation
- [ ] `features/content/components/ContentJobWizard.tsx` — 3-Step Wizard 컨테이너
- [ ] `features/content/components/SourceSelector.tsx` — 수동/LATEST_N 소스 선택 + 미리보기
- [ ] `features/content/components/OutputFormatSelector.tsx` — 포맷 카드 + 작업 제목 입력
- [ ] `features/content/components/ContentResultPanel.tsx` — 생성 결과 + 편집/승인/반려/재생성
- [ ] `features/content/components/TwitterThreadPreview.tsx` — 트윗별 카드 렌더링
- [ ] `features/content/components/BlogPostPreview.tsx` — 마크다운 블로그 렌더링
- [ ] `features/content/components/ContentJobCard.tsx` — 목록 카드 (포맷 뱃지 + 상태 뱃지 + 품질 점수)
- [ ] `app/(admin)/dashboard/contents/page.tsx` — 3-Step Wizard 페이지 (CSR)
- [ ] `app/(admin)/dashboard/contents/list/page.tsx` — 생성 콘텐츠 목록 (CSR)
- [ ] Sidebar에 "콘텐츠 만들기" 메뉴 추가

### 기타 예정 📋
- [ ] 뉴스피드 테마 필터 UI
- [ ] 열람 히스토리 + 조회수 표시
- [ ] 자동 발행 규칙 관리 UI
- [ ] 북마크 기능
- [ ] 테스트 (Vitest + Playwright)
- [ ] 다크모드 토글

---

## 코드-문서 동기화 규칙

1. **새 파일/컴포넌트 추가** → 해당 폴더의 `agents.md` 업데이트
2. **패키지 추가/제거** → 이 인덱스의 핵심 의존성 업데이트
3. **라우트 추가** → `app/agents.md` + 이 인덱스의 라우트 요약 업데이트
4. **규칙**: 각 `agents.md`는 자기 폴더 범위만 관리 (중복 최소화)
