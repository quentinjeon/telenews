# 🖥️ BACKEND AGENTS.MD — 백엔드 인덱스

**프로젝트**: TeleNews Backend  
**기술 스택**: Spring Boot 3.4.3 + Kotlin 2.1.20 + Java 21  
**최초 작성**: 2026-03-13  
**최종 업데이트**: 2026-04-14 (Phase 4.5 예정 — AI 콘텐츠 생성 시스템: contents-make PRD 반영)

> 📌 이 문서는 **백엔드 인덱스**입니다.  
> 각 레이어별 상세 `agents.md`를 참조하세요.

---

## agents.md 맵

```
backend/
├── agents.md                                ← 이 파일 (인덱스)
└── src/
    ├── main/kotlin/com/telenews/
    │   ├── domain/agents.md                 🔴 엔티티, Repository 포트, 예외
    │   ├── application/agents.md            🟡 UseCase, DTO, Port 인터페이스
    │   ├── infrastructure/agents.md         🟢 JPA, Telegram, AI, Security, Scheduler
    │   └── presentation/agents.md           🔵 Controller, SecurityConfig, CORS
    └── test/kotlin/com/telenews/
        └── agents.md                        🧪 단위/아키텍처/통합 테스트 전략
```

---

## 패키지 구조 (클린 아키텍처)

```
src/main/kotlin/com/telenews/
├── TeleNewsApplication.kt              ✅ @SpringBootApplication + @ConfigurationPropertiesScan
├── domain/                             🔴 순수 Kotlin (프레임워크 의존 금지)
│   ├── article/                        ✅ Article, ArticleCategory, ArticleStatus, ArticleRepository
│   ├── channel/                        ✅ Channel, ChannelStatus, SourceType, ChannelRepository
│   ├── theme/                          ✅ Theme, ThemeRepository
│   ├── classification/                 ✅ CategoryRule, ArticleTheme, RuleType, RuleConfig, Repositories
│   ├── message/                        ✅ RawMessage, RawMessageRepository
│   ├── content/                        📋 예정 (Phase 4.5) ContentGenerationJob, ContentJobSource, GeneratedContent, Enums, Repository 포트
│   └── common/                         ✅ DomainException (sealed class)
├── application/                        🟡 UseCase + Port
│   ├── article/usecase/                ✅ GetArticlesUseCase, ProcessArticleUseCase, CurateArticleUseCase
│   ├── channel/usecase/                ✅ ManageChannelUseCase (+ RSS 소스 등록/검증)
│   ├── theme/usecase/                  ✅ ManageThemeUseCase (테마 CRUD + 소스-테마 매핑)
│   ├── classification/                 ✅ ManageCategoryRuleUseCase, ClassifyArticleUseCase, DTOs
│   ├── scraper/                        ✅ ScrapeChannelsUseCase, CollectRssFeedsUseCase, RssCollectionJobService, RssCollectionAsyncExecutor, Port 인터페이스
│   └── content/                        📋 예정 (Phase 4.5) CreateContentJobUseCase, PreviewSourcesUseCase, RefineSourcesUseCase, GenerateContentUseCase, ApproveContentUseCase, ContentRefinerPort, ContentGeneratorPort
├── infrastructure/                     🟢 외부 시스템 연결
│   ├── persistence/                    ✅ JPA Entity + Repository 구현체 (article, channel, theme, message, classification)
│   ├── telegram/                       ✅ Bot API 어댑터
│   ├── ai/                             ✅ OpenAI GPT-4o-mini 어댑터
│   ├── scheduler/                      ✅ 스크래핑(5분) + RSS수집(10분) + AI처리(2분) 스케줄러
│   ├── security/                       ✅ JWT (Properties, Provider, Filter, Admin)
│   ├── ai/content/                     📋 예정 (Phase 4.5) OpenAiContentRefinerAdapter (Layer 1), OpenAiContentGeneratorAdapter (Layer 2: TWITTER/BLOG)
│   ├── persistence/content/            📋 예정 (Phase 4.5) ContentGenerationJobEntity, ContentJobSourceEntity, GeneratedContentEntity + JpaRepository + RepositoryImpl
│   ├── kafka/                          📋 예정 (producer/ + consumer/)
│   └── cache/                          📋 예정 (Redis)
└── presentation/                       🔵 REST API + 설정
    ├── rest/article/                   ✅ ArticleController (공개)
    ├── rest/channel/                   ✅ ChannelController (소스 등록/조회 + RSS 검증)
    ├── rest/auth/                      ✅ AuthController (로그인/토큰갱신)
    ├── rest/admin/                     ✅ AdminArticleController, AdminRssController, AdminSourceController, AdminThemeController, AdminClassificationController
    ├── rest/admin/content/             📋 예정 (Phase 4.5) AdminContentJobController, AdminGeneratedContentController
    ├── config/                         ✅ SecurityConfig, OpenApiConfig, WebConfig, AsyncConfig
    └── common/                         ✅ ApiResponse, GlobalExceptionHandler
```

