# 🖥️ BACKEND AGENTS.MD — 백엔드 인덱스

**프로젝트**: TeleNews Backend  
**기술 스택**: Spring Boot 3.4.3 + Kotlin 2.1.20 + Java 21  
**최초 작성**: 2026-03-13  
**최종 업데이트**: 2026-03-13 (Phase 2 완료)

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
│   ├── channel/                        ✅ Channel, ChannelStatus, ChannelRepository
│   ├── message/                        ✅ RawMessage, RawMessageRepository
│   └── common/                         ✅ DomainException (sealed class)
├── application/                        🟡 UseCase + Port
│   ├── article/usecase/                ✅ GetArticlesUseCase, ProcessArticleUseCase
│   ├── channel/usecase/                ✅ ManageChannelUseCase
│   └── scraper/                        ✅ ScrapeChannelsUseCase, Port 인터페이스
├── infrastructure/                     🟢 외부 시스템 연결
│   ├── persistence/                    ✅ JPA Entity + Repository 구현체
│   ├── telegram/                       ✅ Bot API 어댑터
│   ├── ai/                             ✅ OpenAI GPT-4o-mini 어댑터
│   ├── scheduler/                      ✅ 스크래핑 + AI 처리 스케줄러
│   ├── security/                       ✅ JWT (Properties, Provider, Filter, Admin)
│   ├── kafka/                          📋 예정 (producer/ + consumer/)
│   └── cache/                          📋 예정 (Redis)
└── presentation/                       🔵 REST API + 설정
    ├── rest/article/                   ✅ ArticleController
    ├── rest/channel/                   ✅ ChannelController
    ├── rest/auth/                      ✅ AuthController (로그인/토큰갱신)
    ├── rest/admin/                     📋 예정
    ├── config/                         ✅ SecurityConfig, OpenApiConfig, WebConfig
    └── common/                         ✅ ApiResponse, GlobalExceptionHandler
```

---

## API 엔드포인트 요약

| Method | Path | 인증 | 설명 | 상세 |
|--------|------|------|------|------|
| GET | `/api/v1/articles` | 공개 | 뉴스 목록 (페이지네이션) | `presentation/agents.md` |
| GET | `/api/v1/articles/search` | 공개 | 뉴스 검색 | `presentation/agents.md` |
| GET | `/api/v1/articles/{id}` | 공개 | 뉴스 상세 | `presentation/agents.md` |
| POST | `/api/v1/auth/login` | 공개 | 관리자 로그인 | `presentation/agents.md` |
| POST | `/api/v1/auth/refresh` | 공개 | 토큰 갱신 | `presentation/agents.md` |
| GET | `/api/v1/channels` | 공개 | 채널 목록 | `presentation/agents.md` |
| GET | `/api/v1/channels/{id}` | 공개 | 채널 상세 | `presentation/agents.md` |
| POST | `/api/v1/channels` | ADMIN | 채널 등록 | `presentation/agents.md` |
| PUT | `/api/v1/channels/{id}` | ADMIN | 채널 수정 | `presentation/agents.md` |
| PATCH | `/api/v1/channels/{id}/activate` | ADMIN | 채널 활성화 | `presentation/agents.md` |
| PATCH | `/api/v1/channels/{id}/deactivate` | ADMIN | 채널 비활성화 | `presentation/agents.md` |
| DELETE | `/api/v1/channels/{id}` | ADMIN | 채널 삭제 | `presentation/agents.md` |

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
- [x] 도메인 엔티티 3개 (Article, Channel, RawMessage) — 순수 Kotlin
- [x] Repository 포트 3개 + JPA 구현체 3개
- [x] UseCase 4개 (조회, 등록관리, 스크래핑, AI 처리)
- [x] REST API Controller 3개 (Article, Channel, Auth)
- [x] JWT 인증 시스템 (생성/검증/필터/Spring Security)
- [x] 텔레그램 Bot API 어댑터 + OpenAI GPT-4o-mini 어댑터
- [x] 스케줄러 (5분 스크래핑 + 2분 AI 처리)
- [x] 단위 테스트 44개 전체 통과

### 예정 📋
- [ ] Kafka Producer/Consumer
- [ ] Redis 캐시 어댑터
- [ ] Admin API (수동 스크래핑, 통계)
- [ ] 통합 테스트 (Testcontainers)
- [ ] Dockerfile

---

## 코드-문서 동기화 규칙

1. **새 파일 추가** → 해당 레이어의 `agents.md` 업데이트
2. **API 변경** → `presentation/agents.md` + 이 인덱스의 API 테이블 업데이트
3. **테스트 추가** → `test/agents.md` + 이 인덱스의 테스트 현황 업데이트
4. **규칙**: 각 레이어 `agents.md`는 자기 범위만 관리
