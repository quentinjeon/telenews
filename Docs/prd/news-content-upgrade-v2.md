# 📋 PRD: 뉴스 콘텐츠 전문 수집 고도화 v2 (News Full Content Upgrade v2)

**버전**: v2.0.0  
**작성일**: 2026-04-14  
**최종 수정일**: 2026-04-14  
**작성자**: Product Team  
**상태**: 개발 준비 (Ready for Development)  
**상위 PRD**: [news-content-upgrade.md](./news-content-upgrade.md) (v1.0.0)  
**상위 PRD v1 구현 완료율**: 85% (Phase A·B·C 핵심 기능 완료)  
**검토 예정일**: 2026-04-21

---

## 개요

v1.0.0에서 기획·설계되었으나 **구현이 누락된 기능**을 완성한다.

v1 Eval 검증(`eval/news-content-upgrade-cases.md`) 과정에서 발견된 미구현 사항:

| 항목 | 설명 | v1 케이스 |
|------|------|----------|
| `channel_scrape_configs` 미활용 | 테이블만 생성, 수집 시 소스별 셀렉터 미적용 | F-04, Case 31 |
| `is_paywall` DB 플래그 미체크 | paywall 소스도 스크래핑 시도 → 불필요한 HTTP 요청 | Case 31 |
| `scrape_success_rate` 자동 갱신 없음 | 소스별 수집 성공률 추적 불가 | F-05, Case 40 |
| 관리자 UI 미구현 | 셀렉터 등록·테스트·품질 모니터링 화면 없음 | F-04, F-05 |
| `robots.txt` 준수 체크 없음 | 법적·윤리적 요구사항 미충족 | 10-4 |
| 스킵 카운팅 버그 | id==null·빈 본문 스킵이 `succeeded++`로 집계됨 | Edge Case |

---

## 목차

