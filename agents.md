# 🤖 AGENTS.MD — 루트 인덱스 문서

**프로젝트**: Telegram News Aggregator (TeleNews)  
**최초 작성**: 2026-03-13  
**최종 업데이트**: 2026-03-13  
**버전**: v3.0.0 (Phase 2.5 — RSS 뉴스 수집 + 큐레이션 완료)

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

---

## 프로젝트 구조

```
snu_eng_study_grade1/
├── project.mdc                        # 전체 프로젝트 규칙
├── backend.mdc                        # 백엔드 개발 규칙
├── frontend.mdc                       # 프론트엔드 개발 규칙
├── Docs/prd/                          # PRD + handoff 문서
├── backend/                           # Spring Boot 3.4.3 + Kotlin 2.1.20
├── frontend/                          # Next.js 16.1.6 + React 19.2.3
├── docker-compose.yml                 # 로컬 개발 환경 (MySQL + Redis + Kafka)
└── .gitignore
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

## 개발 상태 요약 (2026-03-13)

| Phase | 상태 | 핵심 내용 |
|-------|------|----------|
| **Phase 1** | ✅ 완료 | PRD, 인프라, 백엔드 도메인/UseCase/어댑터/API |
| **Phase 1.5** | ✅ 완료 | 프론트엔드 뉴스 피드, 상세, 카테고리, 검색 |
| **Phase 2** | ✅ 완료 | 관리자 대시보드, JWT 인증, 로그인, 단위 테스트 44개 |
| **Phase 2.5** | ✅ 완료 | RSS 뉴스 수집, 테마 관리, 소스-테마 매핑, 큐레이션 워크플로우, 수동 수집 |
| **Phase 3** | 📋 예정 | 자동 발행 규칙, 열람 히스토리, 뉴스피드 테마 필터, 랭킹 |
| **Phase 4** | 📋 예정 | Kafka, Redis 캐시, CI/CD, AWS 배포 |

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

---

## 코드-문서 동기화 규칙

1. **새 파일/기능 추가** → 해당 폴더의 `agents.md` 업데이트
2. **Phase 완료** → 루트 `agents.md` 개발 상태 요약 업데이트
3. **기술 결정** → ADR 추가
4. **규칙**: 각 `agents.md`는 자기 폴더 범위만 관리 (중복 최소화)
