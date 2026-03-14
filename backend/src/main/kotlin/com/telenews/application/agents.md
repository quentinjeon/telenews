# 🟡 Application Layer — agents.md

**레이어**: 애플리케이션 (유즈케이스)  
**의존성**: Domain 레이어만 의존 (Infrastructure, Presentation 의존 금지)  
**최종 업데이트**: 2026-03-14 (Phase 2.8 — RSS 수집 안정화 + forceCollect + XML sanitize)

---

## 설계 원칙

- 모든 UseCase는 `@Service` + `@Transactional`
- UseCase 메서드명 = 비즈니스 행위 (ex: `getAllChannels`, `processMessage`)
- 외부 시스템 호출은 **Port 인터페이스**로 추상화
- DTO는 각 기능 폴더의 `dto/` 하위에 정의
- Command DTO (입력), Response DTO (출력) 분리

---

## article/ — 아티클 유즈케이스

### usecase/CurateArticleUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 관리자 큐레이션 워크플로우 (검토/발행/반려/보류/편집) |
| **의존성** | `ArticleRepository`, `ChannelRepository` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `getCurationQueue(page, size)` | 큐레이션 대기 아티클 목록 (SUMMARIZED, REVIEW_PENDING, IN_REVIEW, ON_HOLD) |
| `getByStatus(status, page, size)` | 특정 상태 아티클 목록 |
| `getCurationStats()` | 상태별 카운트 통계 |
| `startReview(id, reviewer)` | 검토 시작 → IN_REVIEW |
| `publish(id)` | 발행 → PUBLISHED |
| `batchPublish(ids)` | 일괄 발행 |
| `reject(id, reason, reviewer)` | 반려 → REJECTED |
| `putOnHold(id, note)` | 보류 → ON_HOLD |
| `editArticle(id, title, summary, category)` | 아티클 편집 |
| `updateEditorNote(id, note)` | 편집자 노트 수정 |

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

### usecase/CollectRssFeedsUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | RSS 피드 자동/수동 수집 — RSS 2.0 + Atom 지원 + **기사 본문 스크래핑** |
| **의존성** | `ChannelRepository`, `ArticleRepository`, **JSoup** |
| **HTTP** | `HttpClient` (JDK 11+ RSS), **JSoup** (기사 페이지 본문 추출) |

| 메서드 | 설명 |
|--------|------|
| `collectFromAllActiveSourcesWithProgress(forceCollect, onProgress)` | 모든 활성 RSS 소스에서 수집 → `CollectionResult` (forceCollect=true: needsScraping 바이패스) |
| `collectFromSource(source)` | 단일 소스 수집 → `SourceCollectionResult` |
| `extractArticleContent(url)` | 기사 URL에서 본문 텍스트 추출 (JSoup) |
| `classifyArticleByRules(article)` | 수집된 기사에 분류 규칙 적용 + Article.category 자동 설정 |
| `sanitizeRssXml(xml)` | RSS XML 전처리 — HTML 블록 태그 60종+ 제거, & 이스케이프 |

**기사 본문 추출 전략:**
1. RSS `description`이 200자 미만이면 → 기사 URL 방문
2. `<article>`, `[itemprop=articleBody]`, 본문 CSS 클래스 순으로 본문 추출
3. 최후 수단: 가장 긴 `<p>` 집합 (100자 이상)
4. 추출 실패 시 RSS `description` 원본 사용

**sanitizeRssXml() 처리:**
- `<script>`, `<style>`, `<iframe>`, `<video>` 블록 전체 제거
- HTML 블록/인라인 태그 60종+ 제거 (div, span, form, select, option 등)
- `<img>`, `<input>` → self-closing 변환
- `&` → `&amp;` (이미 이스케이프된 엔티티 제외)

**CollectionResult:** `sourcesProcessed`, `totalCollected`, `totalSkipped`, `errors`, `sourceDetails`, `skippedSources`, `totalActiveSources`, `forceCollect`

### usecase/RssCollectionJobService.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 비동기 RSS 수집 Job 상태 관리 (인메모리) |
| **의존성** | `RssCollectionAsyncExecutor` |
| **상태 관리** | `AtomicReference<RssCollectionJob>` + CAS 동시성 제어 |

| 메서드 | 설명 |
|--------|------|
| `getStatus()` | 현재 Job 상태 조회 (5분 경과 시 IDLE 자동 전환) |
| `startCollection(forceCollect)` | 수집 작업 시작 → jobId 반환 (이미 실행 중이면 null, forceCollect: needsScraping 바이패스) |