1. [배경 및 문제 정의](#1-배경-및-문제-정의)
2. [현재 상태 분석 (As-Is)](#2-현재-상태-분석-as-is)
3. [목표 상태 (To-Be)](#3-목표-상태-to-be)
4. [핵심 기능 정의](#4-핵심-기능-정의)
5. [DB 스키마 변경 설계](#5-db-스키마-변경-설계)
6. [소스별 셀렉터 수집 전략 (고도화)](#6-소스별-셀렉터-수집-전략-고도화)
7. [관리자 UI 설계](#7-관리자-ui-설계)
8. [비기능 요구사항](#8-비기능-요구사항)
9. [마일스톤](#9-마일스톤)
10. [변경 이력](#10-변경-이력)

---

## 1. 배경 및 문제 정의

### 1-1. v1 구현 완료 항목

v1.0.0에서 다음 기능이 정상 구현되었다:

- `articles` 테이블에 `rss_description`, `full_content`, `content_source`, `content_length` 컬럼 추가 (V18 마이그레이션)
- `ContentSource` 도메인 Enum (6가지 상태)
- `resolveFullContent()` — content:encoded → 웹 스크래핑 → RSS_FEED 우선순위 전략
- Jsoup 기반 범용 본문 추출 (한국 30개 + 해외 셀렉터)
- Paywall 키워드 기반 감지 (`isPaywallIndicator()`)
- `SummarizeRssArticlesUseCase` — RSS DRAFT 기사 AI 요약 배치 (2분 주기)
- `channel_scrape_configs` 테이블 생성 + Bloomberg 등 paywall 초기 데이터

### 1-2. 잔존 문제

#### 문제 1: channel_scrape_configs가 사실상 미사용

`channel_scrape_configs` 테이블이 생성되고 paywall 초기 데이터까지 삽입되었지만, **실제 수집 코드에서 이 테이블을 전혀 조회하지 않는다.**

현재 `CollectRssFeedsUseCase.resolveFullContent()` 는:
- `is_paywall` 컬럼을 확인하지 않음 → Bloomberg도 스크래핑 시도 → 불필요한 HTTP 요청 + 타임아웃
- `content_selector` 컬럼을 적용하지 않음 → 범용 휴리스틱에만 의존 → 언론사별 추출 실패율 높음

#### 문제 2: scrape_success_rate 갱신 로직 없음

`channel_scrape_configs.scrape_success_rate` 컬럼이 있지만, **수집 결과를 바탕으로 갱신하는 배치가 없다.** 성공률 모니터링 불가.

#### 문제 3: 관리자 UI 없음

v1 PRD의 F-04는 관리자가 셀렉터를 등록하고 "테스트 스크래핑" 버튼으로 즉시 결과를 확인할 수 있는 UI를 요구했으나, 프론트엔드 구현이 없다.

#### 문제 4: robots.txt 준수 체크 없음

v1 PRD 10-4(법적/윤리적 고려사항)에서 `robots.txt` 확인을 명시했으나 미구현. 법적 리스크 존재.

#### 문제 5: 배치 결과 카운팅 버그

`SummarizeRssArticlesUseCase.processDraftRssArticles()`에서:
- `article.id == null`로 early return 시 `succeeded++` 실행 (스킵 = 성공으로 잘못 집계)
- `originalContent`가 blank여서 스킵하는 경우도 동일한 문제

---

## 2. 현재 상태 분석 (As-Is)

### 2-1. channel_scrape_configs 미활용 흐름

```
RSS 피드 수집
    ↓
resolveFullContent(item, rssDescription)
    ↓ ← channel_scrape_configs 조회 없음!
[is_paywall 체크 없음] → Bloomberg도 스크래핑 시도
[content_selector 미적용] → 범용 휴리스틱만 사용
    ↓
스크래핑 결과로 isPaywallIndicator() 호출 (사후 감지)
    ↓
Article 저장
```

**문제**: bloomberg.com → 스크래핑 시도 → paywall 키워드 감지 → PAYWALL 처리.  
이 과정에서 불필요한 HTTP 요청 1건이 발생한다.

### 2-2. 수집 성공률 추적 불가

```sql
-- 현재 상태: scrape_success_rate = NULL
SELECT channel_id, scrape_success_rate
FROM channel_scrape_configs;
-- 결과: 모두 NULL (갱신 배치 없음)
```

### 2-3. SummarizeRssArticlesUseCase 카운팅 버그

```kotlin
// 현재 코드 (버그)
for (article in drafts) {
    try {
        summarizeArticle(article)   // id==null 또는 blank content → return (예외 없음)
        succeeded++                 // ← early return도 성공으로 카운트됨
    } catch (e: Exception) {
        failed++
    }
}
```

---

## 3. 목표 상태 (To-Be)

```
RSS 피드 수집
    ↓
resolveFullContent(item, rssDescription, channelId)  ← channelId 추가
    ↓
[1] channel_scrape_configs 조회
    - is_paywall=true → 즉시 PAYWALL 반환 (HTTP 요청 없음)
    - content_selector 있음 → 채널 전용 셀렉터 우선 적용
    - robots.txt 차단 여부 확인
    ↓
[2] 전문 수집 (기존 우선순위 유지)
    ① content:encoded ≥ 500자 → CONTENT_ENCODED
    ② 채널 셀렉터 → 범용 휴리스틱 → 웹 스크래핑
    ③ paywall 감지 → PAYWALL
    ④ 실패 → SCRAPE_FAILED
    ↓
[3] scrape_success_rate 갱신 (비동기, 배치)
    ↓
Article 저장 + AI 요약 + REVIEW_PENDING
```

**기대 효과:**

| 지표 | 현재 | 목표 |
|------|------|------|
| paywall 소스 불필요 HTTP 요청 | 발생 | 0건 (is_paywall 사전 체크) |
| 채널별 본문 추출 성공률 | ~60% (휴리스틱) | ≥ 85% (셀렉터 적용 후) |
| scrape_success_rate 정확도 | 0% (미갱신) | 실시간 추적 |
| 배치 결과 카운팅 정확도 | 스킵=성공 혼재 | succeeded/skipped/failed 3분류 |

---

## 4. 핵심 기능 정의

### F-01. channel_scrape_configs 기반 소스별 수집 전략 적용

**목적:** DB에 등록된 소스별 설정을 실제 수집에 반영

**변경 위치:** `CollectRssFeedsUseCase.resolveFullContent()`

**동작 방식:**

```
① channelId로 channel_scrape_configs 조회
② is_paywall = true → 즉시 PAYWALL 반환 (스크래핑 스킵)
③ content_selector 있음 → 해당 셀렉터로 본문 추출 시도
④ content_selector 없음 또는 추출 실패 → 범용 휴리스틱 적용 (기존 동일)
```

**소스 설정 우선순위:**

```
[채널별 셀렉터] > [범용 시맨틱 태그] > [BODY_SELECTORS 목록] > [최장 <p> 집합]
```

---

### F-02. robots.txt 준수 체크

**목적:** 스크래핑 전 해당 도메인의 robots.txt 확인, 허용된 경로만 접근

**동작 방식:**

```kotlin
// RobotsTxtChecker 유틸리티
fun isAllowed(url: String, userAgent: String = "TeleNewsBot"): Boolean {
    // 1. URL에서 도메인 추출
    // 2. https://{domain}/robots.txt 조회 (캐시 TTL: 24시간)
    // 3. User-agent: TeleNewsBot 또는 * 규칙 파싱
    // 4. 해당 path가 Disallow에 포함되면 false
}
```

**캐시 전략:**
- robots.txt 결과를 인메모리 캐시에 24시간 저장 (도메인별)
- 캐시 미스 시 HTTP 조회, 실패 시 `허용(true)` 처리 (보수적 접근)

**적용 위치:** `extractArticleContent(url)` 호출 전 `isAllowed(url)` 체크

---

### F-03. 소스별 스크래핑 성공률 자동 갱신

**목적:** `channel_scrape_configs.scrape_success_rate`를 실제 수집 결과로 갱신

**갱신 방식 (두 단계):**

**① 실시간 카운터** — 수집할 때마다 성공/실패 기록
```kotlin
// UpdateScrapeStatsUseCase
fun recordResult(channelId: Long, isSuccess: Boolean)
```

**② 배치 성공률 계산** — 매일 자정 최근 30일 기준으로 재계산
```kotlin
// 배치: 매일 00:05 실행
scrape_success_rate = (지난 30일 성공 건수) / (지난 30일 전체 시도 건수) * 100
```

**신규 테이블 `channel_scrape_stats`:**

```sql
CREATE TABLE channel_scrape_stats (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  channel_id  BIGINT NOT NULL,
  scraped_at  DATE NOT NULL,
  attempts    INT NOT NULL DEFAULT 0,
  successes   INT NOT NULL DEFAULT 0,
  created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_channel_date (channel_id, scraped_at),
  FOREIGN KEY (channel_id) REFERENCES channels(id) ON DELETE CASCADE
);
```

---

### F-04. SummarizeRssArticlesUseCase 카운팅 버그 수정

**목적:** succeeded / skipped / failed 3가지 결과를 정확히 분리

**변경 전 (버그):**
```kotlin
// id==null early return → 예외 없음 → succeeded++
summarizeArticle(article)
succeeded++
```

**변경 후 (수정):**
```kotlin
// summarizeArticle()이 ArticleSummarizeResult sealed class 반환
val result = summarizeArticle(article)
when (result) {
    is ArticleSummarizeResult.Succeeded -> succeeded++
    is ArticleSummarizeResult.Skipped   -> skipped++
    is ArticleSummarizeResult.Failed    -> failed++
}
```

**BatchResult 확장:**
```kotlin
data class BatchResult(
    val total: Int,
    val succeeded: Int,
    val skipped: Int,    // ← 신규 (id==null, blank content 등)
    val failed: Int,
)
```

---

### F-05. 관리자 UI — 소스별 스크래핑 설정 페이지

**목적:** 관리자가 소스별 셀렉터를 등록하고 즉시 테스트 가능하도록

**신규 화면:** `/dashboard/sources/scrape-config`

**주요 기능:**

| 기능 | 설명 |
|------|------|
| 셀렉터 등록/수정 | 소스별 `content_selector`, `exclude_selectors` 입력 |
| Paywall 설정 | `is_paywall` 토글 (ON 설정 시 스크래핑 스킵) |
| 테스트 스크래핑 | 셀렉터 적용 결과 즉시 미리보기 (추출된 본문 텍스트 표시) |
| 성공률 모니터링 | 소스별 `scrape_success_rate` 실시간 표시 |
| 수동 재시도 | 실패율 높은 소스 수동 재수집 트리거 |

---

### F-06. 관리자 UI — 콘텐츠 품질 대시보드

**목적:** 수집 품질 현황을 한눈에 파악

**신규 화면:** `/dashboard/content-quality`

**표시 지표:**

```
┌─────────────────────────────────────────────────────┐
│ 전문 수집 성공률           72.3%   ▲ 목표: 70%      │
│ 평균 content_length       1,842자  ▲ 목표: 1,000자  │
│ AI 요약 적용률 (RSS)       88.4%   ▼ 목표: 90%      │
│ Paywall 비율               15.2%   - (모니터링만)    │
│ 스크래핑 실패율             8.1%   ✅ 목표: ≤ 15%   │
└─────────────────────────────────────────────────────┘

[소스별 품질 현황]
소스명         | 성공률 | 평균길이 | content_source 분포
Bloomberg     |  0.0% | 182자   | PAYWALL 100%
연합뉴스       | 98.2% | 2,847자 | CONTENT_ENCODED 98%
MarketWatch   | 64.3% | 1,203자 | WEB_SCRAPED 64%, PAYWALL 36%
```

---

## 5. DB 스키마 변경 설계

### 5-1. channel_scrape_stats 테이블 신설 (V19)

```sql
-- V19__add_channel_scrape_stats.sql

CREATE TABLE channel_scrape_stats (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  channel_id  BIGINT      NOT NULL COMMENT 'channels.id FK',
  scraped_at  DATE        NOT NULL COMMENT '수집 날짜 (일별 집계)',
  attempts    INT         NOT NULL DEFAULT 0 COMMENT '스크래핑 시도 건수',
  successes   INT         NOT NULL DEFAULT 0 COMMENT '전문 수집 성공 건수 (WEB_SCRAPED + CONTENT_ENCODED)',
  created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_css_channel FOREIGN KEY (channel_id)
    REFERENCES channels(id) ON DELETE CASCADE,
  CONSTRAINT uq_css_channel_date UNIQUE (channel_id, scraped_at)
);

CREATE INDEX idx_css_channel ON channel_scrape_stats (channel_id);
CREATE INDEX idx_css_date ON channel_scrape_stats (scraped_at);
```

### 5-2. channel_scrape_configs 도메인 엔티티 및 Repository 추가

v1에서 테이블은 생성됐으나 도메인 레이어 구현이 없음.

```kotlin
// 신규: domain/channel/ChannelScrapeConfig.kt
data class ChannelScrapeConfig(
    val id: Long? = null,
    val channelId: Long,
    val contentSelector: String? = null,
    val excludeSelectors: String? = null,
    val requiresJs: Boolean = false,
    val isPaywall: Boolean = false,
    val scrapeSuccessRate: Double? = null,
    val lastTestedAt: Instant? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

// 신규: domain/channel/ChannelScrapeConfigRepository.kt
interface ChannelScrapeConfigRepository {
    fun findByChannelId(channelId: Long): ChannelScrapeConfig?
    fun save(config: ChannelScrapeConfig): ChannelScrapeConfig
    fun updateSuccessRate(channelId: Long, rate: Double)
}
```

### 5-3. ArticleSummarizeResult sealed class 신규

```kotlin
// application/article/usecase/SummarizeRssArticlesUseCase.kt
sealed class ArticleSummarizeResult {
    object Succeeded : ArticleSummarizeResult()
    data class Skipped(val reason: String) : ArticleSummarizeResult()
    data class Failed(val error: String) : ArticleSummarizeResult()
}

// BatchResult 확장
data class BatchResult(
    val total: Int,
    val succeeded: Int,
    val skipped: Int,   // ← 신규
    val failed: Int,
)
```

---

## 6. 소스별 셀렉터 수집 전략 (고도화)

### 6-1. resolveFullContent() 시그니처 변경

```kotlin
// 변경 전
private fun resolveFullContent(
    item: RssItem,
    rssDescription: String,
): Pair<String?, ContentSource>

// 변경 후
private fun resolveFullContent(
    item: RssItem,
    rssDescription: String,
    channelId: Long,    // ← 추가
): Pair<String?, ContentSource>
```

### 6-2. 전체 수집 로직 흐름

```kotlin
private fun resolveFullContent(
    item: RssItem,
    rssDescription: String,
    channelId: Long,
): Pair<String?, ContentSource> {

    // [Step 0] content:encoded 전문이 충분히 길면 즉시 반환 (변경 없음)
    val encodedContent = item.contentEncoded
    if (encodedContent != null && encodedContent.length >= MIN_FULL_CONTENT_LENGTH) {
        return encodedContent to ContentSource.CONTENT_ENCODED
    }

    // [Step 1] channel_scrape_configs 조회 (신규)
    val config = channelScrapeConfigRepository.findByChannelId(channelId)

    // [Step 2] is_paywall=true → 즉시 반환 (HTTP 요청 없음)
    if (config?.isPaywall == true) {
        log.debug("Paywall 소스 스킵 (DB 설정): channelId=$channelId")
        return null to ContentSource.PAYWALL
    }

    // [Step 3] URL 없으면 RSS_FEED fallback
    val url = item.link ?: return null to ContentSource.RSS_FEED

    // [Step 4] robots.txt 체크 (신규)
    if (!robotsTxtChecker.isAllowed(url)) {
        log.debug("robots.txt 차단: $url")
        return null to ContentSource.SCRAPE_FAILED
    }

    // [Step 5] 웹 스크래핑 (채널 셀렉터 우선 적용)
    return try {
        val scraped = extractArticleContent(url, config?.contentSelector, config?.excludeSelectors)
        when {
            scraped != null && scraped.length >= MIN_FULL_CONTENT_LENGTH ->
                scraped to ContentSource.WEB_SCRAPED
            scraped != null && isPaywallIndicator(scraped) ->
                null to ContentSource.PAYWALL
            else ->
                (encodedContent?.takeIf { it.isNotBlank() }) to ContentSource.RSS_FEED
        }
    } catch (e: Exception) {
        log.warn("웹 스크래핑 실패: $url — ${e.message}")
        null to ContentSource.SCRAPE_FAILED
    }
}
```

### 6-3. extractArticleContent() 시그니처 변경

```kotlin
// 변경 전
private fun extractArticleContent(url: String): String?

// 변경 후
private fun extractArticleContent(
    url: String,
    customSelector: String? = null,       // ← 채널별 CSS 셀렉터
    excludeSelectors: String? = null,     // ← 채널별 제외 셀렉터 (콤마 구분)
): String? {
    val doc = Jsoup.connect(url)
        .userAgent("Mozilla/5.0 (compatible; TeleNews Bot/1.0)")
        .timeout(SCRAPE_TIMEOUT_MS)
        .followRedirects(true)
        .maxBodySize(MAX_BODY_SIZE)
        .get()

    // 기본 노이즈 제거 + 채널별 제외 셀렉터 추가 적용
    doc.select(NOISE_SELECTORS).remove()
    if (!excludeSelectors.isNullOrBlank()) {
        doc.select(excludeSelectors).remove()
    }

    // 0순위: 채널별 커스텀 셀렉터 (신규)
    if (!customSelector.isNullOrBlank()) {
        extractTextFromElement(doc.selectFirst(customSelector))?.let { return it }
    }

    // 1순위~4순위: 기존 휴리스틱 (변경 없음)
    extractTextFromElement(doc.selectFirst("article"))?.let { return it }
    extractTextFromElement(doc.selectFirst("[itemprop=articleBody]"))?.let { return it }
    for (selector in BODY_SELECTORS) {
        extractTextFromElement(doc.selectFirst(selector))?.let { return it }
    }
    // ... 최장 <p> 집합 fallback
}
```

### 6-4. 주요 소스 셀렉터 초기 시드 데이터 (V19)

```sql
-- V19__add_channel_scrape_stats.sql (이어서)

-- 국내 주요 언론사 셀렉터 시드
INSERT INTO channel_scrape_configs (channel_id, content_selector, exclude_selectors, is_paywall)
SELECT c.id,
       CASE c.name
           WHEN '한국경제'  THEN '.article_view'
           WHEN '연합뉴스'  THEN '#articleWrap'
           WHEN '뉴시스'    THEN '.viewer'
           WHEN 'MoneyToday' THEN '#textBody'
           WHEN '조선비즈'  THEN '.article_body'
           WHEN '서울경제'  THEN '.article_view'
           WHEN '매일경제'  THEN '.art_txt'
           ELSE NULL
       END,
       '.related-article, .popular-article, .ad-area, .social-btn',
       FALSE
FROM channels c
WHERE c.source_type = 'NEWS_OUTLET'
  AND c.name IN ('한국경제', '연합뉴스', '뉴시스', 'MoneyToday', '조선비즈', '서울경제', '매일경제')
  AND NOT EXISTS (SELECT 1 FROM channel_scrape_configs csc WHERE csc.channel_id = c.id)
ON DUPLICATE KEY UPDATE content_selector = VALUES(content_selector);
```

---

## 7. 관리자 UI 설계

### 7-1. 백엔드 API (신규)

```
# 소스별 스크래핑 설정 관리
GET    /api/v1/admin/channels/{id}/scrape-config    # 스크래핑 설정 조회
PUT    /api/v1/admin/channels/{id}/scrape-config    # 스크래핑 설정 저장/수정
POST   /api/v1/admin/channels/{id}/test-scrape      # 테스트 스크래핑 실행

# 콘텐츠 품질 모니터링
GET    /api/v1/admin/content-quality/summary        # 전체 품질 요약 지표
GET    /api/v1/admin/content-quality/by-channel     # 소스별 품질 상세
POST   /api/v1/admin/content-quality/recalculate    # 성공률 수동 재계산 트리거
```

**테스트 스크래핑 응답 예시:**
```json
{
  "success": true,
  "data": {
    "url": "https://example.com/article/123",
    "selector": ".article_view",
    "extractedLength": 2847,
    "extractedPreview": "삼성전자가 올해 반도체 사업에 30조원을...",
    "contentSource": "WEB_SCRAPED",
    "elapsedMs": 1203
  }
}
```

### 7-2. 프론트엔드 페이지 구성

**소스 관리 페이지 확장 (`/dashboard/sources`)**

기존 소스 목록 테이블에 다음 컬럼 추가:
- `스크래핑 성공률` (진행바 형태, 빨강/노랑/초록 3단계)
- `Paywall` 뱃지
- `셀렉터 설정` 버튼 → 사이드 패널 열림

**셀렉터 설정 사이드 패널:**

```
┌─────────────────────────────────────────┐
│ 한국경제 스크래핑 설정                    │
├─────────────────────────────────────────┤
│ 유료 구독 소스 (Paywall)    [ ] ON/OFF  │
│                                         │
│ 본문 CSS 셀렉터                          │
│ [.article_view                        ] │
│                                         │
│ 제외 CSS 셀렉터 (콤마 구분)              │
│ [.related-article, .ad-area           ] │
│                                         │
│ [테스트 스크래핑] ──→ 결과 미리보기      │
│                                         │
│ 추출 결과: 2,847자                       │
│ "삼성전자가 올해 반도체 사업에 30조원..." │
│                                         │
│         [취소]  [저장]                  │
└─────────────────────────────────────────┘
```

**콘텐츠 품질 대시보드 (`/dashboard/content-quality`)**

```
요약 카드 4개:
  [전문 수집 성공률 72.3%]  [평균 본문 길이 1,842자]
  [AI 요약 적용률 88.4%]    [스크래핑 실패율 8.1%]

소스별 품질 테이블:
  소스명 | 성공률 | 평균길이 | 분포 | Paywall | 마지막수집
  ────────────────────────────────────────────────────
  연합뉴스  98% ████░  2,847자  CONTENT_ENCODED 98%  -   3분전
  Bloomberg  0% ░░░░░   182자   PAYWALL 100%        ✅  5분전
```

---

## 8. 비기능 요구사항

### 8-1. 성능

| 항목 | 요구사항 |
|------|---------|
| robots.txt 조회 | 도메인별 인메모리 캐시 (TTL 24시간), 캐시 히트 시 0ms |
| channel_scrape_configs 조회 | 수집 시작 전 전체 일괄 로드 (Map<channelId, Config>) → 건당 DB 조회 없음 |
| scrape_success_rate 배치 | 일 1회 (자정), 최근 30일 기간 기준 |
| 테스트 스크래핑 API | 응답 타임아웃 15초 (수동 테스트이므로 여유 있게) |

### 8-2. 안정성

- `robots.txt` 조회 실패 → 허용(true)으로 처리 (보수적, 수집 지속)
- `channel_scrape_configs` 조회 실패 → 기존 휴리스틱 fallback (수집 지속)
- `scrape_success_rate` 갱신 실패 → 로그 기록 후 무시 (수집 파이프라인 영향 없음)

### 8-3. 테스트

- `RobotsTxtChecker` 단위 테스트 (허용/차단 케이스, 캐시 TTL 검증)
- `resolveFullContent()` 단위 테스트 (channelId별 설정 적용, is_paywall 사전 차단)
- `BatchResult.skipped` 카운팅 정확성 Eval 테스트
- 관리자 테스트 스크래핑 API 통합 테스트

---

## 9. 마일스톤

### Phase E: channel_scrape_configs 활성화 (1주)

**목표:** DB 설정이 실제 수집에 반영되도록

- [ ] `ChannelScrapeConfig` 도메인 엔티티 + Repository 인터페이스 추가
- [ ] JPA 엔티티 + `ChannelScrapeConfigRepositoryImpl` 구현
- [ ] `CollectRssFeedsUseCase` 의존성에 `ChannelScrapeConfigRepository` 추가
- [ ] `resolveFullContent(item, rssDescription, channelId)` 시그니처 변경
  - `is_paywall=true` → 즉시 PAYWALL 반환 (HTTP 미호출)
  - `content_selector` → `extractArticleContent()` 커스텀 셀렉터 파라미터 전달
- [ ] `extractArticleContent(url, customSelector, excludeSelectors)` 시그니처 변경
- [ ] V19 마이그레이션 (`channel_scrape_stats` 테이블 + 소스별 셀렉터 시드)
- [ ] 수집 시작 시 전체 config Map 일괄 로드 (DB 쿼리 최소화)

**완료 기준:**
- Bloomberg 수집 시 HTTP 요청 0건 (is_paywall=true 사전 차단 확인)
- 한국경제 `.article_view` 셀렉터 적용 후 추출 성공률 향상
- 단위 테스트: `resolveFullContent()` channelId별 분기 검증

---

### Phase F: robots.txt 준수 + 성공률 갱신 (1주)

**목표:** 법적 안전성 확보 + 품질 지표 자동화

- [ ] `RobotsTxtChecker` 유틸리티 클래스 구현
  - 도메인별 파싱 + 인메모리 캐시 (TTL 24시간)
  - User-agent: `TeleNewsBot` + `*` 규칙 처리
  - 조회 실패 시 허용(true) fallback
- [ ] `extractArticleContent()` 호출 전 robots.txt 체크 연결
- [ ] `channel_scrape_stats` UPSERT (수집할 때마다 일자별 카운터 갱신)
- [ ] `UpdateScrapeSuccessRateUseCase` 구현 (배치: 일 1회 자정)
  - 최근 30일 `channel_scrape_stats` 집계 → `scrape_success_rate` 갱신
- [ ] 스케줄러에 성공률 갱신 배치 추가
- [ ] 단위 테스트: robots.txt 허용/차단/캐시 케이스

**완료 기준:**
- `scrape_success_rate` 컬럼이 NULL이 아닌 실제 값으로 채워짐
- robots.txt Disallow 경로는 스크래핑 스킵 확인

---

### Phase G: 카운팅 버그 수정 + BatchResult 확장 (3일)

**목표:** 배치 처리 결과 카운팅 정확성 확보

- [ ] `ArticleSummarizeResult` sealed class 도입
  - `Succeeded`, `Skipped(reason)`, `Failed(error)` 3종
- [ ] `summarizeArticle()` 반환 타입 `Unit → ArticleSummarizeResult`로 변경
  - `article.id == null` → `Skipped("id_null")` 반환
  - `inputText.isBlank()` → `Skipped("blank_content")` 반환
  - AI 요약 성공 → `Succeeded` 반환
  - 예외 발생 → 호출자(processDraftRssArticles)에서 `Failed` 처리
- [ ] `BatchResult`에 `skipped: Int` 필드 추가
- [ ] `processDraftRssArticles()` 루프 수정 (when 분기)
- [ ] 스케줄러 로그 메시지 수정: "성공=N건, 스킵=M건, 실패=K건"
- [ ] Eval 테스트 업데이트 (`NewsContentUpgradeEvalTest.kt`)

**완료 기준:**
- id==null 기사 → `BatchResult.skipped += 1`, `succeeded` 불변
- 빈 본문 기사 → `BatchResult.skipped += 1`
- 기존 44개 Eval 테스트 전부 통과

---

### Phase H: 관리자 UI (1~2주)

**목표:** 셀렉터 관리 + 품질 모니터링 UI 제공

- [ ] 백엔드: `AdminScrapeConfigController` (GET/PUT/POST 3개 API)
- [ ] 백엔드: `GetContentQualityUseCase` (전체 요약 + 소스별 상세)
- [ ] 백엔드: 테스트 스크래핑 API (즉시 실행 + 결과 반환)
- [ ] 프론트엔드: 소스 목록 테이블에 성공률 컬럼 + 셀렉터 설정 버튼 추가
- [ ] 프론트엔드: 셀렉터 설정 사이드 패널 (입력 + 테스트 미리보기)
- [ ] 프론트엔드: `/dashboard/content-quality` 품질 대시보드 페이지

**완료 기준:**
- 관리자가 UI에서 셀렉터 수정 후 테스트 스크래핑 결과 확인 가능
- 소스별 성공률, 평균 본문 길이, content_source 분포 확인 가능

---

## 10. 변경 이력

| 버전 | 날짜 | 내용 |
|------|------|------|
| v2.0.0 | 2026-04-14 | 최초 작성 — v1 미구현 기능 완성 PRD (Phase E~H) |
