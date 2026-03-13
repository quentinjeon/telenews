# 🖥️ BACKEND AGENTS.MD — 백엔드 인덱스

**프로젝트**: TeleNews Backend  
**기술 스택**: Spring Boot 3.4.3 + Kotlin 2.1.20 + Java 21  
**최초 작성**: 2026-03-13  
**최종 업데이트**: 2026-03-13 (Phase 2.5 — RSS + 큐레이션 완료)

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
│   ├── message/                        ✅ RawMessage, RawMessageRepository
│   └── common/                         ✅ DomainException (sealed class)
├── application/                        🟡 UseCase + Port
│   ├── article/usecase/                ✅ GetArticlesUseCase, ProcessArticleUseCase, CurateArticleUseCase
│   ├── channel/usecase/                ✅ ManageChannelUseCase (+ RSS 소스 등록/검증)
│   ├── theme/usecase/                  ✅ ManageThemeUseCase (테마 CRUD + 소스-테마 매핑)
│   └── scraper/                        ✅ ScrapeChannelsUseCase, CollectRssFeedsUseCase, Port 인터페이스
├── infrastructure/                     🟢 외부 시스템 연결
│   ├── persistence/                    ✅ JPA Entity + Repository 구현체 (article, channel, theme, message)
│   ├── telegram/                       ✅ Bot API 어댑터
│   ├── ai/                             ✅ OpenAI GPT-4o-mini 어댑터
│   ├── scheduler/                      ✅ 스크래핑(5분) + RSS수집(10분) + AI처리(2분) 스케줄러
│   ├── security/                       ✅ JWT (Properties, Provider, Filter, Admin)
│   ├── kafka/                          📋 예정 (producer/ + consumer/)
│   └── cache/                          📋 예정 (Redis)
└── presentation/                       🔵 REST API + 설정
    ├── rest/article/                   ✅ ArticleController (공개)
    ├── rest/channel/                   ✅ ChannelController (소스 등록/조회 + RSS 검증)
    ├── rest/auth/                      ✅ AuthController (로그인/토큰갱신)
    ├── rest/admin/                     ✅ AdminArticleController, AdminRssController, AdminSourceController, AdminThemeController
    ├── config/                         ✅ SecurityConfig, OpenApiConfig, WebConfig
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
| POST | `/api/v1/admin/rss/collect` | 수동 RSS 수집 트리거 |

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
- [x] Flyway 마이그레이션 V1~V4 (스키마 + 시드 데이터)
- [x] RSS 소스 20개 시드 (한국 12 + 해외 8), 테마 12개 시드
- [x] 단위 테스트 44개 전체 통과

### 예정 📋
- [ ] 자동 발행 규칙 엔진
- [ ] 열람 히스토리 + 조회수
- [ ] 테마별 뉴스피드 필터링
- [ ] Kafka Producer/Consumer
- [ ] Redis 캐시 어댑터
- [ ] 통합 테스트 (Testcontainers)
- [ ] Dockerfile

---

## 코드-문서 동기화 규칙

1. **새 파일 추가** → 해당 레이어의 `agents.md` 업데이트
2. **API 변경** → `presentation/agents.md` + 이 인덱스의 API 테이블 업데이트
3. **테스트 추가** → `test/agents.md` + 이 인덱스의 테스트 현황 업데이트
4. **규칙**: 각 레이어 `agents.md`는 자기 범위만 관리