**상태 전이:**
```
IDLE → RUNNING → COMPLETED → (5분 후) → IDLE
                → FAILED → (재시도 or 5분 후) → IDLE/RUNNING
```

### usecase/RssCollectionAsyncExecutor.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | @Async RSS 수집 실행 (별도 빈으로 분리하여 셀프-호출 방지) |
| **의존성** | `CollectRssFeedsUseCase` |
| **Executor** | `rssCollectionExecutor` (ThreadPool 1개, 동시 1개 실행) |

| 메서드 | 설명 |
|--------|------|
| `executeCollectionAsync(jobId, currentJob, forceCollect)` | 비동기 RSS 수집 + 진행 상황 콜백 (forceCollect 전달) |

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

---

## theme/ — 테마 유즈케이스

### usecase/ManageThemeUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 테마 CRUD + 소스-테마 N:M 매핑 관리 |
| **의존성** | `ThemeRepository`, `ChannelRepository` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `getAllThemes(activeOnly)` | 전체/활성 테마 목록 |
| `createTheme(name, slug, description, color, icon)` | 테마 생성 (중복명 체크) |
| `updateTheme(id, ...)` | 테마 수정 |
| `toggleTheme(id)` | 활성/비활성 토글 |
| `deleteTheme(id)` | 테마 삭제 (매핑도 함께 삭제) |
| `getThemesBySource(sourceId)` | 소스에 매핑된 테마 목록 |
| `assignThemesToSource(sourceId, themeIds)` | 소스-테마 매핑 교체 |
| `getThemesByArticle(articleId)` | 아티클에 매핑된 테마 목록 |

---

## classification/ — 분류 규칙 유즈케이스

### usecase/ManageCategoryRuleUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 분류 규칙 CRUD 관리 |
| **의존성** | `CategoryRuleRepository`, `ThemeRepository` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `getAllRules()` | 전체 규칙 목록 조회 |
| `getRuleById(id)` | 규칙 상세 조회 |
| `getRulesByTheme(themeId)` | 테마별 규칙 목록 |
| `createKeywordRule(command)` | 키워드 기반 규칙 생성 |
| `createSourceBasedRule(command)` | 소스 기반 규칙 생성 |
| `createRule(command)` | 범용 규칙 생성 (타입별 분기) |
| `updateRule(id, command)` | 규칙 수정 |
| `deleteRule(id)` | 규칙 삭제 |
| `toggleRule(id)` | 규칙 활성/비활성 토글 |

### usecase/ClassifyArticleUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 분류 규칙을 기사에 적용 (단일/일괄) |
| **의존성** | `CategoryRuleRepository`, `ArticleRepository`, `ArticleThemeRepository` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `classifyArticle(articleId)` | 단일 기사 분류 → `ClassificationResult` |
| `classifyUnclassifiedArticles()` | DRAFT 상태 미분류 기사 일괄 분류 → `ClassificationStats` |
| `reclassifyAllArticles()` | 전체 기사 재분류 (발행 포함) + Article.category 동기화 |
| `getClassificationStats()` | 분류 통계 — totalClassified=유니크 기사 수, totalMappings=1:N 매핑 수 |

**분류 파이프라인:**
```
1. 기존 RULE 태깅 삭제 (deleteByArticleIdAndTaggedBy)
2. 활성 규칙을 우선순위순으로 조회
3. 각 규칙의 matches(article) 실행
4. 매칭된 규칙에 대해 ArticleTheme 생성
5. 규칙 matchCount 증가
6. 결과 저장 및 반환
```

### dto/ClassificationDtos.kt ✅

| DTO | 용도 | 핵심 필드 |
|-----|------|-----------|
| `CreateRuleCommand` | 범용 규칙 생성 | name, description, ruleType, themeId, priority, config(Map) |
| `CreateKeywordRuleCommand` | 키워드 규칙 생성 | name, description, themeId, priority, keywords, matchField, matchMode |
| `CreateSourceBasedRuleCommand` | 소스 기반 규칙 생성 | name, description, themeId, priority, sourceIds |
| `UpdateRuleCommand` | 규칙 수정 | name?, description?, priority?, isActive?, config? |
| `ClassificationResult` | 분류 결과 | totalProcessed, classified, unclassified, byTheme(Map) |
| `ClassificationStats` | 분류 통계 | totalRules, activeRules, totalClassified(유니크), unclassifiedArticles, totalMappings(1:N), byTheme |
| `ThemeClassificationStat` | 테마별 통계 | themeId, themeName, ruleCount, classifiedCount |