---

## API 엔드포인트 요약

### 공개 API
| Method | Path | 설명 |
|--------|------|------|
| GET | `/api/v1/articles` | 뉴스 목록 (페이지네이션) |
| GET | `/api/v1/articles/search` | 뉴스 검색 |
| GET | `/api/v1/articles/{id}` | 뉴스 상세 |
| POST | `/api/v1/auth/login` | 관리자 로그인 |
| POST | `/api/v1/auth/refresh` | 토큰 갱신 |
| GET | `/api/v1/channels` | 채널/소스 목록 (?sourceType=NEWS_OUTLET) |
| GET | `/api/v1/channels/{id}` | 채널 상세 |

### 관리자 채널/소스 API (ADMIN)
| Method | Path | 설명 |
|--------|------|------|
| POST | `/api/v1/channels` | 텔레그램 채널 등록 |
| POST | `/api/v1/channels/news-outlets` | RSS 소스 등록 |
| POST | `/api/v1/channels/validate-rss` | RSS URL 검증 + 미리보기 |
| PUT | `/api/v1/channels/{id}` | 채널 수정 |
| PATCH | `/api/v1/channels/{id}/activate` | 활성화 |
| PATCH | `/api/v1/channels/{id}/deactivate` | 비활성화 |
| DELETE | `/api/v1/channels/{id}` | 삭제 |

### 관리자 테마 API (ADMIN)
| Method | Path | 설명 |
|--------|------|------|
| GET | `/api/v1/admin/themes` | 테마 목록 |
| POST | `/api/v1/admin/themes` | 테마 생성 |
| PUT | `/api/v1/admin/themes/{id}` | 테마 수정 |
| DELETE | `/api/v1/admin/themes/{id}` | 테마 삭제 |
| PATCH | `/api/v1/admin/themes/{id}/toggle` | 활성/비활성 토글 |
| GET | `/api/v1/admin/themes/source/{sourceId}` | 소스별 테마 조회 |
| PUT | `/api/v1/admin/themes/source/{sourceId}` | 소스-테마 할당 |

### 관리자 큐레이션 API (ADMIN)
| Method | Path | 설명 |
|--------|------|------|
| GET | `/api/v1/admin/articles/curation` | 큐레이션 대기 목록 |
| GET | `/api/v1/admin/articles/by-status` | 상태별 아티클 목록 |
| GET | `/api/v1/admin/articles/stats` | 큐레이션 통계 |
| PATCH | `/api/v1/admin/articles/{id}/review` | 검토 시작 |
| PATCH | `/api/v1/admin/articles/{id}/publish` | 발행 |
| PATCH | `/api/v1/admin/articles/{id}/reject` | 반려 |
| PATCH | `/api/v1/admin/articles/{id}/hold` | 보류 |
| POST | `/api/v1/admin/articles/batch-publish` | 일괄 발행 |
| POST | `/api/v1/admin/rss/collect?force=true` | 비동기 RSS 수집 트리거 (202 Accepted, force=true: needsScraping 바이패스) |
| GET | `/api/v1/admin/rss/collect/status` | 수집 상태 조회 (폴링, sourceDetails 포함) |

### 관리자 콘텐츠 생성 API (ADMIN) — Phase 4.5 예정

| Method | Path | 설명 |
|--------|------|------|
| POST | `/api/v1/admin/content-jobs` | 콘텐츠 생성 작업 시작 (202 Accepted) |
| GET | `/api/v1/admin/content-jobs` | 작업 목록 조회 (페이지네이션) |
| GET | `/api/v1/admin/content-jobs/{id}` | 작업 상세 (소스 + 생성 결과 포함) |
| GET | `/api/v1/admin/content-jobs/{id}/status` | 작업 상태 폴링 |
| POST | `/api/v1/admin/content-jobs/preview-sources` | 소스 후보 미리보기 |
| GET | `/api/v1/admin/generated-contents` | 생성 콘텐츠 목록 |
| GET | `/api/v1/admin/generated-contents/{id}` | 콘텐츠 상세 |
| PUT | `/api/v1/admin/generated-contents/{id}` | 콘텐츠 수정 (edited_body) |
| POST | `/api/v1/admin/generated-contents/{id}/approve` | 콘텐츠 승인 |
| POST | `/api/v1/admin/generated-contents/{id}/reject` | 콘텐츠 반려 (사유 필수) |

