# 🤖 AGENTS.MD — 루트 인덱스 문서

**프로젝트**: Telegram News Aggregator (TeleNews)  
**최초 작성**: 2026-03-13  
**최종 업데이트**: 2026-03-13  
**버전**: v2.0.0 (Phase 2 완료)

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
┌─────────────────────────────────────────────────────────────────┐
│                     텔레그램 채널/그룹                            │
└──────────────────────────┬──────────────────────────────────────┘
                           │ Telegram Bot API
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              Scraper Service (Kotlin Coroutines)                 │
│              - 5분마다 채널 폴링                                  │
│              - 중복 메시지 필터링                                  │
└──────────────────────────┬──────────────────────────────────────┘
                           │ (Kafka: raw-messages — 📋 예정)
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              AI Summarizer (OpenAI GPT-4o-mini)                 │
│              - 메시지 요약 / 키워드 추출                           │
│              - 카테고리 분류 / 중요도 점수                          │
└──────────────────────────┬──────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              REST API (Spring Boot 3.4.3 + Kotlin)              │
│              - JWT 인증 / 페이지네이션 / 검색                      │
└──────────────────────────┬──────────────────────────────────────┘
                           │ HTTPS
                           ▼
┌─────────────────────────────────────────────────────────────────┐
│              Next.js 16.1.6 Frontend                            │
│              - 뉴스 피드 (무한 스크롤)                             │
│              - 실시간 검색 / 카테고리 필터                          │
│              - 관리자 대시보드                                     │
└─────────────────────────────────────────────────────────────────┘
```

---

## 주요 도메인 개념

### 핵심 엔티티

| 엔티티 | 설명 | 상세 문서 |
|--------|------|----------|
| `Channel` | 스크래핑 대상 텔레그램 채널 | `domain/agents.md` |
| `RawMessage` | 텔레그램에서 수집된 원본 메시지 | `domain/agents.md` |
| `Article` | AI 요약 처리된 뉴스 아티클 | `domain/agents.md` |

### 핵심 유즈케이스

| 유즈케이스 | 설명 | 상세 문서 |
|------------|------|----------|
| `ManageChannelUseCase` | 채널 CRUD 관리 | `application/agents.md` |
| `ScrapeChannelsUseCase` | 채널 메시지 수집 | `application/agents.md` |
| `ProcessArticleUseCase` | AI 요약 → 아티클 발행 | `application/agents.md` |
| `GetArticlesUseCase` | 뉴스 조회/검색 | `application/agents.md` |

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
| **Phase 3** | 📋 예정 | Kafka, Redis 캐시, Admin API, 통합 테스트, Docker |
| **Phase 4** | 📋 예정 | CI/CD, AWS 인프라, ECS 배포, 모니터링 |

### 상세 상태 → 각 폴더 `agents.md` 참조

---

## 기술 결정 사항 (ADR)

| ID | 결정 | 이유 | 날짜 |
|----|------|------|------|
| ADR-001 | Telegram Bot API 우선 | 구현 간단, 무료 | 2026-03-13 |
| ADR-002 | Kafka 3.9.0 | 안정적 파이프라인 처리 | 2026-03-13 |
| ADR-003 | OpenAI GPT-4o-mini | 비용 효율적 요약 품질 | 2026-03-13 |
| ADR-004 | Clean Architecture 4계층 | 도메인 격리, 테스트 용이 | 2026-03-13 |

---

## 코드-문서 동기화 규칙

1. **새 파일/기능 추가** → 해당 폴더의 `agents.md` 업데이트
2. **Phase 완료** → 루트 `agents.md` 개발 상태 요약 업데이트
3. **기술 결정** → ADR 추가
4. **규칙**: 각 `agents.md`는 자기 폴더 범위만 관리 (중복 최소화)
