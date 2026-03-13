# 📦 개발 Handoff 문서

**프로젝트**: TeleNews (Telegram News Aggregator)  
**작성일**: 2026-03-13 (Phase 2 업데이트)  
**레퍼런스**: [moneytoring.ai](https://www.moneytoring.ai/)

---

## 1. 완료된 작업 ✅

### 1-1. 프로젝트 규칙 / 문서

| 파일 | 상태 | 설명 |
|------|------|------|
| `project.mdc` | ✅ 완료 | 전체 프로젝트 규칙 (2026.03 기준 기술 스택 확정) |
| `backend.mdc` | ✅ 완료 | Spring Boot Kotlin 백엔드 개발 규칙 |
| `frontend.mdc` | ✅ 완료 | Next.js 프론트엔드 개발 규칙 |
| `agents.md` (루트) | ✅ 완료 | 프로젝트 전체 아키텍처 개요 |
| `backend/agents.md` | ✅ 완료 | 백엔드 구현 상태 + 패키지 구조 동기화 |
| `Docs/prd/telegram-news-aggregator-prd.md` | ✅ 완료 | PRD v1.1.0 (moneytoring.ai 레퍼런스 반영) |
| `.gitignore` | ✅ 완료 | Java/Kotlin/Node.js/환경 파일 무시 설정 |

### 1-2. 인프라 / 설정

| 파일 | 상태 | 설명 |
|------|------|------|
| `docker-compose.yml` | ✅ 완료 | MySQL 8.4 + Redis 7.4 + Kafka 3.9 로컬 개발 환경 |
| `backend/build.gradle.kts` | ✅ 완료 | Spring Boot 3.4.3 + Kotlin 2.1.20 + 전체 의존성 |
| `backend/settings.gradle.kts` | ✅ 완료 | 프로젝트 이름 설정 |
| `backend/src/main/resources/application.yml` | ✅ 완료 | 메인 설정 (DB, Redis, Kafka, Security, OpenAPI 등) |
| `backend/src/main/resources/application-local.yml` | ✅ 완료 | 로컬 프로파일 설정 |
| `backend/src/main/resources/db/migration/V1__init_schema.sql` | ✅ 완료 | Flyway 초기 스키마 (channels, raw_messages, articles) |

### 1-3. 백엔드 — 도메인 레이어 (Domain Layer)

| 파일 | 상태 | 규칙 준수 |
|------|------|-----------|
| `domain/article/Article.kt` | ✅ 완료 | ✅ 순수 Kotlin data class, JPA 의존 없음 |
| `domain/article/ArticleCategory.kt` | ✅ 완료 | ✅ 금융 중심 enum (ECONOMY, STOCK, CRYPTO 등) |
| `domain/article/ArticleStatus.kt` | ✅ 완료 | ✅ enum + 도메인 행위 메서드 |
| `domain/article/ArticleRepository.kt` | ✅ 완료 | ✅ 포트 인터페이스 (DIP) |
| `domain/channel/Channel.kt` | ✅ 완료 | ✅ 순수 data class + 팩토리 메서드 |
| `domain/channel/ChannelStatus.kt` | ✅ 완료 | ✅ enum |
| `domain/channel/ChannelRepository.kt` | ✅ 완료 | ✅ 포트 인터페이스 |
| `domain/message/RawMessage.kt` | ✅ 완료 | ✅ 순수 data class |
| `domain/message/RawMessageRepository.kt` | ✅ 완료 | ✅ 포트 인터페이스 |
| `domain/common/DomainException.kt` | ✅ 완료 | ✅ sealed class 예외 계층 |

### 1-4. 백엔드 — 애플리케이션 레이어 (Application Layer)

| 파일 | 상태 | 규칙 준수 |
|------|------|-----------|
| `application/article/usecase/GetArticlesUseCase.kt` | ✅ 완료 | ✅ @Service + @Transactional(readOnly) |
| `application/article/usecase/ProcessArticleUseCase.kt` | ✅ 완료 | ✅ AI 요약 → 발행 파이프라인 |
| `application/article/dto/ArticleDtos.kt` | ✅ 완료 | ✅ Response/Query DTO 분리 |
| `application/channel/usecase/ManageChannelUseCase.kt` | ✅ 완료 | ✅ CRUD UseCase |
| `application/channel/dto/ChannelDtos.kt` | ✅ 완료 | ✅ Command/Response DTO |
| `application/scraper/usecase/ScrapeChannelsUseCase.kt` | ✅ 완료 | ✅ 채널 스크래핑 UseCase |
| `application/scraper/port/TelegramScraperPort.kt` | ✅ 완료 | ✅ 출력 어댑터 포트 인터페이스 |
| `application/scraper/port/AiSummarizerPort.kt` | ✅ 완료 | ✅ AI 요약 포트 인터페이스 |

### 1-5. 백엔드 — 인프라 레이어 (Infrastructure Layer)

| 파일 | 상태 | 규칙 준수 |
|------|------|-----------|
| `infrastructure/persistence/article/ArticleEntity.kt` | ✅ 완료 | ✅ @Entity + toDomain()/fromDomain() 변환 |
| `infrastructure/persistence/article/ArticleJpaRepository.kt` | ✅ 완료 | ✅ Spring Data JPA |
| `infrastructure/persistence/article/ArticleRepositoryImpl.kt` | ✅ 완료 | ✅ 포트 구현체 (DIP) |
| `infrastructure/persistence/channel/ChannelEntity.kt` | ✅ 완료 | ✅ @Entity + 변환 메서드 |
| `infrastructure/persistence/channel/ChannelJpaRepository.kt` | ✅ 완료 | ✅ Spring Data JPA |
| `infrastructure/persistence/channel/ChannelRepositoryImpl.kt` | ✅ 완료 | ✅ 포트 구현체 |
| `infrastructure/persistence/message/RawMessageEntity.kt` | ✅ 완료 | ✅ @Entity + 변환 메서드 |
| `infrastructure/persistence/message/RawMessageJpaRepository.kt` | ✅ 완료 | ✅ Spring Data JPA |
| `infrastructure/persistence/message/RawMessageRepositoryImpl.kt` | ✅ 완료 | ✅ 포트 구현체 |
| `infrastructure/telegram/TelegramBotAdapter.kt` | ✅ 완료 | ✅ TelegramScraperPort 구현체 |
| `infrastructure/telegram/TelegramConfig.kt` | ✅ 완료 | ✅ RestTemplate Bean |
| `infrastructure/ai/OpenAiSummarizerAdapter.kt` | ✅ 완료 | ✅ AiSummarizerPort 구현체 (GPT-4o-mini) |
| `infrastructure/scheduler/ScrapingScheduler.kt` | ✅ 완료 | ✅ 5분 스크래핑 + 2분 AI 처리 |

### 1-6. 백엔드 — 프레젠테이션 레이어 (Presentation Layer)

| 파일 | 상태 | 규칙 준수 |
|------|------|-----------|
| `presentation/rest/article/ArticleController.kt` | ✅ 완료 | ✅ @RestController + Swagger 어노테이션 |
| `presentation/rest/channel/ChannelController.kt` | ✅ 완료 | ✅ CRUD REST API |
| `presentation/config/SecurityConfig.kt` | ✅ 완료 | ✅ MVP 공개 모드 (추후 JWT) |
| `presentation/config/OpenApiConfig.kt` | ✅ 완료 | ✅ Swagger UI 설정 |
| `presentation/config/WebConfig.kt` | ✅ 완료 | ✅ CORS (localhost:3000) |
| `presentation/common/ApiResponse.kt` | ✅ 완료 | ✅ 표준 응답 래퍼 |
| `presentation/common/GlobalExceptionHandler.kt` | ✅ 완료 | ✅ DomainException → HTTP 상태 매핑 |

### 1-7. 프론트엔드 — Phase 1.5

| 항목 | 상태 | 설명 |
|------|------|------|
| Next.js 프로젝트 초기화 | ✅ 완료 | Next.js 16.1.6 + React 19.2.3 + TypeScript + Tailwind CSS |
| 추가 패키지 설치 | ✅ 완료 | TanStack Query, Zustand, Axios, shadcn/ui, Zod, date-fns, lucide-react 등 |
| API 클라이언트 설정 | ✅ 완료 | Axios + JWT 토큰 자동 주입/갱신 인터셉터 |
| 뉴스 피드 메인 페이지 | ✅ 완료 | 무한 스크롤, 카드 UI, 카테고리 필터 |
| 뉴스 상세 페이지 | ✅ 완료 | `/articles/[id]` 동적 라우트 |
| 카테고리 필터/사이드바 | ✅ 완료 | 사이드바 카테고리 선택, 키워드 검색 |
| 공통 컴포넌트 | ✅ 완료 | Header, Footer, Sidebar, EmptyState, LoadingSpinner |
| 도메인 타입 정의 | ✅ 완료 | `entities/` (article, channel, auth, common) |

### 1-8. 프론트엔드 — Phase 2 (관리자)

| 항목 | 상태 | 설명 |
|------|------|------|
| 관리자 대시보드 레이아웃 | ✅ 완료 | `(admin)` 라우트 그룹 + 전용 사이드바 |
| 관리자 대시보드 통계 | ✅ 완료 | 채널 현황, 시스템 상태 카드 (`/dashboard`) |
| 채널 관리 페이지 | ✅ 완료 | 등록/활성화/비활성화/삭제 CRUD (`/dashboard/channels`) |
| 로그인 페이지 | ✅ 완료 | `/login` (Zod + React Hook Form 검증) |
| 인증 상태 관리 | ✅ 완료 | Zustand persist + localStorage |
| 인증 보호 라우팅 | ✅ 완료 | 미인증 시 로그인 리다이렉트 |

### 1-9. 백엔드 — Phase 2 (인증 + 테스트)

| 파일 | 상태 | 규칙 준수 |
|------|------|-----------|
| `infrastructure/security/JwtProperties.kt` | ✅ 완료 | ✅ @ConfigurationProperties |
| `infrastructure/security/JwtTokenProvider.kt` | ✅ 완료 | ✅ HMAC-SHA256 토큰 생성/검증 |
| `infrastructure/security/JwtAuthenticationFilter.kt` | ✅ 완료 | ✅ OncePerRequestFilter |
| `infrastructure/security/AdminProperties.kt` | ✅ 완료 | ✅ 환경변수 기반 관리자 인증 |
| `presentation/rest/auth/AuthController.kt` | ✅ 완료 | ✅ 로그인/토큰갱신 API |
| `presentation/config/SecurityConfig.kt` | ✅ 완료 | ✅ JWT 필터 + 공개/인증 분리 |
| `test/domain/ChannelTest.kt` | ✅ 완료 | ✅ 12개 테스트 (Kotest) |
| `test/domain/ArticleTest.kt` | ✅ 완료 | ✅ 9개 테스트 (Kotest) |
| `test/application/ManageChannelUseCaseTest.kt` | ✅ 완료 | ✅ 8개 테스트 (MockK) |
| `test/infrastructure/JwtTokenProviderTest.kt` | ✅ 완료 | ✅ 10개 테스트 |
| `test/architecture/ArchitectureTest.kt` | ✅ 완료 | ✅ 3개 테스트 (ArchUnit) |

---

## 2. 미완료 작업 ❌

### 2-1. 백엔드 — 미구현 기능

| 항목 | 우선순위 | 설명 |
|------|----------|------|
| Kafka Producer/Consumer | 🟡 중간 | 이벤트 기반 메시지 처리 파이프라인 |
| Redis 캐시 어댑터 | 🟡 중간 | 아티클 목록/상세 캐싱 |
| Admin API 컨트롤러 | 🟡 중간 | 수동 스크래핑, 통계 조회 |
| 통합 테스트 (Testcontainers) | 🟡 중간 | MySQL, Kafka 컨테이너 테스트 |
| `.env.example` 파일 | 🟢 낮음 | 환경 변수 예시 파일 |

### 2-3. 인프라 / DevOps

| 항목 | 우선순위 | 설명 |
|------|----------|------|
| Dockerfile (백엔드) | 🟡 중간 | Spring Boot 멀티 스테이지 빌드 |
| Dockerfile (프론트엔드) | 🟡 중간 | Next.js standalone 빌드 |
| GitHub Actions CI/CD | 🟡 중간 | 빌드 → 테스트 → 배포 파이프라인 |
| AWS 인프라 구성 | 🟢 낮음 | ECS, RDS, ElastiCache, S3, CloudFront |
| Prometheus + Grafana | 🟢 낮음 | 모니터링 대시보드 |

---

## 3. 규칙 준수 검증 결과

### 3-1. ✅ 준수한 규칙

| 규칙 | 검증 결과 | 근거 |
|------|-----------|------|
| **클린 아키텍처 4레이어** | ✅ 준수 | Domain → Application → Infrastructure → Presentation 분리 |
| **의존성 방향 (DIP)** | ✅ 준수 | Repository 인터페이스는 Domain에, 구현체는 Infrastructure에 위치 |
| **도메인 순수성** | ✅ 준수 | Domain 엔티티에 JPA 어노테이션 없음, 순수 Kotlin data class |
| **포트/어댑터 패턴** | ✅ 준수 | TelegramScraperPort, AiSummarizerPort → Adapter에서 구현 |
| **sealed class 예외** | ✅ 준수 | DomainException을 sealed class로 구현 |
| **표준 API 응답** | ✅ 준수 | ApiResponse<T> 래퍼로 모든 응답 통일 |
| **JPA Entity 변환** | ✅ 준수 | toDomain() / fromDomain() 변환 메서드 구현 |
| **네이밍 컨벤션** | ✅ 준수 | PascalCase 클래스, camelCase 변수, snake_case DB |
| **DB 마이그레이션** | ✅ 준수 | Flyway 사용, V1__init_schema.sql |
| **Swagger/OpenAPI** | ✅ 준수 | SpringDoc + @Operation 어노테이션 |
| **agents.md 동기화** | ✅ 준수 | backend/agents.md 코드와 동기화 완료 |
| **CORS 설정** | ✅ 준수 | localhost:3000 프론트엔드 허용 |

### 3-2. ⚠️ 부분 준수 / 개선 필요

| 규칙 | 현재 상태 | 개선 사항 |
|------|-----------|-----------|
| **Value Object 사용** | ⚠️ 미사용 | `backend.mdc`에서 ArticleId, ChannelId VO 권장 → 현재 Long 사용 |
| **UseCase 단일 책임** | ⚠️ 일부 | GetArticlesUseCase에 조회/검색/상세 3개 메서드 → 분리 권장 |
| **테스트 커버리지 80%** | ⚠️ 진행 중 | 44개 단위 테스트 작성 완료 (도메인+UseCase+JWT+아키텍처), 통합 테스트 미작성 |
| **Kafka 이벤트 드리븐** | ❌ 미구현 | project.mdc 이벤트 기반 아키텍처 규칙 → 현재 직접 호출 |

---

## 4. 다음 단계 권장 순서

```
✅ 1단계 (완료)
├── 프론트엔드 추가 패키지 설치
├── 뉴스 피드 메인 페이지 UI 구현
├── API 연동 레이어 설정
└── 뉴스 상세 / 카테고리 필터 / 검색 UI

✅ 2단계 (완료)
├── 관리자 대시보드 + 채널 관리 UI
├── JWT 인증 구현 (백엔드 + 프론트엔드)
├── 로그인 페이지 + 인증 보호
└── 단위 테스트 44개 작성 (Kotest + MockK + ArchUnit)

🔜 3단계 (다음)
├── Kafka 이벤트 기반 파이프라인
├── Redis 캐시 적용
├── Dockerfile + Docker Compose 통합
└── 통합 테스트 (Testcontainers)

📋 4단계 (예정)
├── CI/CD (GitHub Actions)
├── AWS 배포
├── 모니터링 (Prometheus + Grafana)
└── 트레이딩 기능 확장 준비
```

---

## 5. 기술 스택 요약

| 영역 | 기술 | 버전 | 상태 |
|------|------|------|------|
| 백엔드 | Spring Boot + Kotlin | 3.4.3 + 2.1.20 | ✅ 코드 완성 |
| 프론트엔드 | Next.js + React + TypeScript | 16.1.6 + 19.2.3 | ✅ UI 완성 (피드+상세+관리자) |
| DB | MySQL | 8.4 (Docker) | ✅ 스키마 작성 완료 |
| 캐시 | Redis | 7.4 (Docker) | ⚠️ docker-compose만 |
| 메시지큐 | Kafka | 3.9 (Docker) | ⚠️ docker-compose만 |
| AI 요약 | OpenAI GPT-4o-mini | API | ✅ 어댑터 완성 |
| 텔레그램 | Bot API | — | ✅ 어댑터 완성 |

---

## 6. 참고 — 프론트엔드 Next.js vs Node.js

현재 프론트엔드는 **Next.js** (Node.js 기반 프레임워크)로 초기화되었습니다.  
Next.js는 Node.js 런타임 위에서 동작하므로 **Node.js 프론트엔드 요구사항을 100% 충족**합니다.

- Next.js = Node.js + React + SSR/SSG + App Router
- 순수 Node.js Express 서버가 아닌, **풀스택 React 프레임워크**
- `project.mdc`, `frontend.mdc` 모두 Next.js 기반으로 설계됨
