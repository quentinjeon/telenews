# 🔴 Domain Layer — agents.md

**레이어**: 도메인 (가장 안쪽 레이어)  
**의존성**: 없음 (순수 Kotlin, 프레임워크 의존 금지)  
**최종 업데이트**: 2026-03-14 (Phase 2.7 — 분류 규칙 도메인 + Article.category 동기화)

---

## 설계 원칙

- **순수 Kotlin** data class / enum — JPA, Spring 어노테이션 금지
- 상태 변경은 반드시 **copy()** 로 수행 (불변)
- 비즈니스 규칙은 엔티티 **내부 메서드**로 표현
- Repository는 **포트 인터페이스**만 정의 (DIP)
- 예외는 **DomainException sealed class** 사용

---

## article/ — 뉴스 아티클 도메인

### Article.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class Article` |
| **핵심 필드** | `id`, `rawMessageId`, `channelId`, `sourceType`, `title`, `summary`, `originalContent`, `originalUrl`, `author`, `thumbnailUrl`, `keywords`, `category`, `importanceScore`, `sentiment`, `status`, `reviewedBy`, `reviewedAt`, `rejectReason`, `editorNote`, `publishedAt` |
| **팩토리 메서드** | `createDraft(rawMessageId, channelId, originalContent)` — 초안 생성 |
| **행위 메서드** | `applySummary()` — AI 요약 적용 → SUMMARIZED |
| | `submitForReview()` — 검토 대기로 전환 (SUMMARIZED → REVIEW_PENDING) |
| | `startReview(reviewer)` — 검토 시작 (→ IN_REVIEW) |
| | `publish()` — 발행 (SUMMARIZED/IN_REVIEW/ON_HOLD → PUBLISHED) |
| | `reject(reason, reviewer)` — 반려 (→ REJECTED) |
| | `putOnHold(note)` — 보류 (→ ON_HOLD) |
| | `updateEditorNote(note)` — 편집자 노트 수정 |
| | `editContent(title?, summary?, category?)` — 큐레이션 중 편집 |
|| | `updateCategory(newCategory)` — 분류 규칙 결과로 카테고리 업데이트 |
| | `archive()` — 보관 처리 |
| | `isHighImportance()` — 중요도 ≥ 0.7 판단 |
| **불변 규칙** | `importanceScore`는 `coerceIn(0.0, 1.0)` 범위 제한 |
| **테스트** | `test/domain/ArticleTest.kt` — 9개 |

### ArticleCategory.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class ArticleCategory(val displayName: String)` |
| **값** | ECONOMY, STOCK, CRYPTO, FOREX, REAL_ESTATE, TECH, STARTUP, POLITICS, GLOBAL, OTHERS |
| **메서드** | `fromString(value)` — 문자열 → enum 변환 (기본값 OTHERS) |
|| | `fromThemeSlug(slug)` — 테마 slug → ArticleCategory 매핑 (economy→ECONOMY, tech→TECH 등) |

### ArticleStatus.kt ✅ (7단계 큐레이션 워크플로우)

| 항목 | 설명 |
|------|------|
| **타입** | `enum class ArticleStatus` |
| **값** | DRAFT → SUMMARIZED → REVIEW_PENDING → IN_REVIEW → PUBLISHED / REJECTED / ON_HOLD → ARCHIVED |
| **메서드** | `isPublished()`, `canPublish()` (SUMMARIZED/IN_REVIEW/ON_HOLD), `canReview()`, `canReject()`, `canHold()`, `needsCuration()` |

### ArticleRepository.kt ✅ (포트)

| 메서드 | 반환 | 설명 |
|--------|------|------|
| `findById(id)` | `Article?` | 단건 조회 |
| `findAllPublished(pageable)` | `Page<Article>` | 발행된 목록 (페이지네이션) |
| `findByCategory(cat, pageable)` | `Page<Article>` | 카테고리별 조회 |
| `findByKeyword(keyword, pageable)` | `Page<Article>` | 키워드 검색 |
| `findByChannelId(channelId, pageable)` | `Page<Article>` | 채널별 조회 |
| `findBySourceType(sourceType, pageable)` | `Page<Article>` | 소스 유형별 조회 |
| `findByStatus(status, pageable)` | `Page<Article>` | 상태별 조회 |
| `findByStatusIn(statuses, pageable)` | `Page<Article>` | 복수 상태 조회 |
| `findDrafts()` | `List<Article>` | 초안 목록 |
|| `findAllArticles()` | `List<Article>` | 전체 기사 목록 (재분류용) |
| `save(article)` | `Article` | 저장/수정 |
| `saveAll(articles)` | `List<Article>` | 일괄 저장 |
| `deleteById(id)` | `Unit` | 삭제 |
| `existsByRawMessageId(rawMessageId)` | `Boolean` | 텔레그램 중복 체크 |
| `existsByOriginalUrl(originalUrl)` | `Boolean` | RSS 중복 체크 (URL 기반) |
| `countByStatus(status)` | `Long` | 상태별 건수 |

