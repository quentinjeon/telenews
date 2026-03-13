# 🔴 Domain Layer — agents.md

**레이어**: 도메인 (가장 안쪽 레이어)  
**의존성**: 없음 (순수 Kotlin, 프레임워크 의존 금지)  
**최종 업데이트**: 2026-03-13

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
| **핵심 필드** | `id`, `rawMessageId`, `channelId`, `title`, `summary`, `originalContent`, `keywords`, `category`, `importanceScore`, `sentiment`, `status`, `publishedAt` |
| **팩토리 메서드** | `createDraft(rawMessageId, channelId, originalContent)` — 초안 생성 |
| **행위 메서드** | `applySummary()` — AI 요약 적용 → SUMMARIZED |
| | `publish()` — 발행 (SUMMARIZED → PUBLISHED, 이미 발행이면 예외) |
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

### ArticleStatus.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `enum class ArticleStatus` |
| **값** | DRAFT → SUMMARIZED → PUBLISHED → ARCHIVED |
| **메서드** | `isPublished()`, `canPublish()` — SUMMARIZED 상태만 발행 가능 |

### ArticleRepository.kt ✅ (포트)

| 메서드 | 반환 | 설명 |
|--------|------|------|
| `findById(id)` | `Article?` | 단건 조회 |
| `findAllPublished(pageable)` | `Page<Article>` | 발행된 목록 (페이지네이션) |
| `findByCategory(cat, pageable)` | `Page<Article>` | 카테고리별 조회 |
| `findByKeyword(keyword, pageable)` | `Page<Article>` | 키워드 검색 |
| `findByChannelId(channelId, pageable)` | `Page<Article>` | 채널별 조회 |
| `findDrafts()` | `List<Article>` | 초안 목록 |
| `save(article)` | `Article` | 저장/수정 |
| `deleteById(id)` | `Unit` | 삭제 |
| `existsByRawMessageId(rawMessageId)` | `Boolean` | 중복 체크 |

---

## channel/ — 텔레그램 채널 도메인

### Channel.kt ✅

| 항목 | 설명 |
|------|------|
| **타입** | `data class Channel` |
| **핵심 필드** | `id`, `telegramId`, `name`, `username`, `description`, `status`, `scrapeIntervalSeconds`, `lastScrapedAt` |
| **팩토리 메서드** | `createFromUrl(url, name)` — 텔레그램 URL 파싱 → 채널 생성 |
| **행위 메서드** | `activate()` — ACTIVE 전환 |
| | `deactivate()` — INACTIVE 전환 |
| | `markScraped()` — 스크래핑 완료 시간 갱신 |
| | `needsScraping()` — 주기 경과 여부 판단 |
| **URL 파싱** | `https://t.me/{username}` 또는 `https://telegram.me/{username}` 형식 |
| **테스트** | `test/domain/ChannelTest.kt` — 12개 |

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
| `findChannelsNeedingScraping()` | `List<Channel>` | 스크래핑 필요 채널 |
| `save(channel)` | `Channel` | 저장/수정 |
| `deleteById(id)` | `Unit` | 삭제 |
| `existsByTelegramId(telegramId)` | `Boolean` | 중복 체크 |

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

## common/ — 공통

### DomainException.kt ✅

| 예외 | errorCode | 설명 |
|------|-----------|------|
| `ArticleNotFound(id)` | `ARTICLE_NOT_FOUND` | 아티클 없음 |
| `ArticleAlreadyPublished(id)` | `ARTICLE_ALREADY_PUBLISHED` | 중복 발행 |
| `ChannelNotFound(id)` | `CHANNEL_NOT_FOUND` | 채널 없음 |
| `ChannelAlreadyExists(telegramId)` | `CHANNEL_ALREADY_EXISTS` | 채널 중복 |
| `InvalidChannelUrl(url)` | `INVALID_CHANNEL_URL` | URL 형식 오류 |
| `MessageNotFound(id)` | `MESSAGE_NOT_FOUND` | 메시지 없음 |
| `MessageAlreadyProcessed(id)` | `MESSAGE_ALREADY_PROCESSED` | 중복 처리 |
| `SummarizationFailed(reason)` | `SUMMARIZATION_FAILED` | AI 요약 실패 |
| `Unauthorized(reason)` | `UNAUTHORIZED` | 인증 필요 |
| `AccessDenied(reason)` | `ACCESS_DENIED` | 권한 없음 |
