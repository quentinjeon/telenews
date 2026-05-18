# 🟡 Application Layer — agents.md

**레이어**: 애플리케이션 (유즈케이스)  
**의존성**: Domain 레이어만 의존 (Infrastructure, Presentation 의존 금지)  
**최종 업데이트**: 2026-04-14 (Phase 4.5 예정 — AI 콘텐츠 생성 UseCase + Port 추가)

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

---

## content/ — AI 콘텐츠 생성 유즈케이스 📋 (Phase 4.5 예정)

> **PRD**: `Docs/prd/contents-make-prd.md` (v1.0.1)

### usecase/CreateContentJobUseCase.kt 📋

| 항목 | 설명 |
|------|------|
| **역할** | 콘텐츠 생성 작업 시작 (소스 선택 → Job 저장 → 비동기 처리 트리거) |
| **의존성** | `ContentGenerationJobRepository`, `ContentJobSourceRepository`, `ArticleRepository`, `ContentRefinerPort`, `ContentGeneratorPort` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `createManualJob(command)` | MANUAL 모드: 지정된 articleIds로 소스 선택 → Job 생성 → 비동기 처리 시작 (202) |
| `createLatestNJob(command)` | LATEST_N 모드: 필터 조건으로 최신 N개 자동 선택 → Job 생성 → 비동기 처리 시작 (202) |
| `executeJob(jobId)` | @Async: REFINING(Layer 1) → GENERATING(Layer 2) → COMPLETED/FAILED |

**처리 파이프라인:**
```
1. 소스 선택 (MANUAL: articleIds 직접 / LATEST_N: 필터 조건으로 ArticleRepository 조회)
2. ContentJobSource 스냅샷 저장 (N개 기사 + `article_original_excerpt` 원문 발췌, V30)
3. ContentGenerationJob PENDING 상태로 저장
4. @Async로 executeJob(jobId) 호출
5. Layer 1: ContentRefinerPort.refine(sources) → refined_context 저장, REFINING → GENERATING
6. Layer 2: ContentGeneratorPort.generate(refinedContext, outputFormat, sources) — RefinedContext + 원문 발췌 블록 증강
7. URL footer 결정론적 첨부 → GeneratedContent 저장, GENERATING → COMPLETED
8. 실패 시: canRetry() 확인 → PENDING 재시도 or FAILED 처리
```

### ArticleSourceExcerptSupport.kt ✅ (2026-05-18)

- `Article.originalContent` → HTML 제거 → 기사당 최대 1,000자 스냅샷
- Layer 1/2 user 메시지에 `원문 발췌` / `【참고 원문 발췌】` 블록 주입 (총 3,500자 예산)

**비즈니스 규칙:**
- 사용자당 동시 진행 중(PENDING/REFINING/GENERATING) Job 최대 3개 제한
- MANUAL 모드: 최소 1개, 최대 20개 소스
- LATEST_N 모드: filterN 1~20, filterMinScore 0.0~1.0

### usecase/PreviewSourcesUseCase.kt 📋

| 항목 | 설명 |
|------|------|
| **역할** | 소스 선택 조건으로 기사 후보 미리보기 (Job 생성 없음) |
| **의존성** | `ArticleRepository` |
| **어노테이션** | `@Service`, `@Transactional(readOnly = true)` |

| 메서드 | 설명 |
|--------|------|
| `previewSources(filter)` | 필터 조건으로 PUBLISHED/AUTO_PUBLISHED 기사 최대 20개 반환 |

### usecase/GetContentJobsUseCase.kt 📋

| 항목 | 설명 |
|------|------|
| **역할** | 콘텐츠 생성 작업 목록/상세/상태 조회 |
| **의존성** | `ContentGenerationJobRepository`, `ContentJobSourceRepository`, `GeneratedContentRepository` |
| **어노테이션** | `@Service`, `@Transactional(readOnly = true)` |

| 메서드 | 설명 |
|--------|------|
| `getJobs(userId, page, size)` | 사용자별 작업 목록 (최신순) |
| `getJobById(jobId)` | 작업 상세 (소스 목록 + 생성 콘텐츠 포함) |
| `getJobStatus(jobId)` | 상태 폴링용 경량 응답 |

### usecase/ApproveContentUseCase.kt 📋