---

## channel/ — 텔레그램 채널 도메인

### Channel.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class Channel` |
| **핵심 필드** | `id`, `telegramId`, `name`, `username`, `description`, `status`, `sourceType`, `rssUrl`, `websiteUrl`, `logoUrl`, `reliabilityScore`, `scrapeIntervalSeconds`, `lastScrapedAt` |
| **팩토리 메서드** | `createFromUrl(url, name)` — 텔레그램 URL 파싱 → 채널 생성 (TELEGRAM) |
| | `createNewsOutlet(name, rssUrl, ...)` — RSS 신문사 소스 생성 (NEWS_OUTLET) |
| **행위 메서드** | `activate()` — ACTIVE 전환 |
| | `deactivate()` — INACTIVE 전환 |
| | `markScraped()` — 스크래핑 완료 시간 갱신 |
| | `needsScraping()` — 주기 경과 여부 판단 |
| | `isTelegram()` — 텔레그램 소스인지 확인 |
| | `isNewsOutlet()` — 신문사 소스인지 확인 |
| **URL 파싱** | `https://t.me/{username}` 또는 `https://telegram.me/{username}` 형식 |
| **테스트** | `test/domain/ChannelTest.kt` — 12개 |

### SourceType.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class SourceType(val displayName: String)` |
| **값** | TELEGRAM("텔레그램"), NEWS_OUTLET("신문사/언론사") |
| **메서드** | `fromString(value)` — 문자열 → enum (기본값 TELEGRAM) |

### ChannelStatus.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class ChannelStatus` |
| **값** | ACTIVE, INACTIVE |
| **메서드** | `isActive()` |

### ChannelRepository.kt ✅ (포트)

| 메서드 | 반환 | 설명 |
|--------|------|------|
| `findById(id)` | `Channel?` | 단건 조회 |
| `findByTelegramId(telegramId)` | `Channel?` | 텔레그램 ID로 조회 |
| `findAll()` | `List<Channel>` | 전체 목록 |
| `findAllActive()` | `List<Channel>` | 활성 채널 목록 |
| `findBySourceType(sourceType)` | `List<Channel>` | 소스 유형별 목록 |
| `findActiveBySourceType(sourceType)` | `List<Channel>` | 활성 소스 유형별 목록 |
| `findChannelsNeedingScraping()` | `List<Channel>` | 스크래핑 필요 채널 |
| `save(channel)` | `Channel` | 저장/수정 |
| `deleteById(id)` | `Unit` | 삭제 |
| `existsByTelegramId(telegramId)` | `Boolean` | 텔레그램 중복 체크 |
| `existsByRssUrl(rssUrl)` | `Boolean` | RSS URL 중복 체크 |

---

## message/ — 원본 메시지 도메인

### RawMessage.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class RawMessage` |
| **핵심 필드** | `id`, `channelId`, `telegramMessageId`, `content`, `mediaUrl`, `sentAt`, `processed` |
| **팩토리 메서드** | `create(channelId, telegramMessageId, content, mediaUrl, sentAt)` |
| **행위 메서드** | `markProcessed()` — 처리 완료 표시 |
| | `needsProcessing()` — 미처리 + 내용 있는 메시지 판단 |
| | `isSummarizable()` — content 길이 ≥ 50자 |
| **상수** | `MIN_CONTENT_LENGTH = 50` |

### RawMessageRepository.kt ✅ (포트)

| 메서드 | 반환 | 설명 |
|--------|------|------|
| `findById(id)` | `RawMessage?` | 단건 조회 |
| `findByChannelIdAndTelegramMessageId(...)` | `RawMessage?` | 채널+메시지ID 조회 |
| `findUnprocessed(limit)` | `List<RawMessage>` | 미처리 메시지 (기본 100개) |
| `findByChannelId(channelId)` | `List<RawMessage>` | 채널별 메시지 |
| `save(message)` | `RawMessage` | 저장 |
| `saveAll(messages)` | `List<RawMessage>` | 일괄 저장 |
| `existsByChannelIdAndTelegramMessageId(...)` | `Boolean` | 중복 체크 |

---

## theme/ — 테마/카테고리 도메인 ✅