### 관리자 분류 규칙 API (ADMIN)
| Method | Path | 설명 |
|--------|------|------|
| GET | `/api/v1/admin/classification/rules` | 분류 규칙 목록 (?themeId= 선택) |
| GET | `/api/v1/admin/classification/rules/{id}` | 분류 규칙 상세 |
| POST | `/api/v1/admin/classification/rules` | 분류 규칙 생성 |
| PUT | `/api/v1/admin/classification/rules/{id}` | 분류 규칙 수정 |
| DELETE | `/api/v1/admin/classification/rules/{id}` | 분류 규칙 삭제 |
| PATCH | `/api/v1/admin/classification/rules/{id}/toggle` | 규칙 활성/비활성 토글 |
| POST | `/api/v1/admin/classification/classify` | 미분류 기사 일괄 분류 |
| POST | `/api/v1/admin/classification/classify/{articleId}` | 단일 기사 분류 |
| GET | `/api/v1/admin/classification/stats` | 분류 통계 |
| POST | `/api/v1/admin/classification/reclassify-all` | 전체 기사 재분류 + Article.category 동기화 |

---

## 테스트 현황

| 유형 | 수량 | 상태 | 상세 |
|------|------|------|------|
| 도메인 단위 | 21개 (Channel 12 + Article 9) | ✅ 통과 | `test/agents.md` |
| UseCase 단위 | 8개 (ManageChannelUseCase) | ✅ 통과 | `test/agents.md` |
| 인프라 단위 | 10개 (JwtTokenProvider) | ✅ 통과 | `test/agents.md` |
| 아키텍처 | 3개 (ArchUnit) | ✅ 통과 | `test/agents.md` |
| **합계** | **44개** | ✅ **ALL PASS** | |
| 통합 테스트 | — | 📋 예정 | Testcontainers |
| API 테스트 | — | 📋 예정 | MockMvc |

---

## 개발 상태

### 완료 ✅
- [x] 도메인 엔티티 4개 (Article, Channel, Theme, RawMessage) — 순수 Kotlin
- [x] Repository 포트 4개 + JPA 구현체 4개
- [x] UseCase 7개 (조회, 등록관리, 스크래핑, AI 처리, RSS 수집, 큐레이션, 테마관리)
- [x] REST API Controller 7개 (Article, Channel, Auth, AdminArticle, AdminRss, AdminSource, AdminTheme)
- [x] JWT 인증 시스템 (생성/검증/필터/Spring Security)
- [x] 텔레그램 Bot API 어댑터 + OpenAI GPT-4o-mini 어댑터
- [x] 스케줄러 (5분 텔레그램 + 10분 RSS + 2분 AI 처리)
- [x] RSS 피드 수집 (RSS 2.0 + Atom 지원, link 기반 중복 방지)
- [x] 큐레이션 워크플로우 (DRAFT → PUBLISHED, 일괄 발행)
- [x] 테마 CRUD + 소스-테마 N:M 매핑
- [x] Flyway 마이그레이션 V1~V9 (스키마 + 시드 데이터 + 분류 규칙 + 소스 교체 + 뉴시스 대체)
- [x] RSS 소스 20개 시드 (한국 12 + 해외 8), 테마 12개 시드
- [x] 단위 테스트 44개 전체 통과
- [x] 비동기 RSS 수집 (RssCollectionJobService + RssCollectionAsyncExecutor)
- [x] 수집 상태 API (POST 202 트리거 + GET 폴링)
- [x] AsyncConfig (ThreadPoolTaskExecutor, @Async 셀프-호출 방지)
- [x] 스케줄러-JobService 연동 (중복 실행 방지)
- [x] 분류 규칙 도메인 (CategoryRule, ArticleTheme, RuleConfig sealed class)
- [x] 분류 규칙 CRUD UseCase (ManageCategoryRuleUseCase)
- [x] 자동 분류 UseCase (ClassifyArticleUseCase — 단일/일괄/전체 재분류 + Article.category 동기화)
- [x] 분류 규칙 JPA 영속성 어댑터 (CategoryRule, ArticleTheme)
- [x] 분류 규칙 REST API (AdminClassificationController — 10개 엔드포인트, reclassify-all 포함)
- [x] 분류 규칙 시드 데이터 30개 (V5: KEYWORD 12개 + V6: SOURCE_BASED 3 + KEYWORD 15 = 18개)
- [x] Article.category ← Theme.slug 동기화 (ArticleCategory.fromThemeSlug, Article.updateCategory)
- [x] RSS 수집 시 즉시 분류 + Article.category 자동 설정 (CollectRssFeedsUseCase)
- [x] V7 마이그레이션: 기존 기사 category 일괄 동기화
- [x] 분류 통계 유니크 기사 수 기반으로 수정 (totalClassified=COUNT DISTINCT, totalMappings=1:N 합산)
- [x] forceCollect 파라미터: 수동 수집 시 needsScraping() 바이패스 (CollectRssFeedsUseCase → AsyncExecutor → JobService → Controller)
- [x] CollectionResult 확장: sourceDetails, skippedSources, totalActiveSources 필드 추가
- [x] sanitizeRssXml(): HTML 블록 태그 60종+, script/style/iframe/video 제거, & 이스케이프
- [x] 스케줄러 간격 12시간 → 10분 변경 (application.yml: rss.collection.interval-ms)
- [x] V8 마이그레이션: SBS뉴스→MoneyToday, Reuters→Bloomberg, CNBC→MarketWatch, 서울경제 URL 수정, 중앙일보 INACTIVE
- [x] V9 마이그레이션: 이데일리→뉴시스 경제 (RSS 서비스 중단)
- [x] 19/19 소스 전체 수집 성공 검증 (중앙일보만 INACTIVE — RSS 미제공)
- [x] Flyway 마이그레이션 V1~V9

