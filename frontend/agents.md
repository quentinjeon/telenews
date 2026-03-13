# 🌐 FRONTEND AGENTS.MD

**프로젝트**: TeleNews Frontend  
**기술 스택**: Next.js 16.1.6 + React 19.2.3 + TypeScript 5.x  
**최초 작성**: 2026-03-13  
**최종 업데이트**: 2026-03-13

---

## 패키지 구조 (Feature-Sliced Design)

```
frontend/
├── package.json                              ✅ 완료
├── tsconfig.json                             ✅ 완료
├── next.config.ts                            ✅ 완료
├── postcss.config.mjs                        ✅ 완료
├── eslint.config.mjs                         ✅ 완료
├── components.json                           ✅ 완료 (shadcn/ui)
├── agents.md                                 ✅ 완료 (이 파일)
├── .env.local                                ✅ 완료
└── src/
    ├── app/                                  # Next.js App Router
    │   ├── layout.tsx                        ✅ 완료 (루트 레이아웃 + Provider)
    │   ├── page.tsx                          ✅ 완료 (메인 뉴스 피드)
    │   ├── globals.css                       ✅ 완료 (shadcn/ui 테마)
    │   ├── favicon.ico                       ✅ 완료
    │   ├── providers.tsx                     ✅ 완료 (QueryClient + Toaster)
    │   ├── loading.tsx                       ✅ 완료
    │   ├── error.tsx                         ✅ 완료
    │   └── articles/
    │       └── [id]/
    │           └── page.tsx                  ✅ 완료 (뉴스 상세)
    │
    ├── features/                             # 기능별 모듈
    │   ├── articles/
    │   │   ├── api/
    │   │   │   └── articleApi.ts             ✅ 완료
    │   │   ├── components/
    │   │   │   ├── ArticleCard.tsx           ✅ 완료
    │   │   │   ├── ArticleCardSkeleton.tsx   ✅ 완료
    │   │   │   ├── ArticleList.tsx           ✅ 완료 (무한 스크롤)
    │   │   │   ├── ArticleDetail.tsx         ✅ 완료
    │   │   │   └── ArticleSearch.tsx         ✅ 완료 (카테고리 탭)
    │   │   ├── hooks/
    │   │   │   ├── useArticleList.ts         ✅ 완료 (무한 스크롤 + 검색)
    │   │   │   └── useArticleDetail.ts       ✅ 완료
    │   │   └── stores/
    │   │       └── articleFilterStore.ts     ✅ 완료 (Zustand)
    │   └── channels/
    │       └── api/
    │           └── channelApi.ts             ✅ 완료
    │
    ├── shared/                               # 공통 모듈
    │   ├── api/
    │   │   ├── apiClient.ts                  ✅ 완료 (Axios 인스턴스)
    │   │   └── apiTypes.ts                   ✅ 완료
    │   ├── components/
    │   │   ├── layout/
    │   │   │   ├── Header.tsx                ✅ 완료 (검색 + 모바일 메뉴)
    │   │   │   ├── Footer.tsx                ✅ 완료
    │   │   │   └── Sidebar.tsx               ✅ 완료 (카테고리 네비)
    │   │   └── common/
    │   │       ├── LoadingSpinner.tsx         ✅ 완료
    │   │       └── EmptyState.tsx            ✅ 완료
    │   ├── hooks/
    │   │   ├── useDebounce.ts                ✅ 완료
    │   │   └── useIntersectionObserver.ts    ✅ 완료
    │   └── lib/
    │       └── dateUtils.ts                  ✅ 완료
    │
    ├── entities/                             # 도메인 엔티티 타입
    │   ├── article.ts                        ✅ 완료
    │   ├── channel.ts                        ✅ 완료
    │   └── common.ts                         ✅ 완료
    │
    ├── components/                           # shadcn/ui 컴포넌트
    │   └── ui/
    │       ├── badge.tsx                     ✅ 완료
    │       ├── button.tsx                    ✅ 완료
    │       ├── card.tsx                      ✅ 완료
    │       ├── input.tsx                     ✅ 완료
    │       ├── scroll-area.tsx               ✅ 완료
    │       ├── separator.tsx                 ✅ 완료
    │       ├── sheet.tsx                     ✅ 완료
    │       ├── skeleton.tsx                  ✅ 완료
    │       ├── sonner.tsx                    ✅ 완료
    │       └── tabs.tsx                      ✅ 완료
    │
    └── lib/
        └── utils.ts                          ✅ 완료 (cn 유틸리티)
```

---

## 핵심 의존성

| 패키지 | 버전 | 용도 | 상태 |
|---------|------|------|------|
| next | 16.1.6 | App Router 프레임워크 | ✅ 설치됨 |
| react / react-dom | 19.2.3 | UI 라이브러리 | ✅ 설치됨 |
| typescript | ^5 | 타입 안전성 | ✅ 설치됨 |
| tailwindcss | ^4 | 스타일링 | ✅ 설치됨 |
| @tanstack/react-query | 5.x | 서버 상태 관리 | ✅ 설치됨 |
| zustand | 5.x | 클라이언트 상태 | ✅ 설치됨 |
| axios | 1.x | HTTP 클라이언트 | ✅ 설치됨 |
| react-hook-form | 7.x | 폼 관리 | ✅ 설치됨 |
| zod | 3.x | 스키마 검증 | ✅ 설치됨 |
| @hookform/resolvers | latest | Zod + RHF 연동 | ✅ 설치됨 |
| shadcn/ui (@base-ui) | latest | UI 컴포넌트 | ✅ 설치됨 |
| sonner | latest | Toast 알림 | ✅ 설치됨 |
| date-fns | latest | 날짜 유틸리티 | ✅ 설치됨 |
| lucide-react | latest | 아이콘 | ✅ 설치됨 |

---

## 현재 구현 상태

### 완료 ✅
- [x] Next.js 프로젝트 초기화 (App Router + TypeScript + Tailwind CSS)
- [x] shadcn/ui 설정 + 핵심 UI 컴포넌트 설치
- [x] 추가 패키지 설치 (TanStack Query, Zustand, Axios 등)
- [x] 도메인 엔티티 타입 정의 (article, channel, common)
- [x] API 클라이언트 설정 (Axios + 인터셉터)
- [x] TanStack Query 무한 스크롤 hooks
- [x] Zustand 필터 상태 관리 스토어
- [x] 공통 레이아웃 (Header + Sidebar + Footer)
- [x] 뉴스 피드 메인 페이지 (무한 스크롤, 카테고리 탭)
- [x] 뉴스 상세 페이지 (AI 요약 + 원본 + 키워드)
- [x] 카테고리 필터링 + 키워드 검색 (디바운스)
- [x] 로딩/에러 페이지
- [x] 반응형 레이아웃 (모바일 Sheet 메뉴)
- [x] 빌드 성공 확인

### 예정 📋
- [ ] 채널 관리 페이지 (관리자 대시보드)
- [ ] 대시보드 통계 페이지
- [ ] JWT 인증 연동
- [ ] 북마크 기능
- [ ] 테스트 (Vitest + Playwright)
- [ ] 다크모드 토글
- [ ] PWA 설정

---

## 코드-문서 동기화 규칙

이 `agents.md` 파일은 다음 상황에서 반드시 업데이트:
1. 새 파일/컴포넌트 추가 시 → 구조 다이어그램 업데이트
2. 패키지 추가/제거 시 → 핵심 의존성 섹션 업데이트
3. 기능 완료 시 → 구현 상태 업데이트
4. 주요 기술 결정 시 → 결정 사항 기록
