# 🤖 AGENTS.MD — 루트 인덱스 문서

**프로젝트**: TeleNews — 다중 소스 투자 인사이트 플랫폼  
**최초 작성**: 2026-03-13 
**최종 업데이트**: 2026-05-18 (콘텐츠 만들기 위저드 프롬프트 제어 + 트위터 X 스타일 + URL footer + AI 제목 추천) 
**버전**: v5.3.4 (Phase 4.5 Prompt Control — content-make-prompt-control PRD v1.0.0 반영)

> 📌 이 문서는 **전체 프로젝트 인덱스**입니다.  
> 각 폴더별 상세 `agents.md`를 참조하세요.

---

## agents.md 맵 (전체 인덱스)

```
snu_eng_study_grade1/
├── agents.md                                        ← 이 파일 (인덱스)
│
├── backend/
│   ├── agents.md                                    ← 백엔드 인덱스
│   └── src/
│       ├── main/kotlin/com/telenews/
│       │   ├── domain/agents.md                     🔴 도메인 엔티티 상세
│       │   ├── application/agents.md                🟡 유즈케이스 상세
│       │   ├── infrastructure/agents.md             🟢 어댑터/인프라 상세
│       │   └── presentation/agents.md               🔵 API/설정 상세
│       └── test/kotlin/com/telenews/
│           └── agents.md                            🧪 테스트 전략 상세
│
└── frontend/
    ├── AGENTS.md                                    ← 프론트엔드 인덱스
    └── src/
        ├── app/agents.md                            🗺️ 라우트별 상세
        ├── features/agents.md                       📦 기능별 상세
        └── shared/agents.md                         🛠️ 공용 컴포넌트/훅 상세
```

---

## 시스템 아키텍처 개요

```
┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐
│ 텔레그램 채널  │  │ RSS 소스 19개 │  │ DART 전자공시  │  │ 증권사 리서치  │
└──────┬───────┘  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘
       │ Bot API         │ HTTP/XML        │ DART API        │ RSS/HTML
       ▼                 ▼                 ▼                 ▼
┌─────────────────────────────────────────────────────────────────┐
│        수집 스케줄러 + 정규화 레이어 (통합 콘텐츠 파이프라인)        │
│        - 텔레그램: 5분  |  RSS: 10분  |  DART: 10분              │
│        - content_type: NEWS / DISCLOSURE / RESEARCH             │
│        - 중복 방지: URL + content_hash (SHA-256)                 │
└──────────────────────────┬──────────────────────────────────────┘
                           │ 단일 articles 테이블 저장
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              AI Summarizer (OpenAI GPT-4o-mini)                 │
│              - content_type별 프롬프트 분기                       │
│              - 요약 / 키워드 / 카테고리 / 중요도 / 감성 분석        │
│              - 종목 자동 태깅 (stockTags)                         │
└──────────────────────────┬──────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│         큐레이션 워크플로우 (Admin Dashboard)                      │
│         DRAFT → SUMMARIZED → IN_REVIEW → PUBLISHED / REJECTED   │
│         - 공시/리서치 HIGH → AUTO_PUBLISHED (자동 발행)            │
│         - 수동 수집 트리거  |  테마 관리  |  소스-테마 매핑           │
└──────────────────────────┬──────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              REST API (Spring Boot 3.4.3 + Kotlin)              │
│              - JWT 인증 / 페이지네이션 / 검색                      │
│              - 테마 CRUD / 소스-테마 매핑 / RSS 검증                │
│              - 종목 API / 관심종목 / 포트폴리오 (Phase 4+)          │
└──────────────────────────┬──────────────────────────────────────┘
                           │ HTTPS
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              Next.js Frontend                                    │
│              - 통합 피드 (테마 × 콘텐츠유형 2차원 필터)              │
│              - 관리자: 소스·테마 관리, 뉴스 큐레이션                  │
│              - 종목 타임라인 / 관심종목 / 일일 브리핑 (Phase 4+)     │
└─────────────────────────────────────────────────────────────────┘
```

---

## 주요 도메인 개념

### 핵심 엔티티

| 엔티티 | 설명 | 상세 문서 |
|--------|------|----------|
| `Channel` | 뉴스소스 (텔레그램 + RSS 언론사) | `domain/agents.md` |
| `RawMessage` | 텔레그램에서 수집된 원본 메시지 | `domain/agents.md` |
| `Article` | AI 요약 처리된 뉴스 아티클 + 큐레이션 상태 | `domain/agents.md` |
| `Theme` | 뉴스 테마/카테고리 (경제, IT, 부동산 등) | `domain/agents.md` |
| `CategoryRule` | 기사 자동 분류 규칙 (키워드/소스/AI 기반) | `domain/agents.md` |
| `ArticleTheme` | 기사-테마 매핑 (분류 결과) | `domain/agents.md` |
| `StockPrice` | 종목별 일봉 OHLCV 주가 데이터 (캔들 차트) | `domain/agents.md` |
| `StockNewsDailySummary` | 종목별·날짜별 뉴스 밀도 캐시 (차트 마커) | `domain/agents.md` |
| `ContentGenerationJob` | AI 콘텐츠 생성 작업 마스터 (Phase 4.5) | `domain/agents.md` |
| `ContentJobSource` | 생성 작업에 사용된 articles 스냅샷 (N:M) (Phase 4.5) | `domain/agents.md` |
| `GeneratedContent` | 생성된 최종 콘텐츠 (TWITTER/BLOG) (Phase 4.5) | `domain/agents.md` |
| `PromptTemplate` | AI 프롬프트 버전 관리 엔티티 (Phase 4.6) | `domain/agents.md` |
| `PromptDryRunLog` | 드라이런 실행 이력 (Phase 4.6) | `domain/agents.md` |
| `CategoryAnchor` | 카테고리별 anchor 텍스트 + bge-m3 임베딩 + 가중치 (Phase 4.9) | `domain/agents.md` |
| `CategoryScore` | 단일 기사 × 카테고리 점수 (디버그/저신뢰 추적) (Phase 4.9) | `domain/agents.md` |

### 핵심 유즈케이스

| 유즈케이스 | 설명 | 상세 문서 |
|------------|------|----------|
| `ManageChannelUseCase` | 채널/소스 CRUD + RSS 검증 | `application/agents.md` |
| `ScrapeChannelsUseCase` | 텔레그램 메시지 수집 | `application/agents.md` |
| `CollectRssFeedsUseCase` | RSS 피드 자동/수동 수집 | `application/agents.md` |
| `ProcessArticleUseCase` | AI 요약 → 아티클 생성 | `application/agents.md` |
| `CurateArticleUseCase` | 큐레이션 워크플로우 (검토/발행/반려/보류) | `application/agents.md` |
| `GetArticlesUseCase` | 뉴스 조회/검색 | `application/agents.md` |
| `ManageThemeUseCase` | 테마 CRUD + 소스-테마 매핑 | `application/agents.md` |
| `RssCollectionJobService` | 비동기 RSS 수집 Job 관리 (상태 추적, 동시 실행 방지) | `application/agents.md` |
| `ManageCategoryRuleUseCase` | 분류 규칙 CRUD + 활성/비활성 토글 | `application/agents.md` |
| `ClassifyArticleUseCase` | 기사 자동 분류 실행 (단일/일괄/전체 재분류) + 유니크 통계 | `application/agents.md` |
| `GetStockPricesUseCase` | 종목 주가(OHLCV) 조회 (기간별 캔들 데이터) | `application/agents.md` |
| `GetStockNewsByDateUseCase` | 종목별·날짜별 관련 뉴스/공시/리서치 조회 | `application/agents.md` |
| `GetNewsDensityUseCase` | 종목별 뉴스 밀도 조회 (차트 마커용) | `application/agents.md` |
| `CreateContentJobUseCase` | 콘텐츠 생성 작업 시작 (MANUAL/LATEST_N 소스 선택) (Phase 4.5) | `application/agents.md` |
| `PreviewSourcesUseCase` | 소스 미리보기 (생성 전 조건별 기사 목록 확인) (Phase 4.5) | `application/agents.md` |
| `RefineSourcesUseCase` | Prompt Layer 1 실행 (기사 → refined_context JSON) (Phase 4.5) | `application/agents.md` |
| `GenerateContentUseCase` | Prompt Layer 2 실행 (refined_context → 포맷별 콘텐츠) (Phase 4.5) | `application/agents.md` |
| `ApproveContentUseCase` | 생성 콘텐츠 승인/반려 워크플로우 (Phase 4.5) | `application/agents.md` |
| `GetPromptTemplatesUseCase` | 프롬프트 목록/버전/드라이런 이력 조회 (Phase 4.6) | `application/agents.md` |
| `UpdatePromptTemplateUseCase` | 프롬프트 수정 + 새 버전 생성 (Phase 4.6) | `application/agents.md` |
| `ActivatePromptVersionUseCase` | 특정 버전 활성화 + Redis 캐시 무효화 (Phase 4.6) | `application/agents.md` |
| `RollbackPromptVersionUseCase` | 이전 버전으로 롤백 (Phase 4.6) | `application/agents.md` |
| `DryRunPromptUseCase` | 프롬프트 드라이런 실행 + 일일 횟수 제한 (Phase 4.6) | `application/agents.md` |
| `EmbedCategoryAnchorsUseCase` | 카테고리 anchor → bge-m3 임베딩 자동 생성 (Phase 4.9) | `application/agents.md` |
| `HybridClassifyArticleUseCase` | 키워드 + 임베딩 + 소스 가중 합산 분류 (Phase 4.9) | `application/agents.md` |
| `ManageCategoryAnchorUseCase` | anchor 텍스트/가중치 CRUD + 즉시 재임베딩 (Phase 4.9) | `application/agents.md` |

