# 🟢 Infrastructure Layer — agents.md

**레이어**: 인프라스트럭처 (외부 시스템 연결)  
**의존성**: Domain, Application 레이어 의존  
**최종 업데이트**: 2026-04-14 (Phase 4.5 예정 — AI 콘텐츠 생성 어댑터 + persistence 추가)

---

## 설계 원칙

- Application 레이어의 **Port 인터페이스를 구현**하는 어댑터
- JPA Entity ↔ Domain Entity 변환은 `toDomain()` / `fromDomain()` 메서드
- 외부 API 호출은 **WebClient** (비동기) 또는 **RestTemplate** 사용
- 설정은 `@ConfigurationProperties`로 타입 세이프하게 관리

---

## persistence/ — JPA 영속성 어댑터

### persistence/article/ ✅

| 파일 | 역할 |
|------|------|
| `ArticleEntity.kt` | JPA `@Entity` (DB 테이블 매핑) |
| `ArticleJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `ArticleRepositoryImpl.kt` | `ArticleRepository` 포트 구현체 |

**ArticleEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `rawMessageId` | `raw_message_id` | `BIGINT` |
| `channelId` | `channel_id` | `BIGINT` |
| `title` | `title` | `VARCHAR(500)` |
| `summary` | `summary` | `TEXT` |
| `originalContent` | `original_content` | `TEXT` |
| `keywords` | `keywords` | `JSON` (쉼표 구분 문자열) |
| `category` | `category` | `VARCHAR(50)` ENUM |
| `importanceScore` | `importance_score` | `DOUBLE` |
| `sentiment` | `sentiment` | `VARCHAR(20)` ENUM |
| `status` | `status` | `VARCHAR(20)` ENUM |
| `publishedAt` | `published_at` | `TIMESTAMP` |

**변환 메서드:** `toDomain(): Article`, `companion object.fromDomain(article): ArticleEntity`

### persistence/channel/ ✅

| 파일 | 역할 |
|------|------|
| `ChannelEntity.kt` | JPA `@Entity` |
| `ChannelJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `ChannelRepositoryImpl.kt` | `ChannelRepository` 포트 구현체 |

**ChannelEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `telegramId` | `telegram_id` | `VARCHAR(100)` UNIQUE |
| `name` | `name` | `VARCHAR(200)` |
| `username` | `username` | `VARCHAR(100)` |
| `description` | `description` | `TEXT` |
| `status` | `status` | `VARCHAR(20)` ENUM |
| `scrapeIntervalSeconds` | `scrape_interval_seconds` | `INT` (기본 300) |
| `lastScrapedAt` | `last_scraped_at` | `TIMESTAMP` |

### persistence/message/ ✅

| 파일 | 역할 |
|------|------|
| `RawMessageEntity.kt` | JPA `@Entity` |
| `RawMessageJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `RawMessageRepositoryImpl.kt` | `RawMessageRepository` 포트 구현체 |

**RawMessageEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `channelId` | `channel_id` | `BIGINT` FK |
| `telegramMessageId` | `telegram_message_id` | `BIGINT` |
| `content` | `content` | `LONGTEXT` |
| `mediaUrl` | `media_url` | `VARCHAR(500)` |
| `sentAt` | `sent_at` | `TIMESTAMP` |
| `processed` | `processed` | `BOOLEAN` (기본 false) |

**유니크 제약:** `(channel_id, telegram_message_id)` — 중복 메시지 방지

### persistence/classification/ ✅

| 파일 | 역할 |
|------|------|
| `CategoryRuleEntity.kt` | JPA `@Entity` (category_rules 테이블) |
| `CategoryRuleJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `CategoryRuleRepositoryImpl.kt` | `CategoryRuleRepository` 포트 구현체 |
| `ArticleThemeEntity.kt` | JPA `@Entity` (article_themes 테이블) |
| `ArticleThemeJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `ArticleThemeRepositoryImpl.kt` | `ArticleThemeRepository` 포트 구현체 |

**CategoryRuleEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `name` | `name` | `VARCHAR(200)` UNIQUE |
| `description` | `description` | `TEXT` |
| `ruleType` | `rule_type` | `VARCHAR(50)` ENUM |
| `themeId` | `theme_id` | `BIGINT` FK |
| `priority` | `priority` | `INT` (기본 100) |
| `isActive` | `is_active` | `BOOLEAN` (기본 true) |
| `config` | `config` | `JSON` (ObjectMapper 직렬화) |
| `matchCount` | `match_count` | `BIGINT` (기본 0) |

**ArticleThemeEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `articleId` | `article_id` | `BIGINT` FK |
| `themeId` | `theme_id` | `BIGINT` FK |
| `taggedBy` | `tagged_by` | `VARCHAR(20)` ENUM |
| `confidence` | `confidence` | `DOUBLE` |
| `ruleId` | `rule_id` | `BIGINT` FK (nullable) |

**RuleConfig JSON 변환:** `ObjectMapper`로 sealed class `RuleConfig` ↔ JSON 직렬화/역직렬화

---

## telegram/ — 텔레그램 Bot API 어댑터

### TelegramBotAdapter.kt ✅

| 항목 | 설명 |
|------|------|
| **구현 포트** | `TelegramScraperPort` |
| **외부 API** | Telegram Bot API (`https://api.telegram.org/bot{token}/...`) |
| **HTTP 클라이언트** | `RestTemplate` |
| **인증** | `TELEGRAM_BOT_TOKEN` 환경변수 |

