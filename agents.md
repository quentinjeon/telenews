# 🤖 AGENTS.MD — 루트 인덱스 문서

**프로젝트**: Telegram News Aggregator (TeleNews)  
**최초 작성**: 2026-03-13  
**최종 업데이트**: 2026-03-14  
**버전**: v3.6.0 (Phase 2.8 — RSS 수집 안정화 + 전체 소스 활성화)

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
┌─────────────────────────┐     ┌─────────────────────────────┐
│   텔레그램 채널/그룹       │     │  RSS 소스 (한국 12 + 해외 8)  │
└────────────┬────────────┘     └──────────────┬──────────────┘
             │ Telegram Bot API                │ HTTP/XML 파싱
             ▼                                 ▼
┌─────────────────────────────────────────────────────────────────┐
│        수집 스케줄러 (ScrapingScheduler)                          │
│        - 텔레그램: 5분 주기  |  RSS: 10분 주기                     │
│        - AI 요약: 2분 주기   |  중복 URL 방지                      │
└──────────────────────────┬──────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              AI Summarizer (OpenAI GPT-4o-mini)                 │
│              - 메시지 요약 / 키워드 추출                           │
│              - 카테고리 분류 / 중요도 점수                          │
└──────────────────────────┬──────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│         큐레이션 워크플로우 (Admin Dashboard)                      │
│         DRAFT → SUMMARIZED → IN_REVIEW → PUBLISHED / REJECTED   │
│         - 수동 수집 트리거  |  테마 관리  |  소스-테마 매핑           │
└──────────────────────────┬──────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              REST API (Spring Boot 3.4.3 + Kotlin)              │
│              - JWT 인증 / 페이지네이션 / 검색                      │
│              - 테마 CRUD / 소스-테마 매핑 / RSS 검증                │
└──────────────────────────┬──────────────────────────────────────┘
                           │ HTTPS
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              Next.js 16.1.6 Frontend                            │
│              - 뉴스 피드 (무한 스크롤)                             │
│              - 관리자: 소스·테마 관리, 뉴스 큐레이션                  │
│              - RSS 소스 등록 + URL 검증 + 미리보기                  │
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

## 개발 상태 요약 (2026-03-14)

| Phase | 상태 | 핵심 내용 |
|-------|------|----------|
| **Phase 1** | ✅ 완료 | PRD, 인프라, 백엔드 도메인/UseCase/어댑터/API |
| **Phase 1.5** | ✅ 완료 | 프론트엔드 뉴스 피드, 상세, 카테고리, 검색 |
| **Phase 2** | ✅ 완료 | 관리자 대시보드, JWT 인증, 로그인, 단위 테스트 44개 |
| **Phase 2.5** | ✅ 완료 | RSS 뉴스 수집, 테마 관리, 소스-테마 매핑, 큐레이션 워크플로우, 수동 수집 |
| **Phase 2.6** | ✅ 완료 | 비동기 RSS 수집 전환 (Job 기반, 폴링 상태 조회) |
| **Phase 2.7** | ✅ 완료 | 기사 카테고리 자동 분류 규칙 (키워드/소스 기반, 규칙 CRUD, 일괄 분류, Article.category 동기화) |
| **Phase 2.8** | ✅ 완료 | RSS 수집 안정화 (forceCollect, XML sanitize, 소스 교체, 무한스크롤 수정) |
| **Phase 3** | 📋 예정 | 자동 발행 규칙, 열람 히스토리, 뉴스피드 테마 필터, 랭킹 |
| **Phase 4** | 📋 예정 | Kafka, Redis 캐시, CI/CD, AWS 배포 |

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

---

## 코드-문서 동기화 규칙

1. **새 파일/기능 추가** → 해당 폴더의 `agents.md` 업데이트
2. **Phase 완료** → 루트 `agents.md` 개발 상태 요약 업데이트
3. **기술 결정** → ADR 추가
4. **규칙**: 각 `agents.md`는 자기 폴더 범위만 관리 (중복 최소화)