---

## 프로젝트 구조

```
snu_eng_study_grade1/
├── .cursor/rules/                     # Cursor 규칙 (.mdc)
│   ├── project.mdc                    # 전체 프로젝트 규칙
│   ├── backend.mdc                    # 백엔드 개발 규칙
│   ├── frontend.mdc                   # 프론트엔드 개발 규칙
│   ├── workflow.mdc                   # 워크플로우 설계 규칙
│   └── db-lite.mdc                    # DB 설계 규칙
├── Docs/
│   ├── prd/                           # PRD (문제 정의)
│   └── design/                        # Design (시스템 설계)
├── eval/                              # Eval (검증 기준)
├── agents.md                          # AI 행동 규칙 (이 파일)
├── backend/                           # Spring Boot 3.4.3 + Kotlin 2.1.20
├── frontend/                          # Next.js 16.1.6 + React 19.2.3
├── docker-compose.yml                 # 로컬 개발 환경 (MySQL + Redis + Kafka)
└── .gitignore
```

### 문서 체계 (AI 개발 5-문서 구조)

```
PRD (문제 정의)    → Docs/prd/<feature>.md
     ↓
Design (시스템 설계) → Docs/design/<feature>.md
     ↓
Rules (기술 규칙)   → .cursor/rules/*.mdc
     ↓
agents.md (AI 행동 규칙)
     ↓
Eval (검증 기준)    → eval/<feature>-cases.md
```

### 비주얼 디자인 (UI/UX) — 별도 트랙

```
design.mdc (루트, 비주얼 디자인 규칙)             → /design.mdc
     ↓
Docs/design/visual/ (디자인 시스템 자산)          → tokens, ui_kits, bundles
     ↓
.claude/skills/telenews-design/SKILL.md (Skill)   → 사용자가 /telenews-design 로 호출
     ↓
frontend/src/app/design-lab/ (시안 검증 라우트)   → 본 코드 이식 전 임시 공간
```

- 진입 문서: [`design.mdc`](design.mdc)
- 디자인 시스템 manifest: [`Docs/design/visual/README.md`](Docs/design/visual/README.md)
- 관련 PRD: [`Docs/prd/20260524-mobile-optimization-prd.md`](Docs/prd/20260524-mobile-optimization-prd.md)

---

## 개발 환경 설정

### 사전 요구사항
- Java 21 LTS
- Node.js 22.14.0 LTS (nvm 권장)
- Docker Desktop (MySQL, Redis, Kafka)

### 로컬 실행

```bash
# 1. 인프라 시작
docker-compose up -d

# 2. 백엔드
cd backend && ./gradlew bootRun --args='--spring.profiles.active=local'

# 3. 프론트엔드
cd frontend && npm install && npm run dev
```

---

## 개발 상태 요약 (2026-04-14)

| Phase | 상태 | 핵심 내용 |
|-------|------|----------|
| **Phase 1** | ✅ 완료 | PRD, 인프라, 백엔드 도메인/UseCase/어댑터/API |
| **Phase 1.5** | ✅ 완료 | 프론트엔드 뉴스 피드, 상세, 카테고리, 검색 |
| **Phase 2** | ✅ 완료 | 관리자 대시보드, JWT 인증, 로그인, 단위 테스트 44개 |
| **Phase 2.5** | ✅ 완료 | RSS 뉴스 수집, 테마 관리, 소스-테마 매핑, 큐레이션 워크플로우, 수동 수집 |
| **Phase 2.6** | ✅ 완료 | 비동기 RSS 수집 전환 (Job 기반, 폴링 상태 조회) |
| **Phase 2.7** | ✅ 완료 | 기사 카테고리 자동 분류 규칙 (키워드/소스 기반, 규칙 CRUD, 일괄 분류, Article.category 동기화) |
| **Phase 2.8** | ✅ 완료 | RSS 수집 안정화 (forceCollect, XML sanitize, 소스 교체, 무한스크롤 수정) |
| **Phase 2.9** | ✅ 완료 | PRD v1.3.0 설계 (통합 콘텐츠 모델 + 개인화/의사결정 루프) + 개발 규칙 최신화 |
| **Phase 3** | ✅ 완료 | 통합 콘텐츠 모델 구현 (content_type + ContentTypeFilter UI) + DART 공시 수집 |
| **Phase 3.5** | ✅ 완료 | 종목 차트×뉴스 분석 (캔들 차트 + 날짜별 뉴스 매핑 + Yahoo Finance 주가 수집) |
| **Phase 4** | 🔧 진행 중 | 에이전트 기반 트레이딩 시스템 (NewsAgent, ChartAgent, PortfolioAgent, SignalAggregator) — ⚠️ **사용자 테이블(`users`, `user_watchlists`, `user_portfolios`, `user_decisions`, `agent_conversations`, `signal_accuracy_checks`)은 스키마(V15~V17, V26)만 적용되어 있고 데이터 0건. Phase 4 사용자 시스템 출시까지 "예약 상태"임을 명시.** (2026-05-18 MCP 6관점 진단 결과 P2-4) |
| **Phase 4.5** | ✅ 완료 | AI 콘텐츠 생성 시스템 (contents-make) — 수집 데이터 → 트위터/블로그 자동 생성 |
| **Phase 4.5 Stabilization 2026-05-18** | ✅ 완료 | `/dashboard/contents` 운영 결함 5건 보정 (`20260518-content-make-stabilization-prd.md` v1.0.0) — F1 비동기 레이스(afterCommit 훅 + 조용한 종료 → 명시 FAILED) / F2 LATEST_N 소스 필터 완화(SUMMARIZED 포함 + COALESCE(publishedAt, createdAt)) / F3 위저드 폴링 종료(refetchInterval=false 동적 전환) / F4 Ollama timeout-seconds 실제 적용(전용 RestTemplate) / F5 콘텐츠 Soft Delete FE 연동(`useDeleteContent` + UI 버튼). ADR-048~052 추가. |
| **Phase 4.5 Prompt Control 2026-05-18** | ✅ 완료 | 콘텐츠 만들기 위저드 프롬프트 제어 + 트위터 X 스타일 + URL footer + AI 제목 추천 (`20260518-content-make-prompt-control-prd.md` v1.0.0). **백엔드**: V29 마이그레이션(GENERATE_TWITTER v2 X 스타일 활성), `ContentGeneratorPort.generate(promptOverride)` 시그니처 확장, `OllamaContentGeneratorAdapter` TWITTER 자유 텍스트 분기(`jsonMode=false`, `format_style=X_FREE_TEXT_V29`), `CreateContentJobUseCase` 에서 소스 URL footer 자동 첨부(`📰 원문 • [제목](url)`) + `pendingPromptOverrides` ConcurrentHashMap 으로 1회성 override 운반, `SuggestJobTitleUseCase` + `POST /api/v1/admin/content-jobs/suggest-title` 신설. **프론트엔드**: `entities/content.ts` 에 `promptOverride`/`SuggestJobTitleRequest` 타입, `contentJobStore.promptOverrides` 추가, `PromptEditorDialog` 신설(인라인 편집 + "이번 작업에만 적용" / "DB 저장 + 새 버전 활성화"), `Step2OutputConfig` 리팩토링(카드별 "프롬프트 편집" 버튼 + 임시 적용 뱃지 + Step2 진입 시 AI 제목 자동 추천 + "다시 추천" 버튼). 종단 검증: 트위터 1건 18초 완료, URL footer/X 스타일 메타 적용, override 응답에 사용자 지시사항 반영, 한국어 제목 추천 9~15초. ADR-053~056 추가. |
| **Phase 4.6** | ✅ 완료 | AI 프롬프트 템플릿 관리 시스템 — 배포 없이 프롬프트 편집/버전관리/드라이런 |
| **Phase 4.7** | ✅ 완료 | 뉴스피드 자동 발행 + 열람 히스토리 시스템 (PRD newsfeed-auto-publish-prd.md) |
| **Phase 4.10** | ✅ 완료 | 무료 AI 전면 적용 — macOS 네이티브 Ollama(qwen2.5:3b, Metal GPU) 로컬 LLM으로 요약/정제/생성 전환. OpenAI 의존 제거. 워밍업 791ms, RSS 요약 26~36s/건 실측 (Docker CPU 대비 ~10배 향상). PRD `20260517-free-ai-only-prd.md` v1.1.0 |
| **Hotfix 2026-05-17** | ✅ 완료 | RSS 수집 hang 버그 수정 (@Transactional 범위 분리 + Job 30분 타임아웃) + DART API Key .env 동기화 |
| **Phase 4.8** | ✅ 완료 | 클러스터링 + 트렌딩 시스템 (bge-m3 임베딩, Online Greedy Threshold, trending_score) |
| **Phase 4.9** | 🔧 진행 중 | 하이브리드 카테고리 분류 시스템 (KEYWORD + EMBEDDING + 가중치 + 신뢰도, OTHERS ≤ 15% 목표) |
| **Stabilization 2026-05-17 (1차)** | ✅ 완료 | Audit 후속 + Phase 4 운영 진입 안정화 (4건) — V26 파일명 충돌 해소 (V26 signal_accuracy 유지 + V27 enforce_dedup_uniqueness rename) / AgentType enum FE-BE 통일(AGGREGATED) / SignalAggregator 가중 평균 수식 수정 / StringListJsonConverter 확장(top_keywords). PRD `20260517-phase4-stabilization-prd.md` / `DEV-STAB-PHASE4-001`. |
| **Stabilization 2026-05-17 (2차)** | ✅ 완료 | 핸드오프 후속 13건 일괄 (`DEV-STAB-PHASE4-002`) — **보안**: JWT_SECRET placeholder → 48자 random. **P1 6건**: 활성 분류 규칙 삭제 차단(BE+FE), DryRunPrompt Ollama@Primary 라우팅, RESEARCH 상세 섹션(FE+BE), 어드민 주가 API 명세 통일, Step1SourceSelect 다음 버튼 disabled 연결 + zustand 캡처 버그 해소, ManualSourceSelector 기사 ID 직접 입력 폼. **P2 6건**: 전체 재분류 FE 트리거(useReclassifyAll), 검색 API GET 명세 통일, Header.tsx setState→useEffect, /news-by-date 명세 통일, 콘텐츠 편집 PUT+PATCH 양쪽 + Soft Delete API 신설, StockTimeline @deprecated 표기. 핸드오프 후속 잔여 **0건**. |
| **Phase 5** | 📋 예정 | 증권사 리서치 + 시장 수급 + 의사결정 기록 + 일일 브리핑 |
| **Phase 6** | 📋 예정 | 성능 최적화 (Kafka, Redis 캐시) + CI/CD + AWS 배포 |
| **Phase 7** | 📋 예정 | MiroFish 연동 준비 (지식 그래프, 멀티 에이전트 시뮬레이션) |