| 메서드 | API 호출 | 설명 |
|--------|---------|------|
| `scrapeChannel(...)` | `getUpdates` / `getHistory` | 채널 메시지 수집 |
| `isConnected()` | `getMe` | 봇 연결 확인 |

### TelegramConfig.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | `RestTemplate` Bean + 텔레그램 설정 프로퍼티 |
| **설정** | `telegram.bot-token` |

---

## ai/ollama/ — 로컬 무료 LLM 어댑터 ✅ (Primary, Phase 4.10)

### OllamaChatClient.kt ✅
- 공통 Ollama Chat HTTP 클라이언트
- `POST {baseUrl}/api/chat` (`format=json`, `keep_alive=30m`)
- `chat(systemPrompt, userContent, jsonMode, maxTokens, temperature)` → 응답 문자열 (null=실패)
- 환경변수: `OLLAMA_BASE_URL`, `OLLAMA_CHAT_MODEL`, `OLLAMA_CHAT_ENABLED`

### OllamaSummarizerAdapter.kt ✅ (@Primary `AiSummarizerPort`)
- content_type별 프롬프트 분기 (`PromptTemplateLoader.load(SUMMARIZE_NEWS/DISCLOSURE/RESEARCH)`)
- 입력 최대 3,000자, 출력 600 토큰, JSON 모드 (macOS 네이티브 Ollama 기준)
- 실패 시 원문 일부 + 기본 카테고리 fallback

### OllamaContentRefinerAdapter.kt ✅ (@Primary `ContentRefinerPort`)
- Prompt Layer 1 — 기사 N개 → 핵심 인사이트 JSON
- `REFINE_COMMON` 프롬프트 사용, 1,200 토큰 응답

### OllamaContentGeneratorAdapter.kt ✅ (@Primary `ContentGeneratorPort`)
- Prompt Layer 2 — RefinedContext → TWITTER/BLOG/NEWSLETTER/REPORT 포맷별 콘텐츠 생성
- 트위터 280자 검증, 블로그 word_count 검증 유지

### OllamaWarmupRunner.kt ✅
- `ApplicationReadyEvent` → 짧은 호출로 모델 메모리 적재
- `keep_alive=30m` 으로 30분 동안 상주
- 실측 워밍업 시간: macOS 네이티브 0.8s / Docker CPU 100~350s

> 🚀 **운영 권장 = macOS 네이티브 Ollama (현재 적용 중)**: `brew install ollama && brew services start ollama && ollama pull qwen2.5:3b bge-m3` — Metal GPU 가속으로 단건 26~36s (Docker CPU 대비 ~10배).
> 🐳 Docker CPU 전용 환경에서는 `OLLAMA_CHAT_MODEL=gemma3:1b`로 다운그레이드 권장 (단건 100~350s).

---

## ai/ — OpenAI AI 요약 어댑터 (유료, qualifier 분리 — Fallback 전용)

### OpenAiSummarizerAdapter.kt ✅

| 항목 | 설명 |
|------|------|
| **구현 포트** | `AiSummarizerPort` |
| **외부 API** | OpenAI Chat Completions (`https://api.openai.com/v1/chat/completions`) |
| **HTTP 클라이언트** | `WebClient` (비동기) |
| **모델** | `gpt-4o-mini` (환경변수로 변경 가능) |
| **인증** | `OPENAI_API_KEY` 환경변수 |