| 항목 | 설명 |
|------|------|
| **역할** | 생성 콘텐츠 승인/반려/수정 워크플로우 |
| **의존성** | `GeneratedContentRepository`, `UserRepository` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `approve(contentId, approvedBy)` | DRAFT → APPROVED |
| `reject(contentId, reason)` | DRAFT → REJECTED (reason 필수) |
| `editContent(contentId, editedBody)` | editedBody 업데이트 + isEdited=true |

### port/ContentRefinerPort.kt 📋 (인터페이스)

| 메서드 | 설명 | 구현체 |
|--------|------|--------|
| `refine(sources, outputFormat?)` | 기사 목록 → `RefinedContext` (Layer 1) | `OpenAiContentRefinerAdapter` |
| `isAvailable()` | OpenAI API 상태 확인 | `OpenAiContentRefinerAdapter` |

**RefinedContext VO:**
| 필드 | 타입 | 설명 |
|------|------|------|
| `coreMessage` | `String` | 핵심 메시지 1~2문장 |
| `keyPoints` | `List<KeyPoint>` | 핵심 포인트 + 소스 인덱스 + 중요도 |
| `marketImpact` | `String` | 시장 영향 분석 |
| `riskFactors` | `List<String>` | 리스크 요인 목록 |
| `stockMentions` | `List<StockMention>` | 언급 종목 목록 |
| `overallSentiment` | `Sentiment` | 종합 감성 |
| `overallImportance` | `Double` | 종합 중요도 (0.0~1.0) |
| `suggestedTags` | `List<String>` | 해시태그 제안 |

### port/ContentGeneratorPort.kt 📋 (인터페이스)

| 메서드 | 설명 | 구현체 |
|--------|------|--------|
| `generate(refinedContext, outputFormat)` | `RefinedContext` → `GeneratedContentResult` (Layer 2) | `OpenAiContentGeneratorAdapter` |

**GeneratedContentResult VO:**
| 필드 | 타입 | 설명 |
|------|------|------|
| `contentBody` | `String` | 생성된 콘텐츠 본문 |
| `contentMeta` | `Map<String, Any>?` | 포맷별 메타 (tweet_count, seo_keywords 등) |
| `qualityScore` | `Double?` | AI 자체 품질 점수 (0.0~1.0) |
| `warnings` | `List<String>` | Fallback 처리 경고 목록 |

### dto/ContentDtos.kt 📋

| DTO | 용도 | 핵심 필드 |
|-----|------|-----------|
| `CreateManualContentJobRequest` | 수동 작업 생성 | title, outputFormat, articleIds |
| `CreateLatestNContentJobRequest` | 자동 작업 생성 | title, outputFormat, filterContentType?, filterCategory?, filterMinScore, filterHoursAgo, filterN |
| `ContentJobResponse` | 작업 응답 | id, title, outputFormat, selectionMode, status, sources, refinedContext?, generatedContent?, createdAt |
| `ContentJobStatusResponse` | 상태 폴링 | jobId, status, estimatedSeconds? |
| `PreviewSourcesRequest` | 소스 미리보기 요청 | filterContentType?, filterCategory?, filterMinScore, filterHoursAgo, filterN |
| `PreviewSourcesResponse` | 소스 미리보기 응답 | sources(List<ArticleSummary>), totalCount |
| `GeneratedContentResponse` | 생성 콘텐츠 응답 | id, outputFormat, contentBody, contentMeta?, qualityScore?, status, isEdited, editedBody?, approvedAt? |
| `ApproveContentRequest` | 승인 요청 | — |
| `RejectContentRequest` | 반려 요청 | reason (필수) |
| `EditContentRequest` | 수정 요청 | editedBody |

---

## agent/ — 에이전트 시그널 유즈케이스 ✅ (Phase 4)

### usecase/NewsAgentUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 뉴스 기반 투자 시그널 생성 (뉴스 감성·중요도·밀도 분석) |
| **의존성** | `ArticleRepository`, `StockTagRepository`, `StockRepository`, `StockNewsSummaryRepository`, `AgentSignalRepository`, `SignalFactorRepository` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `analyze(stockCode, userId?, days)` | 종목 관련 뉴스 분석 → NewsAgentResult |

**분석 파이프라인:**
1. 종목 관련 기사 조회 (article_stock_tags)
2. 감성 분석 (POSITIVE/NEUTRAL/NEGATIVE 비율)
3. 중요도 분석 (importanceScore 가중 평균)
4. 뉴스 밀도 분석 (일별 뉴스 건수 추이)
5. 공시 영향도 분석 (disclosure impactLevel)
6. 종합 점수 산출 → AgentSignal + SignalFactor 저장