### Phase 3 진행 내역 (통합 콘텐츠 모델 구현)
- [x] 백엔드: V10 마이그레이션 — articles.content_type + content_hash + disclosure_details 테이블
- [x] 백엔드: ContentType enum (NEWS, DISCLOSURE, RESEARCH, MARKET)
- [x] 백엔드: ArticleStatus.AUTO_PUBLISHED 추가 + isPublished() 확장
- [x] 백엔드: SourceType 확장 (DART, KIND, SECURITIES) + Market.KONEX
- [x] 백엔드: Article 도메인 엔티티 확장 (contentType, contentHash, autoPublish(), createFromDartDisclosure())
- [x] 백엔드: DisclosureDetail 도메인 엔티티 + Repository 포트
- [x] 백엔드: ArticleRepository contentType 필터링 + existsByContentHash()
- [x] 백엔드: JPA ArticleEntity 확장 + DisclosureDetailEntity + JPA Repository
- [x] 백엔드: ArticleRepositoryImpl + DisclosureDetailRepositoryImpl 구현
- [x] 백엔드: DTO 확장 (ArticleResponse.contentType + DisclosureDetailResponse + ArticleSearchQuery.contentType)
- [x] 백엔드: GetArticlesUseCase contentType 필터 + DisclosureDetail 조회
- [x] 백엔드: CurateArticleUseCase.CurationStats autoPublishedCount 추가
- [x] 백엔드: ArticleController + AdminArticleController contentType 파라미터
- [x] 프론트엔드: Article 타입 확장 (contentType, status, disclosureDetail)
- [x] 프론트엔드: ContentType, CONTENT_TYPE_MAP, ALL_CONTENT_TYPES 타입 추가
- [x] 프론트엔드: articleApi contentType 필터 파라미터
- [x] 프론트엔드: useArticleInfiniteList/useArticleSearch contentType 지원
- [x] 프론트엔드: articleFilterStore contentType 상태 추가
- [x] 프론트엔드: ContentTypeFilter UI 컴포넌트 (2차 필터)
- [x] 프론트엔드: ArticleCard 콘텐츠 유형 뱃지 표시
- [x] 프론트엔드: ArticleDetail 공시 상세 정보 섹션
- [x] 프론트엔드: 메인 페이지 2차원 필터 (카테고리 × 콘텐츠 유형)
- [x] 프론트엔드: CurationStatsCards 자동 발행 통계 추가
- [x] 백엔드: DART OpenAPI 어댑터 구현 (DartApiClient + DartCollectorPort)
- [x] 백엔드: DartCollectorPort 포트 인터페이스 (Clean Architecture 의존성 역전)
- [x] 백엔드: CollectDartDisclosuresUseCase (공시 수집 + 중복 방지 + 자동 발행)
- [x] 백엔드: DartCollectionJobService + DartCollectionAsyncExecutor (비동기 Job 관리)
- [x] 백엔드: DART 공시 자동 수집 스케줄러 (ScrapingScheduler 통합)
- [x] 백엔드: AdminDartController (수동 수집 트리거 + 상태 조회 API)
- [x] 백엔드: 종목(Stock) 자동 태깅 로직 (DART → StockTag)
- [x] 백엔드: DartApiProperties 설정 + application.yml DART 설정 추가
- [x] 백엔드: SecurityConfig DART 어드민 엔드포인트 인증 설정
- [ ] 프론트엔드: 종목 타임라인 페이지

### Phase 3.5 진행 내역 (종목 차트 × 뉴스 분석)
- **PRD**: [Docs/prd/stock-chart-news-analysis-prd.md](Docs/prd/stock-chart-news-analysis-prd.md) (v1.0.0)
- **레퍼런스**: byul.ai 종목 차트+뉴스 매핑 기능
- [x] 백엔드: V11 마이그레이션 — stock_prices + stock_news_daily_summary 테이블
- [x] 백엔드: V12 마이그레이션 — disclosure_details 확장 (impact_level/direction) + research_details 테이블
- [x] 백엔드: StockPrice 도메인 엔티티 + StockPriceRepository 포트
- [x] 백엔드: StockNewsDailySummary 도메인 엔티티 + StockNewsSummaryRepository 포트
- [x] 백엔드: ResearchDetail 도메인 엔티티 + ResearchDetailRepository 포트
- [x] 백엔드: DisclosureDetail 확장 (impactLevel, impactDirection)
- [x] 백엔드: JPA 엔티티 + Repository 구현체 (stock_prices, stock_news_daily_summary, research_details)
- [x] 백엔드: ArticleRepository.findByStockCodeAndDate() 종목+날짜별 기사 조회
- [x] 백엔드: GetStockPricesUseCase (기간별 캔들 데이터)
- [x] 백엔드: GetStockNewsByDateUseCase (종목+날짜별 뉴스/공시/리서치, 공시·리서치 상세 포함)
- [x] 백엔드: GetNewsDensityUseCase (차트 마커용 뉴스 밀도, 감성 분석)
- [x] 백엔드: StockAnalysisDtos (StockSummary, StockPriceDto, StockDateArticle, DailySummaryDto 등)
- [x] 백엔드: StockAnalysisController (4개 API — prices, news-density, news/{date}, search)
- [x] 프론트엔드: /analysis 라우트 + 사이드바 "종목 분석" 메뉴 추가 (active 상태 표시)
- [x] 프론트엔드: CandlestickChart (lightweight-charts v4 + 거래량 + 뉴스 마커 + 캔들 클릭)
- [x] 프론트엔드: FavoriteStockTabs (관심종목 빠른 전환 탭, Zustand persist + localStorage)
- [x] 프론트엔드: StockSearchDialog (종목 검색 + 관심종목 추가, @base-ui/react Dialog)
- [x] 프론트엔드: StockNewsByDate (날짜별 뉴스 패널 + 콘텐츠유형 필터 + 당일 주가)
- [x] 프론트엔드: StockNewsCard (감성 아이콘 + 중요도 바 + 공시·리서치 상세)
- [x] 프론트엔드: PeriodSelector (1일/5일/1달/6달/YTD/1년)
- [x] 프론트엔드: stockAnalysisStore (Zustand, 선택 종목/기간/날짜/관심종목 관리)
- [x] 프론트엔드: stockApi 분석 API (getStockPrices, getNewsDensity, getStockNewsByDate, searchStocks)
- [x] 프론트엔드: useStocks 분석 훅 (useStockPrices, useNewsDensity, useStockNewsByDate, useAnalysisStockSearch)
- [x] 백엔드: Yahoo Finance 주가 수집 클라이언트 (YahooFinanceStockPriceClient — KOSPI:.KS, KOSDAQ:.KQ, US 심볼 지원)
- [x] 백엔드: StockPriceCollectorPort 포트 인터페이스 (Clean Architecture 의존성 역전)
- [x] 백엔드: CollectStockPricesUseCase (전체/특정 종목 수집, 중복 날짜 스킵)
- [x] 백엔드: ScrapingScheduler 주가 수집 스케줄 추가 (평일 18:30 cron)
- [x] 백엔드: AdminStockController (수동 수집 트리거 API 2개)
- [x] 백엔드: AggregateNewsDensityUseCase (뉴스 밀도 캐시 갱신 — 30분 스케줄)