| 메서드 | 설명 |
|--------|------|
| `summarize(content)` | 프롬프트 + content → GPT 호출 → JSON 파싱 → `SummarizationResult` |
| `isAvailable()` | API 키 설정 여부 확인 |

**AI 프롬프트 구조:**
```
1. System: "금융 뉴스 요약 전문가" 역할 부여
2. User: 원본 메시지 제공
3. 응답 형식: JSON (title, summary, keywords, category, importanceScore, sentiment)
```

---

## scheduler/ — 스케줄러

### ScrapingScheduler.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 주기적 텔레그램 스크래핑 + RSS 수집 + AI 처리 실행 |
| **의존성** | `ScrapeChannelsUseCase`, `ProcessArticleUseCase`, `RssCollectionJobService` |
| **어노테이션** | `@Component`, `@Scheduled` |

| 스케줄 메서드 | 주기 | 환경변수 | 실행 내용 |
|--------------|------|---------|----------|
| `scheduleScraping()` | 5분 | `scraping.interval-ms` | 텔레그램 활성 채널 스크래핑 |
| `scheduleRssCollection()` | 10분 | `rss.collection.interval-ms` | RSS 활성 소스 피드 수집 |
| `scheduleProcessing()` | 2분 | `processing.interval-ms` | 미처리 메시지 AI 요약 |

---

## security/ — JWT 인증 인프라

### JwtProperties.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | JWT 설정 프로퍼티 |
| **어노테이션** | `@ConfigurationProperties(prefix = "telenews.jwt")` |

| 프로퍼티 | 기본값 | 환경변수 |
|----------|--------|----------|
| `secret` | 개발용 기본 키 | `JWT_SECRET` |
| `accessTokenExpiryMs` | 900,000 (15분) | `JWT_ACCESS_TOKEN_EXPIRY_MS` |
| `refreshTokenExpiryMs` | 604,800,000 (7일) | `JWT_REFRESH_TOKEN_EXPIRY_MS` |

### JwtTokenProvider.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | JWT 토큰 생성, 검증, Claims 추출 |
| **알고리즘** | HMAC-SHA256 |
| **테스트** | `test/infrastructure/JwtTokenProviderTest.kt` — 10개 |

| 메서드 | 설명 |
|--------|------|
| `generateAccessToken(username, role)` | Access Token 생성 (type=access) |
| `generateRefreshToken(username)` | Refresh Token 생성 (type=refresh) |
| `getClaims(token)` | Claims 추출 (만료/유효하지 않으면 null) |
| `getUsername(token)` | subject에서 사용자명 추출 |
| `getRole(token)` | role claim 추출 |
| `isValid(token)` | 토큰 유효성 검증 |
| `getTokenType(token)` | access / refresh 구분 |

### JwtAuthenticationFilter.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | HTTP 요청에서 JWT 토큰 추출 → SecurityContext 인증 설정 |
| **상속** | `OncePerRequestFilter` |
| **동작** | `Authorization: Bearer {token}` 헤더 파싱 → access 토큰만 인증 처리 |

### AdminProperties.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | MVP 관리자 인증 정보 (Phase 2에서 DB User 전환 예정) |
| **프로퍼티** | `username` (기본: admin), `password` (기본: admin1234!) |
| **환경변수** | `ADMIN_USERNAME`, `ADMIN_PASSWORD` |

---

### persistence/agent/ ✅ (Phase 4)

| 파일 | 역할 |
|------|------|
| `AgentSignalEntity.kt` | JPA `@Entity` (agent_signals 테이블) |
| `AgentSignalJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `AgentSignalRepositoryImpl.kt` | `AgentSignalRepository` 포트 구현체 |
| `SignalFactorEntity.kt` | JPA `@Entity` (agent_signal_factors 테이블) |
| `SignalFactorJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `SignalFactorRepositoryImpl.kt` | `SignalFactorRepository` 포트 구현체 |
| `SignalAccuracyCheckEntity.kt` | JPA `@Entity` (signal_accuracy_checks 테이블) |
| `SignalAccuracyCheckJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `SignalAccuracyCheckRepositoryImpl.kt` | `SignalAccuracyCheckRepository` 포트 구현체 |
| `TechnicalIndicatorEntity.kt` | JPA `@Entity` (technical_indicators 테이블) |
| `TechnicalIndicatorJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `TechnicalIndicatorRepositoryImpl.kt` | `TechnicalIndicatorRepository` 포트 구현체 |

**AgentSignalEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `stockCode` | `stock_code` | `VARCHAR(20)` |
| `agentType` | `agent_type` | `VARCHAR(30)` ENUM |
| `signalType` | `signal_type` | `VARCHAR(30)` ENUM |
| `score` | `score` | `DOUBLE` |
| `confidence` | `confidence` | `DOUBLE` |
| `rationale` | `rationale` | `TEXT` |
| `sessionId` | `session_id` | `VARCHAR(50)` |
| `userId` | `user_id` | `BIGINT` FK nullable |
| `dataWindowStart` | `data_window_start` | `DATE` |
| `dataWindowEnd` | `data_window_end` | `DATE` |
| `isAccuracyChecked` | `is_accuracy_checked` | `BOOLEAN` |
| `generatedAt` | `generated_at` | `TIMESTAMP` |
| `expiresAt` | `expires_at` | `TIMESTAMP` |

**SignalFactorEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `signalId` | `signal_id` | `BIGINT` FK |
| `factorType` | `factor_type` | `VARCHAR(30)` ENUM |
| `factorName` | `factor_name` | `VARCHAR(100)` |
| `factorValue` | `factor_value` | `VARCHAR(200)` |
| `factorScore` | `factor_score` | `DOUBLE` |
| `weight` | `weight` | `DOUBLE` |
| `description` | `description` | `TEXT` |
| `relatedIndicator` | `related_indicator` | `VARCHAR(50)` |

### persistence/user/ ✅ (Phase 4)

