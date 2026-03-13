# 🟡 Application Layer — agents.md

**레이어**: 애플리케이션 (유즈케이스)  
**의존성**: Domain 레이어만 의존 (Infrastructure, Presentation 의존 금지)  
**최종 업데이트**: 2026-03-13

---

## 설계 원칙

- 모든 UseCase는 `@Service` + `@Transactional`
- UseCase 메서드명 = 비즈니스 행위 (ex: `getAllChannels`, `processMessage`)
- 외부 시스템 호출은 **Port 인터페이스**로 추상화
- DTO는 각 기능 폴더의 `dto/` 하위에 정의
- Command DTO (입력), Response DTO (출력) 분리

---

## article/ — 아티클 유즈케이스

### usecase/GetArticlesUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 발행된 뉴스 조회/검색 |
| **의존성** | `ArticleRepository` (도메인 포트) |
| **어노테이션** | `@Service`, `@Transactional(readOnly = true)` |

| 메서드 | 입력 | 출력 | 설명 |
|--------|------|------|------|
| `getPublishedArticles(page, size)` | 페이지 번호, 크기 | `ArticleListResponse` | 최신 발행순 목록 |
| `searchArticles(query)` | `ArticleSearchQuery` | `ArticleListResponse` | 키워드/카테고리/채널별 검색 |
| `getArticleById(id)` | `Long` | `ArticleResponse` | 상세 조회 (없으면 `ArticleNotFound`) |

### usecase/ProcessArticleUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 미처리 메시지 → AI 요약 → 아티클 생성 → 발행 |
| **의존성** | `RawMessageRepository`, `ArticleRepository`, `AiSummarizerPort` |
| **어노테이션** | `@Service`, `@Transactional` |
| **비동기** | `suspend fun` (코루틴) |

| 메서드 | 입력 | 출력 | 설명 |
|--------|------|------|------|
| `processUnprocessedMessages(batchSize)` | 배치 크기 (기본 10) | `Unit` | 미처리 메시지 일괄 처리 |
| `processMessage(message)` | `RawMessage` | `Unit` | 단일 메시지 AI 요약 처리 |

**처리 파이프라인:**
```
1. 중복 체크 (existsByRawMessageId)
2. 요약 가능 여부 확인 (isSummarizable)
3. AI 요약 요청 (AiSummarizerPort.summarize)
4. 초안 아티클 생성 (Article.createDraft)
5. 요약 결과 적용 (applySummary)
6. 자동 발행 (publish)
7. 원본 메시지 처리 완료 표시 (markProcessed)
```

### dto/ArticleDtos.kt ✅

| DTO | 용도 | 핵심 필드 |
|-----|------|-----------|
| `ArticleResponse` | 단건 응답 | id, title, summary, keywords, category, importanceScore, sentiment, publishedAt |
| `ArticleListResponse` | 목록 응답 | articles[], totalElements, totalPages, currentPage, size |
| `ArticleSearchQuery` | 검색 요청 | keyword?, category?, channelId?, page, size |

---

## channel/ — 채널 유즈케이스

### usecase/ManageChannelUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 텔레그램 채널 CRUD |
| **의존성** | `ChannelRepository` (도메인 포트) |
| **어노테이션** | `@Service`, `@Transactional` |
| **테스트** | `test/application/ManageChannelUseCaseTest.kt` — 8개 (MockK) |

| 메서드 | 입력 | 출력 | 비즈니스 규칙 |
|--------|------|------|-------------|
| `getAllChannels()` | — | `List<ChannelResponse>` | 전체 채널 목록 |
| `getChannelById(id)` | `Long` | `ChannelResponse` | 없으면 `ChannelNotFound` |
| `createChannel(command)` | `CreateChannelCommand` | `ChannelResponse` | URL 파싱 + 중복 확인 (`ChannelAlreadyExists`) |
| `updateChannel(id, command)` | id + `UpdateChannelCommand` | `ChannelResponse` | null 필드는 기존 값 유지 |
| `activateChannel(id)` | `Long` | `ChannelResponse` | INACTIVE → ACTIVE |
| `deactivateChannel(id)` | `Long` | `ChannelResponse` | ACTIVE → INACTIVE |
| `deleteChannel(id)` | `Long` | `Unit` | 없으면 `ChannelNotFound` |

### dto/ChannelDtos.kt ✅

| DTO | 용도 | 핵심 필드 |
|-----|------|-----------|
| `ChannelResponse` | 응답 | id, telegramId, name, username, status, scrapeIntervalSeconds, lastScrapedAt |
| `CreateChannelCommand` | 등록 요청 | name, telegramUrl, description?, scrapeIntervalSeconds(기본 300) |
| `UpdateChannelCommand` | 수정 요청 | name?, description?, scrapeIntervalSeconds? (모두 선택) |

---

## scraper/ — 스크래핑 유즈케이스

### usecase/ScrapeChannelsUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 활성 채널 대상 텔레그램 메시지 수집 |
| **의존성** | `ChannelRepository`, `RawMessageRepository`, `TelegramScraperPort` |
| **비동기** | `suspend fun` (코루틴) |

| 메서드 | 설명 |
|--------|------|
| `scrapeAllActiveChannels()` | 스크래핑 필요 채널 전체 순회 |
| `scrapeChannel(channel)` | 단일 채널 수집 → 중복 제거 → 저장 → markScraped |

### port/TelegramScraperPort.kt ✅ (인터페이스)

| 메서드 | 설명 | 구현체 |
|--------|------|--------|
| `scrapeChannel(username, channelId, afterMessageId?)` | 채널 메시지 수집 | `TelegramBotAdapter` |
| `isConnected()` | Bot API 연결 상태 확인 | `TelegramBotAdapter` |

### port/AiSummarizerPort.kt ✅ (인터페이스)

| 메서드 | 설명 | 구현체 |
|--------|------|--------|
| `summarize(content)` | 텍스트 → `SummarizationResult` | `OpenAiSummarizerAdapter` |
| `isAvailable()` | AI 서비스 상태 확인 | `OpenAiSummarizerAdapter` |

**SummarizationResult VO:**
| 필드 | 타입 | 설명 |
|------|------|------|
| `title` | `String` | 요약 제목 |
| `summary` | `String` | 3~5문장 요약 |
| `keywords` | `List<String>` | 핵심 키워드 |
| `category` | `ArticleCategory` | AI 분류 카테고리 |
| `importanceScore` | `Double` | 중요도 (0.0~1.0) |
| `sentiment` | `Sentiment` | 감성 (긍정/중립/부정) |