### Phase 4.9 진행 내역 (하이브리드 카테고리 분류 시스템)
- **PRD**: [Docs/prd/20260517-hybrid-classification-prd.md](Docs/prd/20260517-hybrid-classification-prd.md) (v1.0.0)
- **핵심 목표**: OTHERS 31.9% → 15% 이하, TECH 22.9% → 15% 이하, SPORTS/ENTERTAINMENT/SOCIETY/FOREX/CRYPTO 합계 ≥ 5%
- **하이브리드 점수 모델**: `score = w_kw × keyword + w_emb × embedding(cosine) + w_src × source + w_ai × ai`
- **결정 로직**: top1 ≥ 0.55 → HYBRID 결정 / 0.30 + gap ≥ 0.10 → HYBRID / 0.20 미만 → OTHERS
- [x] 백엔드: V24 마이그레이션 — category_anchors + article_category_scores + articles 확장 (category_confidence/classified_by/classified_at)
- [x] 백엔드: 12개 카테고리(ECONOMY ~ FOREX) anchor 텍스트 시드
- [x] 백엔드: CategoryAnchor 도메인 + CategoryScore + AnchorWeights + ClassifiedBy enum
- [x] 백엔드: CategoryAnchorRepository + JPA + JPA Repository 구현체
- [x] 백엔드: ArticleCategoryScoreEntity + JPA Repository + 구현체 (저신뢰 추적용)
- [x] 백엔드: Article 도메인 확장 (categoryConfidence/classifiedBy/classifiedAt + applyClassification())
- [x] 백엔드: ArticleEntity 확장 + ArticleJpaRepository.findPendingHybridClassificationIds/findAllReclassifyTargetIds
- [x] 백엔드: EmbedCategoryAnchorsUseCase (PENDING anchor 텍스트 → bge-m3 임베딩 자동 생성)
- [x] 백엔드: HybridClassifyArticleUseCase (단일/배치 분류 + 카테고리별 13점수 계산)
- [x] 백엔드: ManageCategoryAnchorUseCase (CRUD + 가중치 관리 + 즉시 재임베딩)
- [x] 백엔드: AnchorDtos (CategoryAnchorResponse / UpdateAnchorRequest / CategoryScoreResponse / HybridClassificationStatsResponse)
- [x] 백엔드: AdminCategoryAnchorController (7개 엔드포인트 — list/get/update/reembed-all/reclassify/article-scores/stats)
- [x] 백엔드: ScrapingScheduler 통합 — 5분마다 anchor 임베딩 + 2분마다 200건 하이브리드 분류
- [x] 백엔드: 임베딩 batchSize 20→60 (3배 상향) + 분류 batchSize 50→200 (4배 상향)
- [x] 백엔드: DomainException.ResourceNotFound 추가 + GlobalExceptionHandler 처리
- [x] 프론트엔드: features/classification/api/anchorApi.ts (7개 API 클라이언트)
- [x] 프론트엔드: features/classification/hooks/useAnchors.ts (TanStack Query 훅 5개)
- [x] 프론트엔드: CategoryAnchorCard (편집/저장/가중치 4종 + 합계 검증)
- [x] 프론트엔드: CategoryAnchorManager (통계 카드 + 카테고리별 막대그래프 + 신뢰도 색상 표시)
- [x] 프론트엔드: /dashboard/category-anchors 페이지
- [x] 프론트엔드: 관리자 사이드바 "AI 분류 anchor" 메뉴 추가 (Target 아이콘)
- [x] 검증: 12개 anchor 임베딩 100% 성공, 하이브리드 분류 정상 작동
- [x] 초기 결과: SPORTS +13건(conf 0.67) / ENTERTAINMENT +14건 / SOCIETY +13건 — 이전 빈 카테고리에 정확한 기사 배치 시작
- [ ] Tier 3 AI 백업 (GPT-4o-mini, 저신뢰 기사 보강) — M4 추후 작업
- [ ] 전체 임베딩 완료 후 OTHERS ≤ 15% 검증 (현재 PENDING 57k건, 처리 중)

### Phase 4.7 완료 내역 (뉴스피드 자동 발행 + 열람 히스토리 시스템)
- **PRD**: [Docs/prd/newsfeed-auto-publish-prd.md](Docs/prd/newsfeed-auto-publish-prd.md) (v1.1.0)
- **핵심 목표**: RSS 수집 기사 자동 발행 + 조회수 추적 + 피드 랭킹 정렬
- [x] 백엔드: V21 마이그레이션 — articles 확장(view_count/published_by/feed_score) + publish_rules + article_view_history + feed_settings 테이블
- [x] 백엔드: PublishedBy enum (AUTO, SEMI_AUTO, MANUAL)
- [x] 백엔드: PublishRule 도메인 엔티티 + PublishRuleType enum + PublishRuleRepository 포트
- [x] 백엔드: ArticleViewHistory 도메인 엔티티 + ViewerType/ViewReferrer enum + ArticleViewHistoryRepository 포트
- [x] 백엔드: Article 도메인 확장 (viewCount, publishedBy, feedScore 필드 + autoPublishNews() + incrementViewCount() + computeFeedScore())
- [x] 백엔드: ArticleRepository 포트 확장 (findSummarizedNewsOutletArticles, findAllPublishedRanked, findTopByViewCount)
- [x] 백엔드: ArticleEntity + ArticleJpaRepository 확장 (view_count, published_by, feed_score 컬럼)
- [x] 백엔드: PublishRuleEntity + JpaRepository + RepositoryImpl (feed 패키지)
- [x] 백엔드: ArticleViewHistoryEntity + JpaRepository + RepositoryImpl (feed 패키지)
- [x] 백엔드: AutoPublishUseCase — SUMMARIZED NEWS_OUTLET 기사 → AUTO_PUBLISHED 자동 전환
- [x] 백엔드: RecordArticleViewUseCase — 열람 기록 UPSERT + articles.view_count 증가
- [x] 백엔드: GetFeedStatsUseCase — 인기 기사 Top 10, 카테고리별 통계
- [x] 백엔드: ManagePublishRulesUseCase — 발행 규칙 CRUD + 활성/비활성 토글
- [x] 백엔드: GetArticlesUseCase 정렬 지원 (latest/ranked/popular/important)
- [x] 백엔드: ArticleResponse DTO에 viewCount/publishedBy/feedScore 추가
- [x] 백엔드: AdminFeedController — 자동 발행 트리거, 피드 통계, 발행 규칙 CRUD
- [x] 백엔드: ArticleController — POST /{id}/view 열람 기록 API + sort 파라미터
- [x] 백엔드: ScrapingScheduler — 5분 주기 자동 발행 스케줄 추가
- [x] 백엔드: DomainException.PublishRuleNotFound 추가 + GlobalExceptionHandler 처리
- [x] 백엔드: 기본 발행 규칙 4개 시드 + 피드 설정 9개 시드
- [x] 프론트엔드: Article 타입에 viewCount/publishedBy/feedScore/ArticleSortOption 추가
- [x] 프론트엔드: articleApi — recordView() + sort 파라미터
- [x] 프론트엔드: articleFilterStore — sort 상태 추가
- [x] 프론트엔드: useArticleInfiniteList — sort 파라미터 지원
- [x] 프론트엔드: useRecordArticleView — 열람 기록 mutation hook
- [x] 프론트엔드: SortSelector 컴포넌트 (최신/추천/인기/중요도순 토글)
- [x] 프론트엔드: ArticleCard — 조회수 표시(Eye 아이콘) + 자동 발행 뱃지(Zap)
- [x] 프론트엔드: ArticleDetail — 진입 시 자동 열람 기록(localStorage viewerId) + 조회수 표시
- [x] 프론트엔드: 메인 피드 페이지 — SortSelector 통합
- [x] 프론트엔드: /dashboard/feed 피드 관리 페이지 (발행 규칙 관리 + 인기 기사 통계 + 카테고리별 열람 통계)
- [x] 프론트엔드: 관리자 사이드바 "피드 관리" 메뉴 추가 (Rss 아이콘)

### Phase 4.6 완료 내역 (AI 프롬프트 템플릿 관리 시스템)
- **PRD**: [Docs/prd/20260414-prompt-template-management-prd.md](Docs/prd/20260414-prompt-template-management-prd.md) (v1.0.1)
- **핵심 목표**: 배포 없이 관리자 UI에서 AI 프롬프트를 수정 → 즉시 반영
- [x] 백엔드: V20 마이그레이션 — prompt_templates + prompt_dry_run_logs 테이블 + 8개 시드 프롬프트
- [x] 백엔드: PromptTemplateKey enum (SUMMARIZE_NEWS/DISCLOSURE/RESEARCH, REFINE_COMMON, GENERATE_TWITTER/BLOG/NEWSLETTER/REPORT)
- [x] 백엔드: PromptLayer enum (LAYER_0/1/2)
- [x] 백엔드: PromptTemplate 도메인 엔티티 + PromptDryRunLog + PromptTemplateRepository 포트
- [x] 백엔드: JPA 엔티티 + Repository 구현체 (deactivateAllByKey, activateVersion, countByCreatedByAndCreatedAtAfter)
- [x] 백엔드: PromptTemplateLoader — Redis 캐시(30초) → DB → 코드 Fallback 3단계 전략 (Redis 장애 시 try-catch)
- [x] 백엔드: DomainException 4종 추가 (PromptTemplateNotFound, PromptVersionNotFound, PromptKeyAlreadyActive, DryRunLimitExceeded)
- [x] 백엔드: OpenAiSummarizerAdapter — content_type별 hardcode 제거 → PromptTemplateLoader 주입
- [x] 백엔드: OpenAiContentRefinerAdapter — hardcode 제거 → PromptTemplateLoader 주입
- [x] 백엔드: OpenAiContentGeneratorAdapter — hardcode 제거 → PromptTemplateLoader 주입
- [x] 백엔드: GetPromptTemplatesUseCase / UpdatePromptTemplateUseCase / ActivatePromptVersionUseCase / RollbackPromptVersionUseCase / DryRunPromptUseCase
- [x] 백엔드: AdminPromptTemplateController (9개 엔드포인트)
- [x] 백엔드: GlobalExceptionHandler 4종 예외 처리 추가
- [x] 프론트엔드: entities/prompt.ts (PromptLayer, PromptTemplateKey, 라벨 맵)
- [x] 프론트엔드: promptApi.ts + usePromptTemplates.ts (TanStack Query 훅 8개)
- [x] 프론트엔드: promptEditorStore.ts (Zustand — 편집 탭/내용/드라이런 상태)
- [x] 프론트엔드: PromptLayerBadge / PromptTemplateCard / PromptEditor / DryRunPanel / VersionHistoryList 컴포넌트
- [x] 프론트엔드: /dashboard/prompts 목록 페이지 (레이어별 그룹)
- [x] 프론트엔드: /dashboard/prompts/[key] 상세 페이지 (보기/편집/드라이런/버전이력 탭)
- [x] 프론트엔드: 관리자 사이드바 "프롬프트 관리" 메뉴 추가

