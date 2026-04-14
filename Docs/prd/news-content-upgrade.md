# 📋 PRD: 뉴스 콘텐츠 전문 수집 고도화 (News Full Content Upgrade)

**버전**: v1.0.0  
**작성일**: 2026-04-14  
**최종 수정일**: 2026-04-14  
**작성자**: Product Team  
**상태**: 기획 검토(Planning Review)  
**상위 PRD**: [multi-source-investment-insight-prd.md](./multi-source-investment-insight-prd.md)  
**검토 예정일**: 2026-04-21

---

## 목차

1. [배경 및 문제 정의](#1-배경-및-문제-정의)
2. [현재 상태 분석 (As-Is)](#2-현재-상태-분석-as-is)
3. [목표 상태 (To-Be)](#3-목표-상태-to-be)
4. [사용자 문제 시나리오](#4-사용자-문제-시나리오)
5. [핵심 기능 정의](#5-핵심-기능-정의)
6. [DB 스키마 변경 설계](#6-db-스키마-변경-설계)
7. [콘텐츠 수집 파이프라인 설계](#7-콘텐츠-수집-파이프라인-설계)
8. [소스별 전문 수집 전략](#8-소스별-전문-수집-전략)
9. [AI 요약 파이프라인 연동](#9-ai-요약-파이프라인-연동)
10. [비기능 요구사항](#10-비기능-요구사항)
11. [마일스톤](#11-마일스톤)
12. [변경 이력](#12-변경-이력)

---

## 1. 배경 및 문제 정의

### 1-1. 핵심 문제

TeleNews는 RSS 피드를 통해 국내외 주요 뉴스 소스 19개를 수집하고 있다. 그러나 대다수 언론사는 RSS에서 기사 전문(full content)을 제공하지 않고 **도입부 요약(description)** 또는 **일부 발췌문**만 제공한다.

현재 사용자가 실제로 보게 되는 콘텐츠:

> "The S&P 500 rose 3.6 percent, its biggest weekly gain since last year. Investors are bracing for developments in peace talks between the United States and Iran, set for the weekend."

이것은 RSS의 `<description>` 태그에 담긴 **2~3줄 요약문**이며, 실제 기사는 훨씬 더 많은 내용(시장 동향, 배경 분석, 전문가 의견, 개별 섹터별 영향 등)을 담고 있다.

### 1-2. 문제가 발생하는 이유

| 문제 | 원인 |
|------|------|
| RSS description이 짧음 | 대부분의 언론사가 RSS에서 전문 노출 안 함 (트래픽 유도 목적) |
| 200자 임계값 스크래핑 로직 미흡 | 현재 200자 미만일 때만 링크 스크래핑 시도 → 200자 넘는 짧은 요약문은 "충분하다"고 판단해 스킵 |
| 스크래핑 성공률 불안정 | 언론사별 HTML 구조가 상이해 본문 추출 실패 케이스 존재 |
| DB에 구분 없이 저장 | RSS 요약인지 스크래핑 전문인지 `original_content` 하나에 혼재 |
| AI 요약 미연동 | RSS 기사에 대한 AI 요약 파이프라인 미연결 → `summary` 필드가 비어있음 |

### 1-3. 비즈니스 영향

- **뉴스 카드 정보 빈곤**: 사용자가 카드에서 보는 내용이 원문과 거의 동일 → 상세 페이지 진입 유인 없음
- **AI 요약 품질 저하**: 짧은 RSS description으로 AI 요약을 하면 요약이 원문을 넘지 못함
- **투자 인사이트 정확도 하락**: 종목 태깅, 감성 분석, 중요도 계산이 부분적 정보 기반으로 이뤄짐
- **검색 품질 저하**: `keywords`, `category` 분류 기반이 얕아 검색 정확도 낮음

---

## 2. 현재 상태 분석 (As-Is)

### 2-1. 현재 콘텐츠 수집 흐름

```
RSS 피드 수집
    ↓
content:encoded 있으면 사용 (없으면 description 사용)
    ↓
HTML → 평문 변환 (stripHtmlToText)
    ↓
[평문 길이 < 200자] → 링크 스크래핑 시도
[평문 길이 ≥ 200자] → 그냥 저장 (문제!)
    ↓
Article.createFromRss() 저장:
  - originalContent = 위에서 정한 텍스트 (짧을 수 있음)
  - summary = "" (빈 문자열)
  - status = DRAFT
    ↓
[AI 요약 없음 — ProcessArticleUseCase는 텔레그램만 처리]
    ↓
큐레이션 후 PUBLISHED
```

### 2-2. 현재 DB 상태

```sql
-- articles 테이블 현행
articles (
  id,
  title,
  summary,           -- RSS 기사는 항상 "" (비어있음)
  original_content,  -- RSS description 또는 부분 스크래핑 결과 혼재
  original_url,
  ...
)
```

**현재 `original_content`에는 다음이 섞여 있음:**
- RSS `<description>` 태그의 짧은 요약 (가장 많음)
- RSS `<content:encoded>`의 HTML 전문 → 평문 변환본 (일부 소스)
- 200자 미만일 때 스크래핑한 본문 (일부 케이스)

**어떤 유형으로 저장됐는지 추적 불가.**

### 2-3. 소스별 RSS 콘텐츠 제공 현황 분석

| 소스 유형 | RSS 제공 수준 | 현재 문제 |
|-----------|-------------|-----------|
| 한국 주요 언론 (한국경제, 연합뉴스 등) | `<description>` 요약 200~500자 | 200자 임계값 초과로 스크래핑 미실행 |
| 해외 언론 (Bloomberg, MarketWatch 등) | `<description>` 50~200자 | 일부 스크래핑 시도하나 paywall 문제 |
| MoneyToday, 뉴시스 등 경제지 | `<content:encoded>` 또는 `<description>` 혼합 | 전문 수집 가능하나 HTML 파싱 불안정 |
| 텔레그램 채널 | 메시지 원문 전체 | 문제 없음 (별도 파이프라인) |

---

## 3. 목표 상태 (To-Be)

### 3-1. 핵심 개선 방향

```
RSS 피드 수집
    ↓
[1단계] 피드 파싱: rss_description 저장 (기존 description)
    ↓
[2단계] Full Content 수집 시도 (새로운 단계)
  - content:encoded 전문이 있으면 우선 사용
  - 없거나 품질 불충분 → 원문 URL 스크래핑
  - 스크래핑 실패 / paywall → rss_description으로 fallback
    ↓
[3단계] DB 저장 (구분 저장)
  - rss_description: RSS에서 온 원본 요약
  - full_content: 실제 수집된 전문
  - content_source: 어디서 왔는지 출처 기록
    ↓
[4단계] AI 요약 파이프라인 연동 (RSS도 포함)
  - full_content 기반으로 AI 요약 실행
  - summary, keywords, importanceScore, sentiment 생성
    ↓
큐레이션 후 PUBLISHED
```

### 3-2. 기대 효과

| 지표 | 현재 | 목표 |
|------|------|------|
| 기사 전문 수집률 | ~20% (content:encoded 제공 소스만) | ≥ 70% |
| AI 요약 적용률 (RSS) | 0% | ≥ 90% |
| 평균 `original_content` 길이 | ~300자 | ≥ 1,500자 |
| 투자 키워드 추출 정확도 | 낮음 (부분 텍스트 기반) | 높음 (전문 기반) |
| 감성 분석 신뢰도 | 낮음 | 높음 |

---

## 4. 사용자 문제 시나리오

### 시나리오 A: 투자자 이용 케이스

**현재 (문제):**
> 박투자씨가 S&P 500 관련 기사 카드를 보니 "The S&P 500 rose 3.6 percent, its biggest weekly gain since last year..." 2줄만 보인다. AI 요약도 비어있고, 키워드도 없다. 원문 링크로 이동하니 영문 페이월이 나온다.

**개선 후:**
> S&P 500 관련 기사 카드에 "지난주 S&P 500이 3.6% 상승하며 연간 최대 주간 상승률을 기록했습니다. 미-이란 평화 협상 기대감과 함께 기술주 중심으로 반등..."이라는 AI 요약과 함께 `[S&P 500] [미국 주식] [이란]` 키워드가 표시된다.

### 시나리오 B: 관리자 큐레이션 케이스

**현재 (문제):**
> 관리자가 REVIEW_PENDING 기사를 검토할 때 `summary`가 비어있어 본문 전체를 읽어야 한다. 그 본문도 2~3줄짜리 RSS 요약이라 기사 가치를 판단하기 어렵다.

**개선 후:**
> 관리자 큐레이션 화면에서 AI 요약(3~5문장), 중요도 점수(0.82), 감성(POSITIVE), 키워드([연준] [금리인하] [주가 상승])를 한눈에 보고 빠르게 발행 여부 결정.

---

## 5. 핵심 기능 정의

### F-01. 뉴스 전문 수집 엔진 고도화

**목적:** RSS `<description>`에 의존하지 않고 기사 전문을 안정적으로 수집

**동작 방식:**

```
우선순위 1: RSS <content:encoded> 전문 (길이 ≥ 500자 AND 고품질 판정)
우선순위 2: 원문 URL 웹 스크래핑 (Jsoup 기반 본문 추출 고도화)
우선순위 3: RSS <description> (fallback)
```

**품질 판정 기준:**

| 기준 | 통과 조건 |
|------|----------|
| 최소 길이 | ≥ 500자 (현재 200자 → 상향) |
| 광고/네비게이션 비율 | 본문 대비 ≤ 20% |
| 한국어/영어 텍스트 비율 | ≥ 60% |
| 반복 문자열 | 반복 패턴 없음 |

**Jsoup 본문 추출 셀렉터 전략:**

언론사별 알려진 CSS 셀렉터를 우선 적용하고, 실패 시 범용 휴리스틱 추출:

```
1순위: 언론사별 등록 셀렉터 (channels.scrape_selector 컬럼 활용)
2순위: 범용 시맨틱 태그 추출 (article, main, [role=main])
3순위: 최장 텍스트 블록 추출 (가장 긴 <p> 집합)
4순위: RSS description fallback
```

**실패 처리:**
- Paywall 감지 시: `content_source = PAYWALL`, rss_description만 저장
- 스크래핑 오류 시: `content_source = SCRAPE_FAILED`, rss_description으로 fallback
- 타임아웃(10초): 재시도 1회 후 fallback

---

### F-02. DB 콘텐츠 출처 구분 저장

**목적:** 어떤 경로로 수집된 콘텐츠인지 추적 가능하게 함 (품질 관리, 디버깅, 개선 지표)

**변경 사항:**

```sql
-- articles 테이블에 추가되는 컬럼
rss_description    TEXT          -- RSS 피드 원본 description/요약
full_content       LONGTEXT      -- 수집된 전문 (스크래핑 또는 content:encoded)
content_source     VARCHAR(30)   -- RSS_FEED / WEB_SCRAPED / CONTENT_ENCODED / PAYWALL / SCRAPE_FAILED
content_length     INT           -- full_content 길이 (품질 지표)
```

**기존 `original_content` 처리:**
- `original_content`는 **AI 요약에 실제로 사용되는 최종 본문**을 담음
- 우선순위: `full_content` → `rss_description`
- 기존 데이터는 마이그레이션 시 `content_source = LEGACY`로 표시

---

### F-03. RSS 기사 AI 요약 파이프라인 연동

**목적:** RSS로 수집된 기사에도 텔레그램처럼 AI 요약 적용

**현재 문제:**
- `ProcessArticleUseCase`는 `RawMessage` (텔레그램) 기반
- RSS 기사는 `Article`로 직접 저장되어 AI 처리 누락

**개선 방향:**

```
CollectRssFeedsUseCase
    ↓ 기사 저장 (DRAFT)
    ↓
[새로운 단계] RssArticleSummarizeUseCase 트리거
    ↓
  - full_content 기반 AI 요약 요청
  - content_type = NEWS → NEWS 전용 프롬프트 사용
  - 결과: summary, keywords, importanceScore, sentiment, stockTags
    ↓
Article 업데이트 (SUMMARIZED 상태 전환)
    ↓
ClassifyArticleUseCase → category 분류
    ↓
REVIEW_PENDING (큐레이션 대기)
```

**AI 요약 입력 구성:**

```
[입력] = title + "\n\n" + full_content (최대 4,000자로 트림)

[시스템 프롬프트]
당신은 투자 뉴스 분석가입니다.
다음 뉴스 기사를 분석하여 투자자에게 유용한 인사이트를 추출하세요.

[출력 JSON 스키마]
{
  "title": "정제된 제목",
  "summary": "3~5문장 핵심 요약 (한국어로 번역 포함)",
  "keywords": ["키워드1", ...],
  "category": "ECONOMY | TECH | ...",
  "importanceScore": 0.0~1.0,
  "sentiment": "POSITIVE | NEUTRAL | NEGATIVE",
  "stockTags": [{ "stockCode": "...", "stockName": "...", "relevanceScore": 0.0~1.0 }]
}
```

**주요 개선점:**
- 영문 기사도 **한국어 요약**으로 변환 (투자자 친화적)
- `importanceScore`가 full_content 기반으로 더 정확한 판단 가능
- `stockTags` 추출 정확도 향상 (전문에서 종목명/코드 등장 맥락 파악)

---

### F-04. 언론사별 스크래핑 셀렉터 관리

**목적:** 언론사마다 다른 HTML 구조에 맞는 CSS 셀렉터를 등록해 전문 추출 성공률 높임

**관리 위치:** `channels` 테이블 또는 별도 `channel_scrape_configs` 테이블

**필드:**

```sql
channel_scrape_configs (
  channel_id        BIGINT      -- FK channels.id
  content_selector  VARCHAR(500) -- 본문 추출 CSS 셀렉터 (예: "article.article-content p")
  exclude_selectors VARCHAR(500) -- 제외 셀렉터 (광고, 관련기사 등)
  requires_js       BOOLEAN     -- JavaScript 렌더링 필요 여부
  is_paywall        BOOLEAN     -- 유료 구독 필요 여부
  scrape_success_rate DECIMAL(5,2) -- 최근 30일 스크래핑 성공률 (자동 갱신)
  updated_at        TIMESTAMP
)
```

**관리자 UI 요구사항:**
- 소스 관리 탭에서 스크래핑 셀렉터 입력/수정
- "테스트 스크래핑" 버튼으로 즉시 결과 확인
- 소스별 성공률 모니터링 대시보드

---

### F-05. 콘텐츠 품질 모니터링

**목적:** 수집된 콘텐츠 품질을 추적하고 개선 포인트를 파악

**모니터링 지표:**

| 지표 | 측정 방법 | 임계값 |
|------|----------|--------|
| 전문 수집 성공률 | `content_source IN (WEB_SCRAPED, CONTENT_ENCODED)` 비율 | ≥ 70% |
| 평균 콘텐츠 길이 | AVG(`content_length`) by channel | ≥ 1,000자 |
| AI 요약 성공률 | `summary != ''` 비율 | ≥ 90% |
| paywall 비율 | `content_source = PAYWALL` 비율 | 모니터링만 |
| 스크래핑 실패율 | `content_source = SCRAPE_FAILED` 비율 | ≤ 15% |

**어드민 대시보드 노출:**
- 소스별 콘텐츠 품질 현황 테이블
- 성공률 낮은 소스 자동 알림

---

## 6. DB 스키마 변경 설계

### 6-1. articles 테이블 변경

```sql
-- V18__articles_full_content_upgrade.sql

ALTER TABLE articles
  ADD COLUMN rss_description TEXT NULL COMMENT 'RSS 피드 원본 description/요약'
    AFTER original_content,
  ADD COLUMN full_content LONGTEXT NULL COMMENT '수집된 전문 (스크래핑 또는 content:encoded)'
    AFTER rss_description,
  ADD COLUMN content_source VARCHAR(30) NOT NULL DEFAULT 'LEGACY'
    COMMENT 'RSS_FEED / CONTENT_ENCODED / WEB_SCRAPED / PAYWALL / SCRAPE_FAILED / LEGACY'
    AFTER full_content,
  ADD COLUMN content_length INT NOT NULL DEFAULT 0
    COMMENT '전문 글자 수 (품질 지표)'
    AFTER content_source;

-- 인덱스 추가
CREATE INDEX idx_articles_content_source ON articles (content_source);
CREATE INDEX idx_articles_content_length ON articles (content_length);
```

**컬럼 역할 재정의:**

| 컬럼 | 역할 | 변경 내용 |
|------|------|----------|
| `rss_description` | RSS 원본 요약 (새 컬럼) | 신규 추가 |
| `full_content` | 스크래핑/전문 수집 결과 (새 컬럼) | 신규 추가 |
| `content_source` | 콘텐츠 출처 구분 (새 컬럼) | 신규 추가 |
| `content_length` | 전문 글자 수 (새 컬럼) | 신규 추가 |
| `original_content` | **AI 처리에 사용되는 최종 본문** | 역할 명확화 (full_content 없으면 rss_description) |
| `summary` | AI 생성 요약 | RSS 기사도 채워짐 (개선) |

### 6-2. channel_scrape_configs 테이블 추가

```sql
-- V18__articles_full_content_upgrade.sql (이어서)

CREATE TABLE channel_scrape_configs (
  id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
  channel_id          BIGINT NOT NULL,
  content_selector    VARCHAR(500) NULL COMMENT '본문 CSS 셀렉터',
  exclude_selectors   VARCHAR(1000) NULL COMMENT '제외 CSS 셀렉터 (콤마 구분)',
  requires_js         BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'JS 렌더링 필요 여부',
  is_paywall          BOOLEAN NOT NULL DEFAULT FALSE COMMENT '유료 구독 여부',
  scrape_success_rate DECIMAL(5,2) NULL COMMENT '최근 30일 성공률 (자동 갱신)',
  last_tested_at      TIMESTAMP NULL COMMENT '마지막 테스트 실행 시각',
  created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_channel_scrape_configs_channel FOREIGN KEY (channel_id)
    REFERENCES channels (id) ON DELETE CASCADE,
  CONSTRAINT uq_channel_scrape_configs_channel UNIQUE (channel_id)
);

CREATE INDEX idx_channel_scrape_configs_channel ON channel_scrape_configs (channel_id);
```

### 6-3. 기존 데이터 마이그레이션 전략

```sql
-- 기존 original_content를 rss_description으로 복사
-- content_source = LEGACY 로 마킹
UPDATE articles
SET rss_description = original_content,
    content_source  = 'LEGACY',
    content_length  = CHAR_LENGTH(original_content)
WHERE content_source = 'LEGACY';
```

**마이그레이션 주의사항:**
- 기존 `original_content`는 **삭제하지 않음** (하위 호환성 유지)
- 신규 수집 기사부터 새로운 컬럼 구조 적용
- 기존 기사 재수집은 별도 배치 작업으로 처리 (선택적)

### 6-4. ContentSource 도메인 Enum

```kotlin
enum class ContentSource {
  RSS_FEED,          // RSS description만 사용 (짧음)
  CONTENT_ENCODED,   // RSS content:encoded 전문 (고품질)
  WEB_SCRAPED,       // 원문 URL 스크래핑 성공
  PAYWALL,           // 유료 구독 필요 (접근 불가)
  SCRAPE_FAILED,     // 스크래핑 실패 (fallback to RSS)
  LEGACY,            // 기존 데이터 (구분 불가)
}
```

---

## 7. 콘텐츠 수집 파이프라인 설계

### 7-1. 전체 흐름 (개선 후)

```
[RSS 피드 수집] (기존 동일)
    ↓
[피드 파싱] 
  - title, link, author, thumbnail 추출
  - <content:encoded> 또는 <description> 추출 → rss_description 저장
    ↓
[전문 수집 시도 — 신규]
  ① content:encoded가 있고 길이 ≥ 500자 → ContentSource.CONTENT_ENCODED
  ② link URL 스크래핑 시도 (채널별 셀렉터 우선, 없으면 범용 휴리스틱)
     - 성공 (≥ 500자) → ContentSource.WEB_SCRAPED
     - paywall 감지 → ContentSource.PAYWALL
     - 오류/타임아웃 → ContentSource.SCRAPE_FAILED
  ③ 모두 실패 → ContentSource.RSS_FEED (rss_description 사용)
    ↓
[original_content 결정]
  - full_content가 있으면 → original_content = full_content
  - 없으면 → original_content = rss_description
    ↓
[Article 저장 — DRAFT]
  new fields: rss_description, full_content, content_source, content_length
    ↓
[AI 요약 요청 — 신규 연동]
  - original_content 기반
  - 4,000자 초과 시 트림 (앞부분 우선)
  - 실패 시 재시도 1회, 이후 DRAFT 유지
    ↓
[SUMMARIZED 상태 전환]
  - summary, keywords, importanceScore, sentiment, stockTags 업데이트
    ↓
[자동 분류 실행]
  - ClassifyArticleUseCase → category 업데이트
    ↓
[REVIEW_PENDING]
```

### 7-2. 비동기 처리 설계

전문 수집과 AI 요약은 기사 저장과 분리하여 비동기로 처리한다.

```
[동기] 피드 파싱 → rss_description 저장 → DRAFT
    ↓ 비동기 이벤트 발행
[비동기 워커] 전문 수집 → AI 요약 → SUMMARIZED → 분류 → REVIEW_PENDING
```

**이유:**
- 전문 스크래핑은 외부 HTTP 요청 → 느릴 수 있음 (평균 2~5초)
- OpenAI API 호출 → 외부 의존성 (오류 독립성)
- RSS 수집 Job의 응답 시간 보장 필요

**동시성 제어:**
- `RssArticleSummarizeWorker` — Spring `@Async` 기반
- 동시 처리 스레드: 최대 5개 (스크래핑 부하 고려)
- 재시도: 최대 2회 (지수 백오프 1초 → 2초)

### 7-3. Paywall 감지 로직

```kotlin
fun isPaywall(document: Document, url: String): Boolean {
  // 1. URL 패턴 기반 (Bloomberg, FT, WSJ 등 알려진 유료 도메인)
  val knownPaywallDomains = setOf("bloomberg.com", "ft.com", "wsj.com", "economist.com")
  if (knownPaywallDomains.any { url.contains(it) }) return true

  // 2. HTML 키워드 기반
  val paywallKeywords = listOf("subscribe", "subscription", "premium", "paywall",
                               "구독", "유료", "프리미엄", "로그인이 필요")
  val bodyText = document.body()?.text()?.lowercase() ?: return false
  val hasPaywallKeyword = paywallKeywords.any { bodyText.contains(it) }

  // 3. 본문 길이 기반 (스크래핑 결과가 200자 미만 + paywall 키워드 존재)
  val extractedLength = extractMainContent(document).length
  return hasPaywallKeyword && extractedLength < 200
}
```

### 7-4. 범용 본문 추출 휴리스틱

채널별 셀렉터가 없을 때 적용:

```kotlin
fun extractArticleContent(document: Document): String {
  // 1순위: <article> 태그
  val article = document.selectFirst("article")
  if (article != null && article.text().length >= 500) return article.text()

  // 2순위: role=main 또는 id=main
  val main = document.selectFirst("[role=main], #main, #content, #article")
  if (main != null && main.text().length >= 500) return main.text()

  // 3순위: 가장 긴 <p> 그룹 (본문 추정)
  val paragraphs = document.select("p")
    .filter { it.text().length > 50 }  // 짧은 단락 제외
    .sortedByDescending { it.text().length }
  val topParagraphs = paragraphs.take(20).joinToString("\n\n") { it.text() }
  if (topParagraphs.length >= 300) return topParagraphs

  // 4순위: body 전체 텍스트 (마지막 수단)
  return document.body()?.text() ?: ""
}
```

---

## 8. 소스별 전문 수집 전략

### 8-1. 국내 주요 소스

| 소스 | 전문 수집 방식 | 예상 성공률 | 비고 |
|------|-------------|------------|------|
| 한국경제 | 웹 스크래핑 (article.article-body) | 높음 | |
| 연합뉴스 | `<content:encoded>` 전문 제공 | 매우 높음 | 별도 스크래핑 불필요 |
| 뉴시스 | 웹 스크래핑 | 높음 | |
| MoneyToday | `<content:encoded>` 또는 스크래핑 | 높음 | |
| 조선비즈 | 웹 스크래핑 | 중간 | 로그인 필요 케이스 있음 |
| 서울경제 | 웹 스크래핑 | 중간 | |

### 8-2. 해외 주요 소스

| 소스 | 전문 수집 방식 | 예상 성공률 | 비고 |
|------|-------------|------------|------|
| Bloomberg | RSS description만 | 낮음 | 유료 구독 (paywall) |
| MarketWatch | 웹 스크래핑 | 중간 | 일부 기사 paywall |
| Reuters | `<content:encoded>` 또는 스크래핑 | 높음 | |
| CNBC | 웹 스크래핑 | 높음 | |
| Investing.com | 웹 스크래핑 | 높음 | |

### 8-3. Paywall 소스 대응 전략

Bloomberg 등 유료 소스는 전문 수집이 불가하지만, 다음 방식으로 가치를 극대화:
- RSS description을 기반으로 AI 요약 (짧더라도 핵심 정보 추출)
- `content_source = PAYWALL` 표시 → 카드 UI에 "구독 필요" 배지 표시
- 제목 + description만으로도 종목 태깅, 감성 분석 수행
- 원문 링크를 명확히 제공 (외부 이동 유도)

---

## 9. AI 요약 파이프라인 연동

### 9-1. RssArticleSummarizeUseCase 설계

```kotlin
class RssArticleSummarizeUseCase(
  private val articleRepository: ArticleRepository,
  private val aiSummarizer: AiSummarizerPort,
  private val classifyArticleUseCase: ClassifyArticleUseCase,
) {
  @Async
  suspend fun execute(articleId: ArticleId) {
    val article = articleRepository.findById(articleId)
      ?: return

    // 이미 요약된 기사 스킵
    if (article.status != ArticleStatus.DRAFT) return

    // AI 요약 실행
    val inputContent = buildAiInput(article)
    val result = aiSummarizer.summarize(inputContent, article.contentType)

    // 기사 업데이트
    val summarized = article.summarize(
      summary = result.summary,
      keywords = result.keywords,
      importanceScore = result.importanceScore,
      sentiment = result.sentiment,
    )
    articleRepository.save(summarized)

    // 분류 실행 → REVIEW_PENDING으로 전환
    classifyArticleUseCase.classifyAndTransition(articleId)
  }

  private fun buildAiInput(article: Article): String {
    val content = article.originalContent.take(4000)  // 4,000자 제한
    return "${article.title}\n\n$content"
  }
}
```

### 9-2. 영문 기사 한국어 요약 처리

영문 기사가 포함된 경우 AI 프롬프트에 한국어 번역 지시 추가:

```
[시스템 프롬프트 추가]
만약 뉴스 본문이 영어인 경우, 반드시 한국어로 요약하세요.
제목(title)은 한국어로 번역하되, 고유명사(기업명, 지수명 등)는 원문 유지.
```

### 9-3. AI 호출 속도 제한 (Rate Limiting)

- OpenAI GPT-4o-mini: 분당 최대 500 요청 (기본 한도)
- RSS 수집 시 기사 50~200개 동시 생성 가능 → 큐 처리 필요
- **처리 전략**: 수집 직후 즉시 요약이 아닌, 주기적 배치 처리

```
[배치 스케줄]
- 주기: 2분마다 실행 (기존 ProcessArticleUseCase와 동일 주기)
- 대상: status = DRAFT AND content_type = NEWS AND source_type = NEWS_OUTLET
- 배치 크기: 최대 20건/회
- 재시도: 실패 시 1회, 이후 DRAFT 유지 (다음 배치에서 재처리)
```

---

## 10. 비기능 요구사항

### 10-1. 성능

| 항목 | 요구사항 |
|------|---------|
| 전문 스크래핑 타임아웃 | 단건 최대 10초 |
| 전문 스크래핑 동시 실행 | 최대 5개 병렬 |
| AI 요약 타임아웃 | 최대 30초 (기존 동일) |
| AI 요약 배치 처리 | 20건/2분 (분당 10건) |
| RSS 수집 전체 시간 | 10분 이내 (기존 동일) |

### 10-2. 안정성

- 전문 수집 실패가 RSS 수집 파이프라인 전체에 영향 없음 (독립적 비동기)
- AI 요약 실패 시 기사는 DRAFT 유지 → 다음 배치에서 재처리
- 스크래핑 오류 로그 기록 → 소스별 실패 패턴 분석 가능

### 10-3. 확장성

- `channel_scrape_configs`로 소스별 설정 유연하게 관리
- 새 소스 추가 시 관리자 UI에서 셀렉터만 등록하면 즉시 적용
- 향후 Playwright 기반 JS 렌더링 스크래핑 대응 가능 (`requires_js` 컬럼)

### 10-4. 법적/윤리적 고려사항

- `robots.txt` 준수: 스크래핑 전 robots.txt 확인 및 허용된 경로만 접근
- 요청 간격: 소스당 최소 1초 간격 (서버 부하 방지)
- User-Agent: `TeleNews/1.0 (+https://telenews.io/bot)` 명시
- Paywall 콘텐츠: 로그인/쿠키 우회 시도 금지

---

## 11. 마일스톤

### Phase A: DB 스키마 + 콘텐츠 구분 저장 (1주)

**목표**: 콘텐츠 출처 추적 가능한 구조 확립

- [ ] V18 마이그레이션 (articles 컬럼 추가 + channel_scrape_configs 테이블)
- [ ] ContentSource 도메인 Enum 추가
- [ ] Article 도메인 엔티티 필드 확장 (rssDescription, fullContent, contentSource, contentLength)
- [ ] JPA 엔티티 + Repository 업데이트
- [ ] CollectRssFeedsUseCase: 기존 200자 임계값 로직 제거 → 새 콘텐츠 수집 전략 적용
- [ ] 기존 데이터 LEGACY 마킹 마이그레이션

**완료 기준:**
- 신규 수집 기사에 `content_source` 정상 기록
- `rss_description` / `full_content` 구분 저장 확인
- 전문 수집 성공률 모니터링 가능

---

### Phase B: 전문 수집 엔진 고도화 (1~2주)

**목표**: 전문 수집률 70% 이상 달성

- [ ] `ArticleContentScraperService`: 범용 본문 추출 로직 구현
- [ ] `channel_scrape_configs` 기반 소스별 셀렉터 적용
- [ ] Paywall 감지 로직 구현
- [ ] 주요 소스별 셀렉터 등록 (국내 10개, 해외 5개)
- [ ] robots.txt 준수 체크 유틸리티
- [ ] 관리자 UI: 소스별 스크래핑 설정 + 테스트 버튼
- [ ] 소스별 성공률 자동 갱신 배치

**완료 기준:**
- 전문 수집 성공률 ≥ 70%
- 평균 `content_length` ≥ 1,000자
- Paywall 소스 정확 감지 ≥ 95%

---

### Phase C: RSS AI 요약 파이프라인 연동 (1주)

**목표**: RSS 기사도 AI 요약 100% 적용

- [ ] `RssArticleSummarizeUseCase` 구현
- [ ] `RssArticleSummarizeWorker` (비동기 배치, 20건/2분)
- [ ] ProcessArticleUseCase 범용화 (RawMessage + Article 모두 처리 가능하도록)
- [ ] 영문 기사 한국어 요약 프롬프트 추가
- [ ] AI 요약 실패 재처리 로직
- [ ] 스케줄러 통합 (ScrapingScheduler에 RSS 요약 배치 추가)

**완료 기준:**
- RSS 기사 AI 요약 적용률 ≥ 90%
- 영문 기사 한국어 요약 정상 동작
- `summary` 필드 빈 기사 ≤ 10%

---

### Phase D: 모니터링 + 관리자 UI (0.5주)

**목표**: 콘텐츠 품질 가시화 및 관리 편의성 향상

- [ ] 어드민 대시보드: 소스별 콘텐츠 품질 현황
- [ ] `content_source` 분포 차트
- [ ] `scrape_success_rate` 자동 갱신
- [ ] 품질 임계값 미달 소스 알림

---

## 12. 변경 이력

| 버전 | 날짜 | 내용 |
|------|------|------|
| v1.0.0 | 2026-04-14 | 최초 작성 (RSS 전문 수집 고도화 PRD) |