### Phase 3 진행 중 🔧 — 통합 콘텐츠 모델 + DART 공시
- [x] V10 마이그레이션: articles.content_type + content_hash + disclosure_details 테이블
- [x] 도메인: ContentType enum (NEWS, DISCLOSURE, RESEARCH, MARKET)
- [x] 도메인: SourceType enum 확장 (DART, KIND, SECURITIES)
- [x] 도메인: ArticleStatus enum 확장 (AUTO_PUBLISHED) + isPublished() 수정
- [x] 도메인: Article.contentType, contentHash 필드 + autoPublish() + createFromDartDisclosure()
- [x] 도메인: DisclosureDetail 엔티티 + DisclosureDetailRepository 포트
- [x] 도메인: Stock.dartCorpCode, listingDate, marketCap 확장 + Market.KONEX
- [x] 도메인: ArticleRepository contentType 필터 메서드 + existsByContentHash()
- [x] 인프라: ArticleEntity.contentType, contentHash 필드 매핑
- [x] 인프라: DisclosureDetailEntity + DisclosureDetailJpaRepository
- [x] 인프라: ArticleJpaRepository contentType 필터 쿼리 메서드
- [x] 인프라: ArticleRepositoryImpl + DisclosureDetailRepositoryImpl 구현
- [x] DTO: ArticleResponse.contentType + DisclosureDetailResponse
- [x] DTO: ArticleSearchQuery.contentType 필터 파라미터
- [x] UseCase: GetArticlesUseCase contentType 필터 + DisclosureDetail 조회
- [x] UseCase: CurateArticleUseCase.CurationStats autoPublishedCount
- [x] REST API: ArticleController ?contentType= 쿼리 파라미터
- [x] REST API: AdminArticleController contentType 응답 필드
- [ ] 인프라: DART OpenAPI 어댑터 (DartApiClient + DartNormalizer)
- [ ] UseCase: CollectDartDisclosuresUseCase (공시 수집 + 정규화 → articles 저장)
- [ ] UseCase: content_type별 AI 프롬프트 분기 (ProcessArticleUseCase 확장)
- [ ] REST API: 종목 API (StockController — /api/v1/stocks)
- [ ] REST API: 공시 수동 수집 트리거 (POST /api/v1/admin/collect/disclosures)