### Phase 4.5 완료 내역 (AI 콘텐츠 생성 시스템)
- **PRD**: [Docs/prd/contents-make-prd.md](Docs/prd/contents-make-prd.md) (v1.0.0)
- **레퍼런스**: Typefully (트위터 스레드 편집 UX), Buffer (소셜 예약 발행)
- [x] 백엔드: V19 마이그레이션 — content_generation_jobs + content_job_sources + generated_contents 테이블
- [x] 백엔드: OutputFormat enum (TWITTER, BLOG, NEWSLETTER, REPORT)
- [x] 백엔드: SelectionMode enum (MANUAL, LATEST_N, CLUSTERED)
- [x] 백엔드: ContentJobStatus enum (PENDING, REFINING, GENERATING, COMPLETED, FAILED)
- [x] 백엔드: ContentStatus enum (DRAFT, APPROVED, PUBLISHED, REJECTED)
- [x] 백엔드: ContentGenerationJob 도메인 엔티티 (팩토리 메서드 + 상태 전환 메서드)
- [x] 백엔드: ContentJobSource 도메인 엔티티 (articles 스냅샷 패턴)
- [x] 백엔드: GeneratedContent 도메인 엔티티 (approve/reject/edit/publish/softDelete)
- [x] 백엔드: ContentGenerationJobRepository / ContentJobSourceRepository / GeneratedContentRepository 포트
- [x] 백엔드: DomainException 확장 (ContentJobNotFound, ContentJobAlreadyRunning, ContentJobRetryExceeded 등 7종)
- [x] 백엔드: ContentRefinerPort (Prompt Layer 1 — 정제 레이어 포트 + RefinedContext VO)
- [x] 백엔드: ContentGeneratorPort (Prompt Layer 2 — 포맷 생성 레이어 포트 + GeneratedContentResult VO)
- [x] 백엔드: ContentDtos (CreateManual/CreateLatestN/PreviewSources Request + Job/Content Response)
- [x] 백엔드: CreateContentJobUseCase (수동/LATEST_N 작업 생성 + 비동기 AI 파이프라인 실행)
- [x] 백엔드: GetContentJobsUseCase (작업 목록/상세/상태 폴링)
- [x] 백엔드: PreviewSourcesUseCase (LATEST_N 소스 미리보기)
- [x] 백엔드: ApproveContentUseCase (승인/반려/수정/목록 조회)
- [x] 백엔드: ArticleRepository.findForContentGeneration() + findByIds() 추가
- [x] 백엔드: JPA Entity 3개 (ContentGenerationJobEntity, ContentJobSourceEntity, GeneratedContentEntity)
- [x] 백엔드: JPA Repository 3개 + Repository 구현체 3개
- [x] 백엔드: OpenAiContentRefinerAdapter (Layer 1, 목업/Fallback 포함)
- [x] 백엔드: OpenAiContentGeneratorAdapter (Layer 2, TWITTER/BLOG 포맷 파싱 + Fallback)
- [x] 백엔드: AdminContentJobController (5개 API — getJobs, getJobById, getJobStatus, createManual, createLatestN, previewSources)
- [x] 백엔드: AdminGeneratedContentController (5개 API — getContents, getContentById, editContent, approve, reject)
- [x] 백엔드: GlobalExceptionHandler Content 예외 9종 추가
- [x] 프론트엔드: entities/content.ts (OutputFormat, SelectionMode, ContentJob, GeneratedContent 등)
- [x] 프론트엔드: contentApi.ts (작업 생성/조회/폴링 + 콘텐츠 승인/반려/수정 9개 API)
- [x] 프론트엔드: contentJobStore.ts (Zustand — 위저드 상태 관리)
- [x] 프론트엔드: useContentJobs.ts (TanStack Query + Mutation 훅 8개)
- [x] 프론트엔드: ContentWizard.tsx (3-Step Wizard 컨테이너 + 스텝 인디케이터)
- [x] 프론트엔드: Step1SourceSelect.tsx (수동/LATEST_N 모드 선택 + 소스 미리보기)
- [x] 프론트엔드: Step2OutputConfig.tsx (출력 포맷 선택 + 작업 제목 입력 + 생성 시작)
- [x] 프론트엔드: Step3Result.tsx (상태 폴링 + 완료 시 콘텐츠 표시)
- [x] 프론트엔드: GeneratedContentViewer.tsx (승인/반려/편집 UI + Twitter/Blog 메타 표시)
- [x] 프론트엔드: ContentJobCard.tsx (작업 카드 컴포넌트)
- [x] 프론트엔드: /dashboard/contents 페이지 (3-Step Wizard)
- [x] 프론트엔드: /dashboard/contents/list 페이지 (생성된 콘텐츠 목록 + 상세 패널)
- [x] 프론트엔드: 어드민 사이드바 "콘텐츠 만들기" 메뉴 추가 (Sparkles 아이콘)
- [x] 프론트엔드: 공개 사이드바 "콘텐츠 만들기" 링크 추가

### Phase 4 진행 내역 (에이전트 기반 트레이딩 시스템)
- **PRD**: [Docs/prd/agent-based-trading-system-prd.md](Docs/prd/agent-based-trading-system-prd.md) (v1.0.0)
- **레퍼런스**: 투자 의사결정 삼각형 (뉴스×차트×포트폴리오)
- [x] 백엔드: V15 마이그레이션 — users + agent_signals + agent_signal_factors + signal_accuracy_checks 테이블
- [x] 백엔드: V16 마이그레이션 — user_portfolios + user_decisions + user_watchlists 테이블
- [x] 백엔드: V17 마이그레이션 — daily_briefings + technical_indicators + agent_conversations + notifications 테이블
- [x] 백엔드: AgentType enum (NEWS_AGENT, CHART_AGENT, PORTFOLIO_AGENT, AGGREGATED) — 프론트엔드 `AgentType` literal union 과 일치 (DEV-STAB-PHASE4-001)
- [x] 백엔드: SignalType enum (STRONG_BUY, BUY, HOLD, SELL, STRONG_SELL) + fromScore() 자동 결정
- [x] 백엔드: FactorType enum (NEWS_SENTIMENT, NEWS_IMPORTANCE, NEWS_DENSITY 등 13종)
- [x] 백엔드: AgentSignal 도메인 엔티티 + AgentSignalRepository 포트
- [x] 백엔드: SignalFactor 도메인 엔티티 + SignalFactorRepository 포트
- [x] 백엔드: SignalAccuracyCheck 도메인 엔티티 + SignalAccuracyCheckRepository 포트
- [x] 백엔드: TechnicalIndicator 도메인 엔티티 + TechnicalIndicatorRepository 포트
- [x] 백엔드: User 도메인 엔티티 + UserRepository 포트
- [x] 백엔드: UserPortfolio 도메인 엔티티 + UserPortfolioRepository 포트
- [x] 백엔드: UserDecision 도메인 엔티티 + UserDecisionRepository 포트
- [x] 백엔드: UserWatchlist 도메인 엔티티 + UserWatchlistRepository 포트
- [x] 백엔드: DomainException 확장 (UserNotFound, PortfolioNotFound, SignalNotFound, WatchlistDuplicate, InsufficientData)
- [x] 백엔드: JPA 엔티티 + Repository 구현체 (agent/, user/)
- [x] 백엔드: NewsAgentUseCase (뉴스 감성·중요도·밀도·공시 영향도 분석)
- [x] 백엔드: ChartAgentUseCase (RSI, MACD, Bollinger, MA정렬, 거래량 기술적 분석)
- [x] 백엔드: PortfolioAgentUseCase (보유 비중, 미실현 손익, 집중도 리스크 분석)
- [x] 백엔드: SignalAggregatorUseCase (3개 에이전트 가중 합산 + 신뢰도 계산)
- [x] 백엔드: TechnicalIndicatorService (지표 계산 + 저장)
- [x] 백엔드: AgentSignalDtos (GenerateSignalRequest, SignalResponse, AggregatedSignalResponse 등)
- [x] 백엔드: StockSignalController (4개 API — generate, latest, history, factors)
- [x] 백엔드: SecurityConfig 시그널 API 권한 설정 (GET 공개, POST USER/ADMIN)
- [ ] 프론트엔드: 종목 시그널 UI (시그널 대시보드, 에이전트별 분석 결과, 요인 상세)
- [ ] 백엔드: 시그널 적중률 자동 추적 배치 (1/3/7/30일 후 체크)
- [ ] 백엔드: 일일 브리핑 생성 + 알림 시스템