### usecase/ChartAgentUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 기술적 분석 기반 투자 시그널 생성 (RSI, MACD, Bollinger, MA, Volume) |
| **의존성** | `StockPriceRepository`, `TechnicalIndicatorRepository`, `AgentSignalRepository`, `SignalFactorRepository`, `TechnicalIndicatorService` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `analyze(stockCode, userId?)` | 종목 기술적 분석 → ChartAgentResult |

**분석 파이프라인:**
1. 최근 120일 주가 데이터 조회
2. 기술적 지표 조회/계산 (RSI14, MACD, Bollinger, MA정렬, 거래량비율)
3. RSI 점수 (과매수/과매도)
4. MACD 점수 (크로스/다이버전스)
5. Bollinger Band 점수 (밴드 위치)
6. 이동평균 정배열/역배열 점수
7. 거래량 점수
8. 가중 평균 → AgentSignal + SignalFactor 저장

### usecase/PortfolioAgentUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 포트폴리오 기반 투자 시그널 생성 (보유 비중, 수익률, 리스크 분석) |
| **의존성** | `UserPortfolioRepository`, `StockPriceRepository`, `AgentSignalRepository`, `SignalFactorRepository` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `analyze(stockCode, userId)` | 사용자 포트폴리오 분석 → PortfolioAgentResult |

**분석 파이프라인:**
1. 사용자 포트폴리오 전체 조회
2. 해당 종목 보유 여부 + 비중 분석
3. 미실현 손익 계산 (현재가 vs 평균 매수가)
4. 포트폴리오 집중도 위험 분석
5. 종합 점수 산출 → AgentSignal + SignalFactor 저장

### usecase/SignalAggregatorUseCase.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 3개 에이전트 시그널 통합 → 최종 투자 의견 생성 |
| **의존성** | `NewsAgentUseCase`, `ChartAgentUseCase`, `PortfolioAgentUseCase`, `AgentSignalRepository`, `SignalFactorRepository` |
| **어노테이션** | `@Service`, `@Transactional` |

| 메서드 | 설명 |
|--------|------|
| `generateSignal(stockCode, userId)` | 종합 시그널 생성 → AggregatedSignalResponse |
| `getLatestSignal(stockCode)` | 최신 종합 시그널 조회 |
| `getSignalHistory(stockCode)` | 시그널 히스토리 조회 |

**통합 파이프라인:**
1. NewsAgent → score × 0.35 (뉴스 가중치)
2. ChartAgent → score × 0.40 (차트 가중치)
3. PortfolioAgent → score × 0.25 (포트폴리오 가중치)
4. 가중 합산 → 최종 score
5. 신뢰도 계산 (3개 에이전트 일치도)
6. AGGREGATED 타입 AgentSignal 저장

### service/TechnicalIndicatorService.kt ✅

| 항목 | 설명 |
|------|------|
| **역할** | 기술적 지표 계산 서비스 (RSI, MACD, Bollinger, MA, Volume) |
| **의존성** | `StockPriceRepository`, `TechnicalIndicatorRepository` |
| **어노테이션** | `@Service` |

| 메서드 | 설명 |
|--------|------|
| `calculateAndSave(stockCode, date)` | 지표 계산 + 저장 |
| `calculateRsi(prices, period)` | RSI 계산 (기본 14일) |
| `calculateMacd(prices, fast, slow, signal)` | MACD 계산 (12, 26, 9) |
| `calculateBollingerBands(prices, period)` | Bollinger Bands (20일, 2σ) |
| `calculateVolumeRatio(prices, period)` | 거래량 비율 (20일 평균 대비) |

### dto/AgentSignalDtos.kt ✅

| DTO | 용도 | 핵심 필드 |
|-----|------|-----------|
| `GenerateSignalRequest` | 시그널 생성 요청 | stockCode, userId? |
| `SignalResponse` | 시그널 응답 | id, stockCode, agentType, signalType, score, confidence, rationale, factors, generatedAt |
| `SignalFactorResponse` | 요인 응답 | factorType, factorName, factorValue, factorScore, weight, description |
| `AggregatedSignalResponse` | 통합 시그널 응답 | signal, newsSignal?, chartSignal?, portfolioSignal?, agentAgreement |
| `SignalHistoryResponse` | 시그널 히스토리 | signals, stockCode, totalCount |