| 파일 | 역할 |
|------|------|
| `UserEntity.kt` | JPA `@Entity` (users 테이블) |
| `UserJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `UserRepositoryImpl.kt` | `UserRepository` 포트 구현체 |
| `UserPortfolioEntity.kt` | JPA `@Entity` (user_portfolios 테이블) |
| `UserPortfolioJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `UserDecisionEntity.kt` | JPA `@Entity` (user_decisions 테이블) |
| `UserDecisionJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `UserWatchlistEntity.kt` | JPA `@Entity` (user_watchlists 테이블) |
| `UserWatchlistJpaRepository.kt` | Spring Data JPA 인터페이스 |

**UserEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `email` | `email` | `VARCHAR(255)` UNIQUE |
| `username` | `username` | `VARCHAR(100)` UNIQUE |
| `passwordHash` | `password_hash` | `VARCHAR(255)` |
| `role` | `role` | `VARCHAR(20)` ENUM |
| `isActive` | `is_active` | `BOOLEAN` |

---

## ai/content/ — AI 콘텐츠 생성 어댑터 📋 (Phase 4.5 예정)

### OpenAiContentRefinerAdapter.kt 📋

| 항목 | 설명 |
|------|------|
| **역할** | `ContentRefinerPort` 구현 — Prompt Layer 1 실행 |
| **의존성** | OpenAI API (`gpt-4o-mini`), `ContentRefinerPort` |
| **어노테이션** | `@Component` |
| **Timeout** | 30초 |
| **Retry** | 최대 2회 |
| **max_tokens** | 800 |

**Fallback 처리:**
- JSON 파싱 실패 → 재시도 1회, 이후 `coreMessage`에 첫 소스 제목 사용
- `keyPoints` 누락 → 빈 리스트 주입
- `overallImportance` 0.3 하한 보정

### OpenAiContentGeneratorAdapter.kt 📋

| 항목 | 설명 |
|------|------|
| **역할** | `ContentGeneratorPort` 구현 — Prompt Layer 2 실행 (TWITTER/BLOG 분기) |
| **의존성** | OpenAI API (`gpt-4o-mini`), `ContentGeneratorPort` |
| **어노테이션** | `@Component` |
| **Timeout** | 45초 |
| **Retry** | 최대 2회 |
| **max_tokens** | 1,500 |

**OutputFormat별 분기:**
| OutputFormat | 프롬프트 특성 | contentMeta 구조 |
|---|---|---|
| TWITTER | 스레드 형식, 280자 제한, JSON 배열 | `tweet_count`, `tweets[]`, `hashtags[]`, `estimated_engagement` |
| BLOG | 마크다운 SEO 최적화, 700~1500자 | `title`, `meta_description`, `seo_keywords[]`, `word_count`, `reading_time_min` |

**Fallback 처리:**
- JSON 파싱 실패 → `contentBody`에 원시 텍스트 저장, `contentMeta = null`
- 트위터 280자 초과 → `contentMeta.warnings`에 해당 인덱스 기록 (자동 절단 금지)

## persistence/content/ — 콘텐츠 생성 영속성 어댑터 📋 (Phase 4.5 예정)

### persistence/content/ 📋

| 파일 | 역할 |
|------|------|
| `ContentGenerationJobEntity.kt` | JPA `@Entity` (content_generation_jobs 테이블) |
| `ContentGenerationJobJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `ContentGenerationJobRepositoryImpl.kt` | `ContentGenerationJobRepository` 포트 구현체 |
| `ContentJobSourceEntity.kt` | JPA `@Entity` (content_job_sources 테이블) |
| `ContentJobSourceJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `ContentJobSourceRepositoryImpl.kt` | `ContentJobSourceRepository` 포트 구현체 |
| `GeneratedContentEntity.kt` | JPA `@Entity` (generated_contents 테이블) |
| `GeneratedContentJpaRepository.kt` | Spring Data JPA 인터페이스 |
| `GeneratedContentRepositoryImpl.kt` | `GeneratedContentRepository` 포트 구현체 |

**ContentGenerationJobEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `title` | `title` | `VARCHAR(200)` |
| `outputFormat` | `output_format` | `VARCHAR(30)` ENUM |
| `selectionMode` | `selection_mode` | `VARCHAR(30)` ENUM |
| `filterContentType` | `filter_content_type` | `VARCHAR(20)` NULL |
| `filterCategory` | `filter_category` | `VARCHAR(30)` NULL |
| `filterMinScore` | `filter_min_score` | `DECIMAL(3,2)` |
| `filterHoursAgo` | `filter_hours_ago` | `INT` |
| `filterN` | `filter_n` | `INT` |
| `status` | `status` | `VARCHAR(20)` ENUM |
| `refinedContext` | `refined_context` | `JSON` NULL |
| `errorMessage` | `error_message` | `TEXT` NULL |
| `retryCount` | `retry_count` | `INT` DEFAULT 0 |
| `createdBy` | `created_by` | `BIGINT` FK → users.id |
| `deletedAt` | `deleted_at` | `DATETIME` NULL |

**GeneratedContentEntity 매핑:**
| 필드 | DB 컬럼 | 타입 |
|------|---------|------|
| `id` | `id` | `BIGINT` AUTO_INCREMENT |
| `jobId` | `job_id` | `BIGINT` FK → content_generation_jobs.id CASCADE |
| `outputFormat` | `output_format` | `VARCHAR(30)` ENUM |
| `contentBody` | `content_body` | `LONGTEXT` |
| `contentMeta` | `content_meta` | `JSON` NULL |
| `qualityScore` | `quality_score` | `DECIMAL(3,2)` NULL |
| `status` | `status` | `VARCHAR(20)` ENUM DEFAULT 'DRAFT' |
| `approvedBy` | `approved_by` | `BIGINT` FK → users.id NULL |
| `approvedAt` | `approved_at` | `DATETIME` NULL |
| `rejectionReason` | `rejection_reason` | `TEXT` NULL |
| `editedBody` | `edited_body` | `LONGTEXT` NULL |
| `isEdited` | `is_edited` | `BOOLEAN` DEFAULT FALSE |
| `deletedAt` | `deleted_at` | `DATETIME` NULL |

---

## kafka/ — 메시지 큐 (📋 예정)

| 폴더 | 상태 | 설명 |
|------|------|------|
| `producer/` | 📋 예정 | 스크래핑 결과 → `raw-messages` 토픽 발행 |
| `consumer/` | 📋 예정 | `raw-messages` → AI 요약 처리 |

## cache/ — Redis 캐시 (📋 예정)

| 항목 | 상태 | 설명 |
|------|------|------|
| 아티클 목록 캐시 | 📋 예정 | TTL 120초 |
| 아티클 상세 캐시 | 📋 예정 | TTL 300초 |