### Theme.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class Theme` |
| **핵심 필드** | `id`, `name`, `slug`, `description`, `color`, `icon`, `displayOrder`, `isActive` |
| **팩토리 메서드** | `create(name, slug, ...)` — slug 자동 정규화 (소문자, 특수문자 → `-`) |
| **행위 메서드** | `update(name?, slug?, ...)` — 정보 수정, `activate()`, `deactivate()` |

### SourceTheme.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class SourceTheme` |
| **핵심 필드** | `id`, `sourceId`, `themeId`, `isPrimary` |
| **용도** | 뉴스 소스(채널)에 테마를 할당, isPrimary로 주요 테마 구분 |

### ThemeRepository.kt ✅ (포트)

| 메서드 | 반환 | 설명 |
|--------|------|------|
| `findById(id)` | `Theme?` | 단건 조회 |
| `findBySlug(slug)` | `Theme?` | 슬러그로 조회 |
| `findAll()` | `List<Theme>` | 전체 목록 |
| `findAllActive()` | `List<Theme>` | 활성 테마 목록 |
| `findBySourceId(sourceId)` | `List<Theme>` | 소스별 테마 목록 |
| `save(theme)` | `Theme` | 저장/수정 |
| `deleteById(id)` | `Unit` | 삭제 |
| `existsByName(name)` | `Boolean` | 이름 중복 체크 |
| `existsBySlug(slug)` | `Boolean` | 슬러그 중복 체크 |

### SourceThemeRepository.kt ✅ (포트)

| 메서드 | 반환 | 설명 |
|--------|------|------|
| `findBySourceId(sourceId)` | `List<SourceTheme>` | 소스별 매핑 목록 |
| `findByThemeId(themeId)` | `List<SourceTheme>` | 테마별 매핑 목록 |
| `save(sourceTheme)` | `SourceTheme` | 저장 |
| `deleteBySourceIdAndThemeId(...)` | `Unit` | 매핑 삭제 |
| `deleteAllBySourceId(sourceId)` | `Unit` | 소스의 전체 매핑 삭제 |
| `existsBySourceIdAndThemeId(...)` | `Boolean` | 매핑 존재 확인 |

---

## classification/ — 분류 규칙 도메인 ✅

### CategoryRule.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class CategoryRule` |
| **핵심 필드** | `id`, `name`, `description`, `ruleType`, `themeId`, `priority`, `isActive`, `config`, `matchCount`, `createdAt`, `updatedAt` |
| **행위 메서드** | `update(name?, description?, priority?, config?)` — 규칙 수정 |
| | `activate()` — 활성화 |
| | `deactivate()` — 비활성화 |
| | `toggle()` — 활성/비활성 토글 |
| | `incrementMatchCount()` — 매칭 카운트 증가 |
| | `matches(article)` — 아티클이 규칙에 매칭되는지 검사 |
| **매칭 전략** | KEYWORD: title/content에서 키워드 포함 여부 (AND/OR 모드) |
| | SOURCE_BASED: 소스 ID 목록 매칭 |
| | AI_PROMPT: 향후 구현 예정 |

### RuleType.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class RuleType` |
| **값** | KEYWORD, SOURCE_BASED, AI_PROMPT |

### RuleConfig.kt ✅ (sealed class)

| 서브타입 | 필드 | 설명 |
|----------|------|------|
| `KeywordConfig` | `keywords: List<String>`, `matchField: MatchField`, `matchMode: MatchMode` | 키워드 기반 분류 |
| `SourceBasedConfig` | `sourceIds: List<Long>` | 소스(채널) ID 기반 분류 |
| `AiPromptConfig` | `prompt: String`, `threshold: Double` | AI 프롬프트 기반 분류 (향후) |

### MatchField.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class MatchField` |
| **값** | TITLE_ONLY, CONTENT_ONLY, TITLE_AND_CONTENT |

### MatchMode.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class MatchMode` |
| **값** | OR (하나 이상 매칭), AND (모두 매칭) |

### CategoryRuleRepository.kt ✅ (포트)

| 메서드 | 반환 | 설명 |
|--------|------|------|
| `findById(id)` | `CategoryRule?` | 단건 조회 |
| `findAll()` | `List<CategoryRule>` | 전체 목록 |
| `findAllActive()` | `List<CategoryRule>` | 활성 규칙 목록 |
| `findByThemeId(themeId)` | `List<CategoryRule>` | 테마별 규칙 |
| `findAllActiveOrderByPriority()` | `List<CategoryRule>` | 활성 규칙 (우선순위순) |
| `save(rule)` | `CategoryRule` | 저장/수정 |
| `deleteById(id)` | `Unit` | 삭제 |
| `existsByName(name)` | `Boolean` | 이름 중복 체크 |