### 진행 🔧 — Phase 4: 에이전트 기반 트레이딩 시스템
- [x] V15 마이그레이션: users + agent_signals + agent_signal_factors + signal_accuracy_checks
- [x] V16 마이그레이션: user_portfolios + user_decisions + user_watchlists
- [x] V17 마이그레이션: daily_briefings + technical_indicators + agent_conversations + notifications
- [x] 도메인: AgentSignal, SignalFactor, SignalAccuracyCheck, TechnicalIndicator 엔티티
- [x] 도메인: User, UserPortfolio, UserDecision, UserWatchlist 엔티티
- [x] 도메인: AgentType, SignalType, FactorType enum
- [x] Repository 포트: AgentSignalRepository, SignalFactorRepository, SignalAccuracyCheckRepository, TechnicalIndicatorRepository
- [x] Repository 포트: UserRepository, UserPortfolioRepository, UserDecisionRepository, UserWatchlistRepository
- [x] JPA 엔티티 + Repository 구현체 (agent/, user/)
- [x] UseCase: NewsAgentUseCase (뉴스 감성·중요도·밀도·공시 영향도)
- [x] UseCase: ChartAgentUseCase (RSI, MACD, Bollinger, MA, Volume)
- [x] UseCase: PortfolioAgentUseCase (보유 비중, 미실현 손익, 집중도 리스크)
- [x] UseCase: SignalAggregatorUseCase (3개 에이전트 가중 합산 + 신뢰도)
- [x] Service: TechnicalIndicatorService (지표 계산 + 저장)
- [x] DTO: AgentSignalDtos (GenerateSignalRequest, SignalResponse, AggregatedSignalResponse 등)
- [x] REST API: StockSignalController (/api/v1/signals — generate, latest, history, factors)
- [x] SecurityConfig: 시그널 API 권한 설정 (GET 공개, POST USER/ADMIN)
- [ ] 시그널 적중률 자동 추적 배치 (1/3/7/30일 후 체크)
- [ ] 일일 브리핑 생성 + 알림 시스템
- [ ] 프론트엔드: 종목 시그널 대시보드 UI

### 예정 📋 — Phase 4.5: AI 콘텐츠 생성 시스템 (contents-make)
- [ ] V18 마이그레이션: `content_generation_jobs`, `content_job_sources`, `generated_contents` (Soft Delete 포함)
- [ ] 도메인: `ContentGenerationJob`, `ContentJobSource`, `GeneratedContent` 엔티티
- [ ] 도메인: `OutputFormat`, `SelectionMode`, `ContentJobStatus`, `ContentStatus` enum
- [ ] 도메인: `ContentGenerationJobRepository`, `ContentJobSourceRepository`, `GeneratedContentRepository` 포트
- [ ] Application Port: `ContentRefinerPort` (Layer 1), `ContentGeneratorPort` (Layer 2)
- [ ] UseCase: `CreateContentJobUseCase` (MANUAL + LATEST_N 소스 선택)
- [ ] UseCase: `PreviewSourcesUseCase` (소스 후보 미리보기)
- [ ] UseCase: `RefineSourcesUseCase` (Prompt Layer 1 — refined_context 생성)
- [ ] UseCase: `GenerateContentUseCase` (Prompt Layer 2 — TWITTER/BLOG 포맷 생성)
- [ ] UseCase: `GetContentJobsUseCase` (작업 목록/상세/상태 폴링)
- [ ] UseCase: `ApproveContentUseCase` (승인/반려 워크플로우)
- [ ] 인프라: `OpenAiContentRefinerAdapter` (Layer 1 구현)
- [ ] 인프라: `OpenAiContentGeneratorAdapter` (Layer 2: TWITTER + BLOG 구현)
- [ ] 인프라: JPA 엔티티 + RepositoryImpl (`content/` 패키지)
- [ ] Presentation: `AdminContentJobController` (POST 생성·조회·상태폴링·소스미리보기)
- [ ] Presentation: `AdminGeneratedContentController` (CRUD + 승인/반려)
- [ ] SecurityConfig: `/api/v1/admin/content-*` ADMIN 권한 설정
- [ ] DomainException 확장: `ContentJobNotFound`, `GeneratedContentNotFound`, `ContentJobAlreadyRunning`

### 예정 📋 — Phase 5+: 리서치/의사결정/고도화
- [ ] 증권사 리서치 수집 (RSS/HTML 파싱)
- [ ] Kafka Producer/Consumer
- [ ] Redis 캐시 어댑터
- [ ] 통합 테스트 (Testcontainers)
- [ ] Dockerfile + CI/CD

---

## 코드-문서 동기화 규칙

1. **새 파일 추가** → 해당 레이어의 `agents.md` 업데이트
2. **API 변경** → `presentation/agents.md` + 이 인덱스의 API 테이블 업데이트
3. **테스트 추가** → `test/agents.md` + 이 인덱스의 테스트 현황 업데이트
4. **규칙**: 각 레이어 `agents.md`는 자기 범위만 관리