### Phase 4.5 완료 내역 (AI 콘텐츠 생성 시스템)
- **PRD**: [Docs/prd/contents-make-prd.md](Docs/prd/contents-make-prd.md) (v1.1.0)
- **데이터 흐름**: articles → content_generation_jobs → content_job_sources → generated_contents
- [x] 백엔드: V19 마이그레이션 — content_generation_jobs + content_job_sources + generated_contents 테이블
- [x] 백엔드: ContentGenerationJob 도메인 엔티티 (PENDING→REFINING→GENERATING→COMPLETED 상태 머신)
- [x] 백엔드: ContentJobSource 도메인 엔티티 (선택 당시 article 스냅샷)
- [x] 백엔드: GeneratedContent 도메인 엔티티 (DRAFT→APPROVED/REJECTED 콘텐츠 상태)
- [x] 백엔드: OutputFormat enum (TWITTER/BLOG/NEWSLETTER/REPORT)
- [x] 백엔드: SelectionMode enum (MANUAL/LATEST_N/CLUSTERED)
- [x] 백엔드: ContentJobStatus, ContentStatus enum
- [x] 백엔드: ContentGenerationJobRepository, ContentJobSourceRepository, GeneratedContentRepository 포트
- [x] 백엔드: DomainException 확장 (ContentJobNotFound, ContentJobInvalidTransition, ContentSourcesEmpty 등)
- [x] 백엔드: ContentRefinerPort (Prompt Layer 1 — 기사 목록 → 핵심 인사이트 JSON)
- [x] 백엔드: ContentGeneratorPort (Prompt Layer 2 — 인사이트 → 포맷별 콘텐츠)
- [x] 백엔드: OpenAiContentRefinerAdapter (GPT-4o-mini 기반 정제 레이어)
- [x] 백엔드: OpenAiContentGeneratorAdapter (포맷별 트위터/블로그 생성 레이어)
- [x] 백엔드: CreateContentJobUseCase (MANUAL/LATEST_N 소스 선택 → 비동기 생성 파이프라인)
- [x] 백엔드: GetContentJobsUseCase (작업 목록/상세/상태 폴링 조회)
- [x] 백엔드: PreviewSourcesUseCase (LATEST_N 소스 미리보기)
- [x] 백엔드: ApproveContentUseCase (DRAFT→APPROVED/REJECTED + 편집 수정)
- [x] 백엔드: JPA 엔티티 + Repository 구현체 (persistence/content/)
- [x] 백엔드: AdminContentJobController (작업 CRUD + 상태 폴링 API)
- [x] 백엔드: AdminGeneratedContentController (승인/반려/편집 API)
- [x] 백엔드: ArticleRepository.findForContentGeneration() + ArticleJpaRepository JPQL 쿼리 추가
- [x] 백엔드: 버그 수정 — DECIMAL(3,2) 컬럼 JPA 타입 불일치 (columnDefinition 명시)
- [x] 백엔드: 버그 수정 — JPQL TIMESTAMPADD 파라미터 음수 → cutoffAt Instant 방식으로 전환
- [x] 프론트엔드: entities/content.ts 도메인 타입 정의 (OutputFormat, SelectionMode, ContentJob 등)
- [x] 프론트엔드: features/content/api/contentApi.ts API 클라이언트
- [x] 프론트엔드: features/content/hooks/useContentJobs.ts TanStack Query 훅
- [x] 프론트엔드: features/content/stores/contentJobStore.ts Zustand 위저드 상태 관리
- [x] 프론트엔드: ContentWizard 3-Step Wizard UI (Step1: 소스 선택, Step2: 출력 설정, Step3: 결과 확인)
- [x] 프론트엔드: Step1SourceSelect (MANUAL/LATEST_N 모드, 필터/미리보기, 선택 기사 관리)
- [x] 프론트엔드: Step2OutputConfig (포맷 선택, 작업 제목 입력, 생성 트리거)
- [x] 프론트엔드: Step3Result (실시간 상태 폴링 + 생성된 콘텐츠 표시)
- [x] 프론트엔드: GeneratedContentViewer (콘텐츠 표시/편집/승인/반려 UI)
- [x] 프론트엔드: ContentJobCard (작업 목록 카드 컴포넌트)
- [x] 프론트엔드: /dashboard/contents 페이지 (ContentWizard 통합)
- [x] 프론트엔드: 관리자 사이드바에 '콘텐츠 만들기' 메뉴 추가 (Sparkles 아이콘)

### Phase 2.9 완료 내역 (PRD v1.3.0 설계)
- **PRD**: [Docs/prd/multi-source-investment-insight-prd.md](Docs/prd/multi-source-investment-insight-prd.md) (v1.3.0)
- [x] PRD v1.3.0: 통합 콘텐츠 모델 (articles 테이블 + content_type + disclosure_details + research_details)
- [x] PRD v1.3.0: 사용자 개인화 (관심종목, 포트폴리오, 커스텀 테마, 의사결정 기록, 일일 브리핑)
- [x] PRD v1.3.0: 2차원 분류 체계 (테마 × 콘텐츠유형)
- [x] PRD v1.3.0: DB 스키마 확장 설계 (10개 신규 테이블)
- [x] PRD v1.3.0: 기존 DB/시스템 충돌 검토 및 수정 (stocks.updated_at 중복 등 5건)
- [x] 개발 규칙 최신화: db-lite.mdc (통합 콘텐츠 모델 규칙)
- [x] 개발 규칙 최신화: backend.mdc (ContentType, 확장 enum, JPA 예시)
- [x] 개발 규칙 최신화: project.mdc (아키텍처, DB 스키마, 외부 API)
- [x] 개발 규칙 최신화: frontend.mdc (ContentType, 새 feature 모듈, 종목/관심종목)
- [x] 개발 규칙 최신화: ai-output.mdc (content_type별 AI 프롬프트/출력 분기)

### Phase 2.8 완료 내역
- **PRD**: [Docs/prd/rss-collection-improvement.md](Docs/prd/rss-collection-improvement.md)
- [x] 백엔드: forceCollect 파라미터 (수동 수집 시 needsScraping() 바이패스)
- [x] 백엔드: CollectionResult 확장 (sourceDetails, skippedSources, totalActiveSources)
- [x] 백엔드: sanitizeRssXml() — HTML 블록 태그 60종+ 제거, &amp; 이스케이프, XML 파싱 안정화
- [x] 백엔드: 스케줄러 간격 12시간 → 10분으로 변경 (rss.collection.interval-ms: 600000)
- [x] 백엔드: V8 마이그레이션 — SBS뉴스→MoneyToday, Reuters→Bloomberg, CNBC→MarketWatch, 서울경제 URL 수정
- [x] 백엔드: V9 마이그레이션 — 이데일리→뉴시스 경제 (이데일리 RSS 서비스 중단)
- [x] 백엔드: 19/19 소스 전체 수집 성공 (중앙일보만 INACTIVE — RSS 미제공)
- [x] 프론트엔드: 수집하기 버튼 force=true 전달 + 상세 토스트 메시지
- [x] 프론트엔드: 무한스크롤 수정 (useIntersectionObserver callback ref 패턴)
- [x] 프론트엔드: 토스트 중복 방지 (toast.loading → toast.success 단일 토스트 업데이트)

### Phase 2.7 완료 내역
- **PRD**: [Docs/prd/article-classification-rules.md](Docs/prd/article-classification-rules.md) (v1.1.0)
- **Design**: [Docs/design/article-classification-rules.md](Docs/design/article-classification-rules.md)
- **Eval**: [eval/article-classification-rules-cases.md](eval/article-classification-rules-cases.md) (50개 케이스)
- [x] 백엔드: CategoryRule 도메인 엔티티 (키워드/소스/AI 프롬프트 3가지 규칙 타입)
- [x] 백엔드: ArticleTheme 도메인 엔티티 (기사-테마 매핑, tagged_by: AI/ADMIN/RULE)
- [x] 백엔드: V5__add_category_rules.sql 마이그레이션 (12개 기본 KEYWORD 규칙)
- [x] 백엔드: V6__enhance_classification_rules.sql 마이그레이션 (18개 추가 규칙: SOURCE_BASED 3 + TITLE_ONLY 6 + 영문 3 + AND 3 + CONTENT_ONLY 3)
- [x] 백엔드: V7__sync_article_category_from_themes.sql 마이그레이션 (기존 기사 category 일괄 업데이트)
- [x] 백엔드: 총 30개 분류 규칙 시드 (KEYWORD 27 + SOURCE_BASED 3)
- [x] 백엔드: ManageCategoryRuleUseCase (규칙 CRUD + 토글)
- [x] 백엔드: ClassifyArticleUseCase (단일/일괄/전체 재분류 + 통계 + Article.category 동기화)
- [x] 백엔드: AdminClassificationController (REST API 10개 엔드포인트, reclassify-all 포함)
- [x] 백엔드: JPA 엔티티 + Repository 구현 (CategoryRule, ArticleTheme)
- [x] 백엔드: ArticleCategory.fromThemeSlug() — 테마 slug → ArticleCategory 매핑
- [x] 백엔드: Article.updateCategory() — 분류 규칙 결과로 Article.category 자동 업데이트
- [x] 백엔드: CollectRssFeedsUseCase에서 RSS 수집 시 즉시 Article.category 설정
- [x] 프론트엔드: 분류 규칙 관리 페이지 (/dashboard/classification)
- [x] 프론트엔드: 규칙 CRUD UI (카드 그리드 + 생성/수정 다이얼로그)
- [x] 프론트엔드: 통계 카드 + 일괄 분류 트리거
- [x] 검증 완료: 2,504건 기사 중 1,640건 분류, 카테고리별 필터 정상 작동

### Phase 2.6 완료 내역
- **PRD**: [Docs/prd/async-rss-collection.md](Docs/prd/async-rss-collection.md)
- **Design**: [Docs/design/async-rss-pipeline.md](Docs/design/async-rss-pipeline.md)
- **Eval**: [eval/async-rss-collection-cases.md](eval/async-rss-collection-cases.md)
- [x] 백엔드: RssCollectionJobService (인메모리 비동기 작업 관리, AtomicReference + CAS)
- [x] 백엔드: RssCollectionAsyncExecutor (@Async 별도 빈 분리, 셀프-호출 방지)
- [x] 백엔드: AdminRssController (POST 202 + GET /status 상태 조회 API)
- [x] 백엔드: AsyncConfig (ThreadPoolTaskExecutor, 동시 1개 실행)
- [x] 프론트엔드: 폴링 기반 수집 상태 UI (3초 간격, 진행률 + 완료/실패 배지)
- [x] 프론트엔드: 중복 토스트 방지 (ref 기반 상태 추적)
- [x] 중복 수집 방지 (409 Conflict)
- [x] 스케줄러 연동 (기존 ScrapingScheduler가 JobService를 통해 수집)