### ArticleTheme.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class ArticleTheme` |
| **핵심 필드** | `id`, `articleId`, `themeId`, `taggedBy`, `confidence`, `ruleId`, `createdAt` |
| **팩토리 메서드** | `createFromRule(articleId, themeId, ruleId, confidence)` — 규칙에 의한 태깅 |
| | `createByAdmin(articleId, themeId)` — 관리자 수동 태깅 |

### TaggedBy.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class TaggedBy` |
| **값** | AI, ADMIN, RULE |

### ArticleThemeRepository.kt ✅ (포트)

| 메서드 | 반환 | 설명 |
|--------|------|------|
| `findByArticleId(articleId)` | `List<ArticleTheme>` | 아티클별 테마 매핑 |
| `findByThemeId(themeId)` | `List<ArticleTheme>` | 테마별 아티클 매핑 |
| `save(articleTheme)` | `ArticleTheme` | 저장 |
| `saveAll(articleThemes)` | `List<ArticleTheme>` | 일괄 저장 |
| `deleteByArticleId(articleId)` | `Unit` | 아티클 매핑 전체 삭제 |
| `deleteByArticleIdAndTaggedBy(articleId, taggedBy)` | `Unit` | 태깅 주체별 삭제 |
| `existsByArticleIdAndThemeId(articleId, themeId)` | `Boolean` | 매핑 존재 확인 |
| `countByThemeId(themeId)` | `Long` | 테마별 매핑 건수 |

---

## stock/ — 종목 도메인 ✅

### StockTag.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class StockTag` |
| **핵심 필드** | `id`, `articleId`, `stockId`, `relevance`, `taggedBy` |
| **팩토리 메서드** | `create(articleId, stockId, relevance, taggedBy)` — relevance 범위 제한 |
| **검증** | `relevance` 0.0~1.0 범위 |

### TagSource.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class TagSource` |
| **값** | AI, ADMIN |

---

## common/ — 공통

### DomainException.kt ✅

| 예외 | errorCode | 설명 |
|------|-----------|------|
| `ArticleNotFound(id)` | `ARTICLE_NOT_FOUND` | 아티클 없음 |
| `ArticleAlreadyPublished(id)` | `ARTICLE_ALREADY_PUBLISHED` | 중복 발행 |
| `InvalidArticleTransition(id, from, to)` | `INVALID_ARTICLE_TRANSITION` | 상태 전환 불가 |
| `ChannelNotFound(id)` | `CHANNEL_NOT_FOUND` | 채널 없음 |
| `ChannelAlreadyExists(telegramId)` | `CHANNEL_ALREADY_EXISTS` | 채널 중복 |
| `InvalidChannelUrl(url)` | `INVALID_CHANNEL_URL` | URL 형식 오류 |
| `NewsOutletAlreadyExists(rssUrl)` | `NEWS_OUTLET_ALREADY_EXISTS` | 신문사 중복 |
| `InvalidRssUrl(url)` | `INVALID_RSS_URL` | RSS URL 오류 |
| `MessageNotFound(id)` | `MESSAGE_NOT_FOUND` | 메시지 없음 |
| `MessageAlreadyProcessed(id)` | `MESSAGE_ALREADY_PROCESSED` | 중복 처리 |
| `SummarizationFailed(reason)` | `SUMMARIZATION_FAILED` | AI 요약 실패 |
| `ThemeNotFound(id)` | `THEME_NOT_FOUND` | 테마 없음 |
| `ThemeAlreadyExists(name)` | `THEME_ALREADY_EXISTS` | 테마 중복 |
| `ThemeSlugAlreadyExists(slug)` | `THEME_SLUG_ALREADY_EXISTS` | 슬러그 중복 |
| `StockNotFound(id)` | `STOCK_NOT_FOUND` | 종목 없음 |
| `StockAlreadyExists(code)` | `STOCK_ALREADY_EXISTS` | 종목 중복 |
| `CategoryRuleNotFound(id)` | `CATEGORY_RULE_NOT_FOUND` | 분류 규칙 없음 |
| `CategoryRuleAlreadyExists(name)` | `CATEGORY_RULE_ALREADY_EXISTS` | 분류 규칙 이름 중복 |
| `Unauthorized(reason)` | `UNAUTHORIZED` | 인증 필요 |
| `AccessDenied(reason)` | `ACCESS_DENIED` | 권한 없음 |