### Phase 2.5 완료 내역
- [x] RSS 소스 20개 등록 (한국 12 + 해외 8) → 791건 기사 수집
- [x] 테마 12개 시드 데이터 + 소스-테마 매핑 (N:M)
- [x] 큐레이션 워크플로우 (DRAFT → SUMMARIZED → IN_REVIEW → PUBLISHED/REJECTED)
- [x] 소스·테마 통합 관리 UI (5개 탭)
- [x] 큐레이션 UI (통계 카드 + 아티클 카드 + 일괄 발행 + 수동 수집)
- [x] RSS URL 검증 + 미리보기
- [x] 자동 수집 스케줄러 (RSS: 10분, 텔레그램: 5분, AI 요약: 2분)

### 상세 상태 → 각 폴더 `agents.md` 참조

---

## 기술 결정 사항 (ADR)

| ID | 결정 | 이유 | 날짜 |
|----|------|------|------|
| ADR-001 | Telegram Bot API 우선 | 구현 간단, 무료 | 2026-03-13 |
| ADR-002 | Kafka 3.9.0 | 안정적 파이프라인 처리 | 2026-03-13 |
| ADR-003 | OpenAI GPT-4o-mini | 비용 효율적 요약 품질 | 2026-03-13 |
| ADR-004 | Clean Architecture 4계층 | 도메인 격리, 테스트 용이 | 2026-03-13 |
| ADR-005 | RSS 2.0 + Atom 양방향 지원 | 언론사별 피드 형식 호환 | 2026-03-13 |
| ADR-006 | 소스-테마 N:M 매핑 | 하나의 소스가 여러 테마에 속할 수 있음 | 2026-03-13 |
| ADR-007 | 큐레이션 워크플로우 8단계 | DRAFT→SUMMARIZED→REVIEW_PENDING→IN_REVIEW→PUBLISHED/REJECTED/ON_HOLD/ARCHIVED | 2026-03-13 |
| ADR-008 | 분류 규칙 sealed class config | RuleConfig를 sealed class로 타입별 JSON 구조화 (KEYWORD/SOURCE_BASED/AI_PROMPT) | 2026-03-14 |
| ADR-009 | article_themes tagged_by 구분 | AI/ADMIN/RULE 3가지 태깅 주체 구분, 재분류 시 RULE 태그만 삭제 | 2026-03-14 |
| ADR-010 | Article.category ← Theme.slug 동기화 | 분류 규칙 매칭 시 최고 우선순위 테마의 slug로 Article.category 자동 업데이트, 프론트엔드 카테고리 필터 호환 | 2026-03-14 |
| ADR-011 | 수동 수집 forceCollect 바이패스 | 수동 "수집하기" 버튼은 needsScraping() 필터 무시, 스케줄러만 10분 간격 적용 | 2026-03-14 |
| ADR-012 | RSS XML sanitizeRssXml() 전처리 | HTML 블록 태그 60종+를 XML 파싱 전에 제거, 한국 언론사 RSS 호환성 확보 | 2026-03-14 |
| ADR-013 | 비작동 RSS 소스 대체 | SBS→MoneyToday, Reuters→Bloomberg, CNBC→MarketWatch, 이데일리→뉴시스 경제 | 2026-03-14 |
| ADR-014 | 통합 콘텐츠 모델 (Unified Content Model) | 모든 콘텐츠(뉴스/공시/리서치)를 articles 테이블에 content_type으로 구분 저장, AI 파이프라인 단일화 | 2026-03-15 |
| ADR-015 | Extension 테이블 패턴 | 유형별 전용 필드는 1:1 FK 확장 테이블(disclosure_details, research_details)에 저장, 피드 목록은 articles만으로 충분 | 2026-03-15 |
| ADR-016 | 2차원 분류 체계 | 테마(1차) × 콘텐츠유형(2차) 조합 필터링, 기존 테마 시스템 유지하면서 콘텐츠 유형 필터 추가 | 2026-03-15 |
| ADR-017 | content_hash SHA-256 중복 방지 | URL + content_hash 이중 중복 방지, DART는 dart_rcept_no 추가 검증 | 2026-03-15 |
| ADR-018 | DART OpenAPI 공시 수집 | FSS 인증키 기반 공시 수집, 일 10,000건 제한, KIND는 HTML 파싱 | 2026-03-15 |
| ADR-019 | 사용자 개인화 + 의사결정 루프 | 관심종목/포트폴리오/커스텀 테마/의사결정 기록/일일 브리핑 5개 개인화 기능 | 2026-03-15 |
| ADR-020 | 시그널 적중률 자동 추적 | 의사결정 기록 시 시그널 스냅샷 저장, 1/3/7/30일 후 주가와 비교하여 적중률 자동 계산 | 2026-03-15 |
| ADR-021 | DartCollectorPort 의존성 역전 | Application 레이어의 CollectDartDisclosuresUseCase → DartCollectorPort(포트) ← DartApiClient(어댑터) 구조로 Clean Architecture 의존성 방향 준수 | 2026-03-15 |
| ADR-022 | 종목 차트×뉴스 시간축 매핑 (byul.ai 레퍼런스) | 캔들 클릭 → 해당 날짜 종목 관련 뉴스/공시/리서치 표시, 기존 articles + article_stock_tags + stocks 테이블 재활용 | 2026-03-15 |
| ADR-023 | TradingView Lightweight Charts 채택 | 오픈소스(Apache 2.0), 캔들 클릭 이벤트 완전 지원, 커스텀 마커/오버레이 가능, TradingView Widget 대비 커스터마이징 자유도 높음 | 2026-03-15 |
| ADR-024 | stock_news_daily_summary 캐시 테이블 | 차트 위 뉴스 마커 표시용 종목별·날짜별 뉴스 밀도 미리 집계, 실시간 UPSERT + 일일 배치 재집계 이중 전략 | 2026-03-15 |
| ADR-025 | 관심종목 localStorage → user_watchlists 점진 통합 | Phase 3.5는 localStorage 기반 비로그인 관심종목(최대 10개), Phase 4에서 user_watchlists 테이블과 동기화 | 2026-03-15 |
| ADR-026 | 주가 데이터 KRX + Yahoo Finance 이중 소스 | 한국주식: KRX 정보데이터(무료), 해외주식: Yahoo Finance(무료), Alpha Vantage(fallback), 장 마감 후 일 1회 배치 수집 | 2026-03-15 |
| ADR-027 | 에이전트 기반 투자 시그널 아키텍처 | NewsAgent(0.35) + ChartAgent(0.40) + PortfolioAgent(0.25) 가중 합산, SignalAggregator가 통합 시그널 생성 | 2026-03-16 |
| ADR-028 | 시그널 점수 기반 자동 분류 | -100~+100 점수 범위, SignalType.fromScore()로 STRONG_BUY/BUY/HOLD/SELL/STRONG_SELL 자동 결정 | 2026-03-16 |
| ADR-029 | 기술적 지표 캐시 테이블 | RSI, MACD, Bollinger, MA, Volume 5대 지표를 technical_indicators 테이블에 캐시, 일 1회 배치 갱신 | 2026-03-16 |
| ADR-030 | 시그널 적중률 자동 추적 | 1/3/7/30일 후 주가와 시그널 비교, signal_accuracy_checks 테이블에 기록, 에이전트 성능 평가 기반 | 2026-03-16 |
| ADR-031 | 2-Layer AI 프롬프트 파이프라인 | Layer 1(정제: refined_context JSON) → Layer 2(포맷 생성: TWITTER/BLOG) 이중 레이어로 품질과 포맷 유연성 확보 | 2026-04-14 |
| ADR-032 | articles 데이터 재활용 콘텐츠 팩토리 | 기존 수집·AI 요약 파이프라인의 하류(downstream)로 content_generation_jobs 파이프라인 설계, 새 수집 비용 없이 외부 채널 확장 | 2026-04-14 |
| ADR-033 | content_job_sources 스냅샷 패턴 | 생성 작업 실행 시 articles 원본 데이터를 content_job_sources에 스냅샷 저장 — articles 변경 시에도 생성 콘텐츠 추적 가능 | 2026-04-14 |
| ADR-034 | generated_contents Soft Delete | 콘텐츠 삭제는 deleted_at 타임스탬프 기반 Soft Delete 적용, 하드 삭제 API 미제공 | 2026-04-14 |
| ADR-035 | PromptTemplateLoader 3단계 Fallback | Redis → DB → 코드 내장 Fallback 순서로 프롬프트 로드, Redis/DB 장애 시 서비스 중단 없이 기본 프롬프트 사용 | 2026-04-14 |
| ADR-036 | 프롬프트 버전 불변 이력 보존 | 수정 시 기존 버전을 변경하지 않고 새 버전 INSERT, 롤백은 타겟 버전 내용으로 새 버전 생성 (이력 영구 보존) | 2026-04-14 |
| ADR-037 | 드라이런 일 20회 제한 | 관리자당 일 20회 드라이런 제한, prompt_dry_run_logs COUNT 쿼리로 검증, 429 응답 | 2026-04-14 |
| ADR-038 | Yahoo Finance 비공식 API 주가 수집 | API Key 불필요 무료 API 활용, KOSPI→.KS / KOSDAQ→.KQ suffix 변환, 장 마감 후 18:30 평일 cron 수집 | 2026-04-14 |
| ADR-039 | 주가 중복 날짜 스킵 | existsByCodeAndDate() 로 이미 저장된 날짜는 INSERT 스킵, 재실행 안전 보장 | 2026-04-14 |
| ADR-040 | RSS 뉴스 자동 발행 (AutoPublishUseCase) | NEWS_OUTLET SUMMARIZED 기사를 5분 주기로 AUTO_PUBLISHED 전환, 제목 10자 이상 + 요약 존재 조건 충족 시 자동 발행 | 2026-04-21 |
| ADR-041 | 열람 히스토리 UPSERT 패턴 | 동일 viewerId+articleId 재열람 시 view_count 증가 + last_viewed_at 갱신, articles.view_count도 즉시 동기화 | 2026-04-21 |
| ADR-042 | 피드 랭킹 정렬 4가지 옵션 | latest(최신순), ranked(feedScore순), popular(조회수순), important(중요도순) — sort 파라미터로 선택 | 2026-04-21 |
| ADR-043 | publishedBy 추적 컬럼 | AUTO/SEMI_AUTO/MANUAL 3가지 발행 주체를 articles 테이블에 기록, 관리자 대시보드 분류용 | 2026-04-21 |
| ADR-044 | Ollama 단독 전환(무료 AI 전면 적용) | OpenAI 의존을 제거하고 Ollama 로컬 LLM(gemma3:1b/qwen2.5:3b)을 @Primary 어댑터로 사용. OpenAI 어댑터는 qualifier 분리로 잔존만 시키되 자동 주입 제외 | 2026-05-17 |
| ADR-045 | 모델 워밍업 + keep_alive 30분 | 부팅 직후 ApplicationReadyEvent로 짧은 호출로 모델 메모리 적재. 30분 keep_alive로 cold-start 5분→1~3초 단축 | 2026-05-17 |
| ADR-046 | CPU 배치 사이즈 정책 + 6분 read timeout | Docker CPU 환경에선 LLM 호출 시간 길어짐 → RSS 요약 배치 20→5, 텔레그램 요약 10→3, RestTemplate read timeout 6분. timeout 초과 시 어댑터별 fallback 적용 | 2026-05-17 |
| ADR-044 | 하이브리드 분류 점수 모델 | KEYWORD(0.45) + EMBEDDING(0.40) + SOURCE(0.10) + AI(0.05) 가중 합산 — anchor당 가중치 조정 가능, 점수 ≥ 0.55 또는 ≥ 0.30 + 격차 ≥ 0.10 시 HYBRID 결정 | 2026-05-17 |
| ADR-045 | 카테고리 anchor 임베딩 패턴 | 12개 카테고리(OTHERS 제외) 각각 1개 anchor 텍스트를 bge-m3로 1024차원 임베딩 → article 임베딩과 cosine 유사도로 의미 기반 분류 | 2026-05-17 |
| ADR-046 | article_category_scores 디버그 테이블 | 단일 기사 × 13개 카테고리 점수를 모두 저장하여 저신뢰 추적 및 관리자 디버깅 지원 (article_id, category) 복합키 | 2026-05-17 |
| ADR-047 | classified_by 분류 주체 추적 | RULE / EMBEDDING / HYBRID / AI / ADMIN_MANUAL / NONE 6가지 분류 주체를 articles.classified_by 컬럼에 기록 | 2026-05-17 |
| ADR-044 | RSS Job @Transactional 범위 분리 | collectFromAllActiveSourcesWithProgress() 전체 트랜잭션 제거, saveArticleIfNew()/markSourceScraped() 소스별 개별 트랜잭션으로 분리 — HTTP I/O 중 DB 커넥션 점유 방지 | 2026-05-17 |
| ADR-045 | RSS Job 최대 실행 시간 30분 제한 | RssCollectionJobService에 MAX_RUNNING_SECONDS=1800 추가, RUNNING 30분 초과 시 자동 FAILED 전환 + 강제 재시작 허용 — 네트워크 hang으로 인한 무한 수집 중단 방지 | 2026-05-17 |
| ADR-046 | DART API Key 이중 관리 | application-local.yml에 하드코딩된 DART API Key를 .env에도 동기화 저장 (DART_API_KEY), application.yml은 환경변수 우선 + application-local.yml 오버라이드 방식 | 2026-05-17 |
| ADR-048 | macOS 네이티브 Ollama 채택 (Metal GPU) | Docker 컨테이너 ollama는 Metal GPU 미지원으로 단건 100~350s → `brew install ollama` 호스트 네이티브 + Metal 가속으로 단건 26~36s(~10배). 기본 chat 모델 `qwen2.5:3b` 상향, timeout 120s, 스케줄러 batchSize=4(RSS) / 3(텔레그램)로 보수적 유지 | 2026-05-17 |
| ADR-049 | 콘텐츠 생성 비동기 afterCommit 훅 | `CreateContentJobUseCase` 의 `@Transactional` 메서드 내부에서 `CoroutineScope.launch` 즉시 실행 시 커밋 전 비동기 코루틴이 job 을 조회하면 null 발생 가능. `TransactionSynchronizationManager.registerSynchronization` 의 afterCommit 훅으로 커밋 직후에만 비동기 파이프라인 시작 → 영구 PENDING 결함 제거 | 2026-05-18 |
| ADR-050 | 비동기 콘텐츠 작업 실패 명시화 | `executeJobAsync` 가 `findById ?: return` 으로 조용히 종료되던 패턴 제거. job 미존재 시 ERROR 로그 + 소스 0건 시 즉시 FAILED 저장 + 모든 catch 분기는 `handleFailureOrRetry` 로 일관 처리 — 무한 PENDING/REFINING/GENERATING 클레임 차단 | 2026-05-18 |
| ADR-051 | LATEST_N 소스 필터 완화 | 콘텐츠 생성 LATEST_N 모드의 기본 statuses 를 `[SUMMARIZED, REVIEW_PENDING, AUTO_PUBLISHED, PUBLISHED]` 로 확장하고, 시간 필터를 `COALESCE(publishedAt, createdAt) >= cutoffAt` 으로 변경 — 신규 요약 직후(publishedAt=null) 기사도 소스 후보 진입 가능, 빈 결과 → 즉시 실패 패턴 제거 | 2026-05-18 |
| ADR-052 | Ollama 전용 RestTemplate + timeout-seconds 실제 적용 | `OllamaChatClient` 가 자체 `RestTemplateBuilder` 로 `readTimeout = ollama.chat.timeout-seconds(120s)` 적용된 전용 RestTemplate 생성. 기존 공용 RestTemplate(360s) 영향 분리 — Ollama 응답 지연 시 빠르게 끊고 FAILED 전환 | 2026-05-18 |
| ADR-053 | 콘텐츠 위저드 폴링 종료 + Soft Delete FE 연동 | `useContentJobStatusPolling` 의 `refetchInterval` 을 함수형으로 변경해 COMPLETED/FAILED 상태에서 자동 false 전환 → 종료 후 폴링 정지. `contentApi.deleteContent` + `useDeleteContent` 추가, `GeneratedContentViewer` 에 모든 상태에서 노출되는 삭제 버튼 (window.confirm 2단계 확인) — Phase 4.5 라이프사이클 닫힌 루프 완성 | 2026-05-18 |
| ADR-054 | 트위터 자유 텍스트 모드 (X 스타일 큐레이션) | V29 마이그레이션으로 `GENERATE_TWITTER` v2 활성, 사용자 정의 X 스타일 8개 규칙(첫 줄 훅, → 핵심, bullet, "핵심:", "결론:", 6~10줄 톤). `OllamaContentGeneratorAdapter` 의 TWITTER 분기를 `jsonMode=false` 로 변경, `parseTwitterFreeText` 가 trim 후 본문 그대로 contentBody 저장 + `format_style=X_FREE_TEXT_V29` 메타 기록. BLOG/NEWSLETTER/REPORT 는 여전히 JSON 모드 유지 | 2026-05-18 |
| ADR-055 | 1회성 promptOverride 패턴 (ConcurrentHashMap 운반) | 콘텐츠 만들기 위저드에서 "이번 작업에만 적용" 클릭 시 store→DTO→`CreateContentJobUseCase.pendingPromptOverrides` 로 1회성 system 프롬프트를 운반. afterCommit 훅이 발화 후 `executeJobAsync` 에서 `remove(jobId)` 하여 generator 에 전달 후 폐기 — DB 영속화 없음. `ContentGeneratorPort.generate(promptOverride: String? = null)` 시그니처에 default null. 길이 10,000자 초과 시 폴백 + 경고 로그 | 2026-05-18 |
| ADR-056 | 콘텐츠 본문 원본 URL footer 결정론적 첨부 | `CreateContentJobUseCase.appendSourceUrlsFooter` 가 사전 정해진 형식(`───\n📰 원문\n• [제목](url)`)으로 sources 의 `articleRepository.findByIds()` 결과를 첨부. originalUrl=null 행은 스킵, 본문에 이미 URL 포함 시 추가 스킵(LLM 환각 중복 방지), 모든 URL 누락 시 footer 생략. 출력 형식(TWITTER/BLOG/NEWSLETTER/REPORT) 무관 일괄 적용 | 2026-05-18 |
| ADR-057 | AI 작업 제목 추천 (위저드 진입 시 자동) | `SuggestJobTitleUseCase` + `POST /api/v1/admin/content-jobs/suggest-title` — 소스 5건 추출 → Ollama qwen2.5:3b 단발 호출(max_tokens=80, temperature=0.5) → 후처리(따옴표/번호 제거, 36자 절단). 프론트엔드 `Step2OutputConfig` 가 Step 2 진입 시 jobTitle 가 비어있을 때 자동 1회 호출, 사용자가 "🤖 AI 제목 추천" 버튼으로 재요청 가능. 응답 5~15초, 한국어 기사일수록 품질 양호 | 2026-05-18 |

---

## 코드-문서 동기화 규칙

1. **새 파일/기능 추가** → 해당 폴더의 `agents.md` 업데이트
2. **Phase 완료** → 루트 `agents.md` 개발 상태 요약 업데이트
3. **기술 결정** → ADR 추가
4. **규칙**: 각 `agents.md`는 자기 폴더 범위만 관리 (중복 최소화)
