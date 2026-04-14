# 뉴스 콘텐츠 전문 수집 고도화 — Eval Cases

**작성일**: 2026-04-14  
**관련 PRD**: [news-content-upgrade.md](../Docs/prd/news-content-upgrade.md)

---

## 목차

1. [전문 수집 전략 — ContentSource 결정](#1-전문-수집-전략--contentsource-결정)
2. [DB 저장 구조 검증](#2-db-저장-구조-검증)
3. [RSS AI 요약 파이프라인](#3-rss-ai-요약-파이프라인)
4. [AI 프롬프트 품질 검증](#4-ai-프롬프트-품질-검증)
5. [Paywall 감지](#5-paywall-감지)
6. [오류 및 Fallback 처리](#6-오류-및-fallback-처리)
7. [배치 처리 및 스케줄러](#7-배치-처리-및-스케줄러)
8. [기존 기능 하위 호환성](#8-기존-기능-하위-호환성)
9. [Edge Cases](#9-edge-cases)

---

## 1. 전문 수집 전략 — ContentSource 결정

### Case 1: content:encoded 전문이 충분히 길면 CONTENT_ENCODED

**Input**: RSS 피드 파싱 결과
- `<content:encoded>` 태그 존재
- 평문 변환 후 길이: 1,200자
- `<description>` 태그: 200자 요약

**Expected Output**:
- `contentSource` = `CONTENT_ENCODED`
- `fullContent` = content:encoded 평문 변환본 (1,200자)
- `rssDescription` = description 평문 (200자)
- `originalContent` = fullContent (1,200자)
- 웹 스크래핑 HTTP 요청 없음 (불필요)

---

### Case 2: content:encoded가 짧으면 웹 스크래핑으로 전환

**Input**: RSS 피드 파싱 결과
- `<content:encoded>` 태그 존재하나 평문 변환 후 300자 (임계값 500자 미달)
- 링크 URL: `https://example-news.com/article/123`
- 웹 스크래핑 결과: 2,400자 전문

**Expected Output**:
- `contentSource` = `WEB_SCRAPED`
- `fullContent` = 스크래핑된 2,400자 전문
- `rssDescription` = content:encoded 변환본 300자 (원본 보존)
- `originalContent` = fullContent (2,400자)
- 웹 스크래핑 1회 실행됨

---

### Case 3: content:encoded 없고 웹 스크래핑 성공 → WEB_SCRAPED

**Input**: RSS 피드 파싱 결과
- `<content:encoded>` 태그 없음
- `<description>` 250자 요약만 있음
- 웹 스크래핑 결과: 1,800자

**Expected Output**:
- `contentSource` = `WEB_SCRAPED`
- `fullContent` = 1,800자 전문
- `rssDescription` = description 250자
- `originalContent` = fullContent (1,800자)
- `contentLength` = 1800

---

### Case 4: content:encoded 없고 웹 스크래핑도 짧음 → RSS_FEED

**Input**: RSS 피드 파싱 결과
- `<content:encoded>` 없음
- `<description>` 350자 요약
- 웹 스크래핑 결과: 420자 (MIN_FULL_CONTENT_LENGTH=500자 미달)

**Expected Output**:
- `contentSource` = `RSS_FEED`
- `fullContent` = null (스크래핑 결과가 기준 미달이므로 미사용)
- `rssDescription` = description 350자
- `originalContent` = rssDescription (350자)

---

### Case 5: Atom 피드 — content 태그 전문 수집

**Input**: Atom 피드 파싱 결과
- `<content>` 태그 존재, 평문 1,500자
- `<summary>` 태그: 180자 요약

**Expected Output**:
- `contentSource` = `CONTENT_ENCODED` (Atom `<content>` = RSS `<content:encoded>` 역할)
- `fullContent` = content 평문 1,500자
- `rssDescription` = summary 180자
- `originalContent` = fullContent

---

### Case 6: Atom 피드 — content 없고 summary만 있음 → 스크래핑

**Input**: Atom 피드 파싱 결과
- `<content>` 태그 없음
- `<summary>` 150자 요약

**Expected Output**:
- summary가 임계값(500자) 미달 → 웹 스크래핑 시도
- 스크래핑 성공 시: `WEB_SCRAPED`
- 스크래핑 실패 시: `SCRAPE_FAILED`, `originalContent` = summary 150자

---

### Case 7: 링크(URL)가 없는 기사 — 스크래핑 불가

**Input**: RSS 아이템
- `<link>` 태그 없음
- `<description>` 300자

**Expected Output**:
- link == null → 기사 저장 스킵 (skipped 카운터 +1)
- DB에 저장되지 않음

---

### Case 8: 전문 수집 성공률 임계값 확인 (500자)

**Input**: 3가지 스크래핑 결과 비교
- 시나리오 A: 스크래핑 결과 499자
- 시나리오 B: 스크래핑 결과 500자
- 시나리오 C: 스크래핑 결과 501자

**Expected Output**:
- A: `RSS_FEED` fallback (499 < 500)
- B: `WEB_SCRAPED` (500 ≥ 500)
- C: `WEB_SCRAPED` (501 ≥ 500)

---

## 2. DB 저장 구조 검증

### Case 9: 신규 수집 기사 — 4개 컬럼 정상 저장

**Input**: RSS 수집으로 신규 기사 1건 생성
- rssDescription: 250자
- fullContent: 1,800자 (WEB_SCRAPED)

**Expected Output**:
- `articles.rss_description` = 250자 원본 요약
- `articles.full_content` = 1,800자 전문
- `articles.content_source` = 'WEB_SCRAPED'
- `articles.content_length` = 1800
- `articles.original_content` = 1,800자 (fullContent 우선)

---

### Case 10: CONTENT_ENCODED 기사 저장 구조

**Input**: content:encoded 전문 수집 성공
- rssDescription: 180자
- fullContent: 2,100자 (content:encoded)

**Expected Output**:
- `content_source` = 'CONTENT_ENCODED'
- `full_content` = 2,100자
- `rss_description` = 180자 (원본 보존)
- `original_content` = 2,100자
- `content_length` = 2100

---

### Case 11: RSS_FEED fallback 저장 구조

**Input**: 웹 스크래핑 실패, RSS description만 존재 (400자)

**Expected Output**:
- `content_source` = 'SCRAPE_FAILED'
- `full_content` = null
- `rss_description` = 400자
- `original_content` = 400자 (rssDescription으로 fallback)
- `content_length` = 400

---

### Case 12: 기존 데이터(LEGACY) 마이그레이션 확인

**Input**: V18 마이그레이션 실행 후 기존 NEWS_OUTLET 기사 조회

**Expected Output**:
- `content_source` = 'LEGACY'
- `rss_description` = 기존 `original_content` 복사값
- `full_content` = null (마이그레이션 시 미수집)
- `content_length` = CHAR_LENGTH(original_content)
- `original_content`는 변경 없음 (보존)

---

### Case 13: TELEGRAM 기사 — content_source 기본값 확인

**Input**: 텔레그램 메시지에서 생성된 Article

**Expected Output**:
- `content_source` = 'LEGACY' (텔레그램은 RSS 파이프라인 미사용)
- `rss_description` = null
- `full_content` = null
- `content_length` = 0 (초기값, 텔레그램은 별도 처리)

---

### Case 14: rss_description은 원본 요약이 항상 보존됨

**Input**: content:encoded(1,500자)와 description(200자) 모두 존재

**Expected Output**:
- `rss_description` = description 200자 (덮어쓰지 않음)
- `full_content` = content:encoded 1,500자
- 나중에 원본 요약과 전문을 비교하는 것이 가능함

---

### Case 15: contentLength는 originalContent 기준

**Input**: 
- rssDescription = 300자
- fullContent = 2,000자
- originalContent = fullContent (2,000자)

**Expected Output**:
- `content_length` = 2000 (originalContent 기준)
- rssDescription 길이(300)가 아님

---

## 3. RSS AI 요약 파이프라인

### Case 16: RSS DRAFT 기사 배치 AI 요약 정상 처리

**Input**: `SummarizeRssArticlesUseCase.processDraftRssArticles(batchSize=20)` 실행
- DRAFT 상태, sourceType=NEWS_OUTLET 기사 15건 존재

**Expected Output**:
- 15건 전부 AI 요약 요청
- 성공 시 각 기사 status: DRAFT → SUMMARIZED → REVIEW_PENDING
- `summary` 필드에 3~5문장 한국어 요약 채워짐
- `keywords` 필드에 최대 5개 키워드 채워짐
- `importanceScore` 0.0~1.0 범위 값
- `sentiment` POSITIVE/NEUTRAL/NEGATIVE 중 하나
- `BatchResult(total=15, succeeded=15, failed=0)` 반환

---

### Case 17: 배치 크기 초과 시 제한 적용

**Input**: `processDraftRssArticles(batchSize=20)` 실행
- DRAFT RSS 기사 50건 존재

**Expected Output**:
- 처음 20건만 처리 (limit=20)
- `BatchResult(total=20, succeeded=20, failed=0)`
- 나머지 30건은 다음 배치(2분 후)에서 처리

---

### Case 18: DRAFT RSS 기사 없으면 스킵

**Input**: `processDraftRssArticles(batchSize=20)` 실행
- DRAFT 상태 NEWS_OUTLET 기사 없음

**Expected Output**:
- AI API 호출 없음
- `BatchResult(total=0, succeeded=0, failed=0)`
- 로그: "RSS DRAFT 기사 없음, 요약 스킵"

---

### Case 19: AI 요약 성공 후 상태 전환 흐름

**Input**: RSS 기사 1건 (DRAFT) → `summarizeArticle()` 호출

**Expected Output**:
- `aiSummarizer.summarize(inputText, ContentType.NEWS)` 호출됨
- `article.applySummary(...)` → status: SUMMARIZED
- `article.submitForReview()` → status: REVIEW_PENDING
- DB에 REVIEW_PENDING 상태로 저장됨
- 큐레이션 대기 목록에 나타남

---

### Case 20: AI 요약 실패 시 DRAFT 유지 (재처리 대상 유지)

**Input**: AI 요약 중 OpenAI API 타임아웃 발생

**Expected Output**:
- 해당 기사 status = DRAFT 그대로 유지
- `BatchResult.failed` += 1
- 오류 로그 출력
- 다음 배치(2분 후) 스케줄러에서 재처리 대상 포함
- 다른 기사 요약은 계속 진행 (중단 없음)

---

### Case 21: 텔레그램 기사는 RSS 요약 배치에서 제외

**Input**: `processDraftRssArticles()` 실행
- DRAFT 기사 중 sourceType=TELEGRAM 10건, sourceType=NEWS_OUTLET 5건

**Expected Output**:
- NEWS_OUTLET 5건만 처리 (`findDraftsBySourceType(NEWS_OUTLET, limit)`)
- TELEGRAM 10건은 기존 `ProcessArticleUseCase`가 처리 (변경 없음)
- `BatchResult(total=5, ...)`

---

### Case 22: AI 입력 텍스트 구성 — 4,000자 제한

**Input**: RSS 기사
- title: "삼성전자 반도체 투자 확대 발표"
- originalContent: 6,000자 전문

**Expected Output**:
- AI 입력 = "삼성전자 반도체 투자 확대 발표\n\n" + originalContent.take(4000)
- 총 입력 길이 ≈ 4,030자 (제목 + 본문 4,000자)
- OpenAI API에 전달된 user message가 4,000자 초과하지 않음

---

### Case 23: 제목이 없는 기사 — 본문만으로 AI 요약

**Input**: RSS 기사
- title: "" (빈 문자열)
- originalContent: 1,200자

**Expected Output**:
- AI 입력 = originalContent만 (제목 없이)
- `article.title.isBlank()` → 제목+본문 조합 스킵, 본문만 전달
- AI가 title 필드에 요약 제목 생성

---

### Case 24: originalContent가 빈 기사 — 요약 스킵

**Input**: RSS 기사
- originalContent: "" (빈 문자열)

**Expected Output**:
- `buildAiInput()` 결과가 blank → 요약 스킵
- 로그: "AI 입력 텍스트 없음, 기사 스킵 [id=xxx]"
- 해당 기사 DRAFT 유지
- 다른 기사 처리는 계속 진행

---

## 4. AI 프롬프트 품질 검증

### Case 25: 영문 기사 → 한국어 요약

**Input**: 영문 기사 original_content
- "The S&P 500 rose 3.6 percent, its biggest weekly gain since last year. Investors are bracing for developments in peace talks between the United States and Iran..."
- (전문 포함 1,200자)

**Expected Output**:
- `summary`: 한국어 3~5문장 (예: "S&P 500이 지난주 3.6% 상승하며 연간 최대 주간 상승폭을 기록했습니다. 미국과 이란 간 평화 협상...")
- `title`: 한국어 제목 (예: "S&P 500, 주간 3.6% 상승...미-이란 협상 기대감")
- 고유명사(S&P 500, Fed, Bloomberg 등) 원문 유지 허용
- `sentiment`: 시장 영향 기준 POSITIVE/NEUTRAL/NEGATIVE 중 하나
- `keywords`: 한국어 또는 혼용 키워드 5개

---

### Case 26: 한국어 기사 → 한국어 요약

**Input**: 한국어 기사
- "삼성전자가 올해 반도체 사업에 30조원을 투자한다고 발표했다. 이에 따라 HBM 생산라인을 2배 확장하고..."

**Expected Output**:
- `summary`: 한국어 3~5문장 (번역 없이 그대로 요약)
- `title`: 한국어 50자 이내
- `stockTags`: `[{"stockCode": "005930", "stockName": "삼성전자", "relevanceScore": 0.9}]`
- `importanceScore`: 0.6~0.8 (대기업 투자 발표 중간-높음)

---

### Case 27: 영문 기사 고유명사 보존 검증

**Input**: 영문 기사
- "Federal Reserve raises interest rates by 25bps, Wall Street rallies"

**Expected Output**:
- `title`: "연방준비제도(Fed) 금리 25bp 인상, 월스트리트 반등" (원문 보존 + 한국어 병기 허용)
- `summary`에 "Fed", "25bps", "Wall Street" 원문 표기 포함 가능
- 순수 영문 요약은 허용되지 않음 (한국어 번역 필수)

---

### Case 28: max_tokens=800 설정 확인

**Input**: OpenAI API 호출 파라미터 확인

**Expected Output**:
- `"max_tokens": 800` (기존 500 → 800으로 증가)
- 5문장 한국어 요약 + stockTags 배열 담기에 충분한 토큰

---

### Case 29: importanceScore 범위 유효성

**Input**: AI 응답에 importanceScore: 1.5 (범위 초과)

**Expected Output**:
- `coerceIn(0.0, 1.0)` 적용 → 1.0으로 클램핑
- DB에 1.0 저장
- 예외 발생 없음

---

### Case 30: AI 응답이 유효하지 않은 JSON

**Input**: OpenAI 응답 본문이 JSON 파싱 불가 (예: 일반 텍스트 반환)

**Expected Output**:
- `parseResponse()` 에서 exception catch
- `createFallbackResult()` 반환
  - `title`: originalContent 앞 50자
  - `summary`: originalContent 앞 200자
  - `importanceScore`: 0.3
  - `sentiment`: NEUTRAL
- 기사 요약 실패 처리 (`BatchResult.failed += 1`)
- 오류 로그 기록

---

## 5. Paywall 감지

### Case 31: 알려진 Paywall 도메인 — bloomberg.com

**Input**: RSS 기사 링크: `https://www.bloomberg.com/news/articles/2026-04-14/...`

**Expected Output**:
- `channel_scrape_configs.is_paywall = true` 설정된 소스
- `resolveFullContent()` → Paywall 도메인 감지
- `contentSource` = `PAYWALL`
- `fullContent` = null
- `originalContent` = rssDescription
- 웹 스크래핑 요청 없음 (is_paywall=true)

---

### Case 32: Paywall 키워드 감지 — 스크래핑 결과 분석

**Input**: 웹 스크래핑 결과
- 추출 텍스트: "Subscribe to continue reading this article. Premium members only." (120자)
- 길이 < 300자이고 paywall 키워드("subscribe") 포함

**Expected Output**:
- `isPaywallIndicator()` → true
- `contentSource` = `PAYWALL`
- `fullContent` = null
- `rssDescription` fallback으로 `originalContent` 사용

---

### Case 33: 일반 기사에서 "subscribe" 단어 등장 — 오탐 방지

**Input**: 웹 스크래핑 결과
- 추출 텍스트: 2,000자 정상 기사 본문 (중간에 "subscribe to our newsletter" 구절 포함)

**Expected Output**:
- 텍스트 길이 2,000자 > 300자 → `isPaywallIndicator()` → false
- `contentSource` = `WEB_SCRAPED`
- `fullContent` = 2,000자 (정상 수집)

---

### Case 34: Paywall 기사 — 뉴스 카드 표시 (프론트엔드)

**Input**: `content_source = PAYWALL` 기사가 PUBLISHED 상태로 발행됨

**Expected Output**:
- 뉴스 카드에 "구독 필요" 뱃지 표시 (미래 개선사항)
- `summary`는 rssDescription 기반 AI 요약 (짧지만 핵심 추출)
- 원문 링크 클릭 시 외부 유료 사이트로 이동
- 기사 카드 자체는 정상 노출 (paywall이어도 수집/발행 가능)

---

## 6. 오류 및 Fallback 처리

### Case 35: 웹 스크래핑 타임아웃 (10초 초과)

**Input**: 특정 뉴스 사이트 응답 지연 → 10초 초과

**Expected Output**:
- Jsoup.connect() 타임아웃 예외 발생
- `catch(e: Exception)` → 오류 로그 기록
- `contentSource` = `SCRAPE_FAILED`
- `fullContent` = null (또는 content:encoded가 있으면 사용)
- RSS 피드 수집 전체 파이프라인은 계속 진행 (해당 기사 1건만 fallback)

---

### Case 36: 웹 스크래핑 HTTP 4xx 오류

**Input**: 기사 링크 URL 응답 → HTTP 404 Not Found

**Expected Output**:
- Jsoup이 예외 throw
- `contentSource` = `SCRAPE_FAILED`
- `fullContent` = null
- `originalContent` = rssDescription
- 오류 로그: "웹 스크래핑 실패: [URL] — 404"

---

### Case 37: 웹 스크래핑 성공하나 본문 추출 실패

**Input**: 웹 스크래핑 성공 (HTTP 200), 하지만 본문 셀렉터 매칭 없음
- `extractArticleContent()` 결과: null 또는 100자 미만

**Expected Output**:
- `MIN_EXTRACTED_LENGTH` (100자) 미달 → null 반환
- `contentSource` = `RSS_FEED` (스크래핑은 됐지만 본문 추출 실패)
- `fullContent` = null
- `originalContent` = rssDescription

---

### Case 38: RSS 피드 XML 파싱 오류 (sanitizeRssXml 후에도 실패)

**Input**: 특정 언론사 RSS 피드의 XML이 심각하게 비정상

**Expected Output**:
- `collectFromSource()` 내부에서 예외 발생
- `errors` 리스트에 해당 소스 오류 추가
- 다른 소스 수집은 계속 진행
- `CollectionResult.errors` 배열에 오류 소스 정보 포함

---

### Case 39: createFromRss 파라미터 — rssDescription이 빈 문자열

**Input**: description과 content:encoded 모두 없는 RSS 아이템
- rssDescription = ""

**Expected Output**:
- `rssDescription.ifBlank { item.title }` → 제목으로 대체
- `rssDescription` = 기사 제목 (빈 문자열 방지)
- `originalContent` = 제목 (최후 fallback)

---

## 7. 배치 처리 및 스케줄러

### Case 40: 스케줄러 RSS AI 요약 실행 (2분 주기)

**Input**: `scheduleRssSummarization()` 스케줄러 실행

**Expected Output**:
- `SummarizeRssArticlesUseCase.processDraftRssArticles(batchSize=20)` 호출
- 처리 기사 있을 때: 로그 "RSS AI 요약 완료: 총=N건, 성공=M건, 실패=K건"
- 처리 기사 없을 때: 로그 없음 (조용히 스킵)

---

### Case 41: 텔레그램 요약 스케줄러와 RSS 요약 스케줄러 독립 동작

**Input**: 두 스케줄러 동시 실행 시나리오

**Expected Output**:
- `scheduleProcessing()` (텔레그램, 30초 초기 딜레이) : RawMessage 대상
- `scheduleRssSummarization()` (RSS, 45초 초기 딜레이) : NEWS_OUTLET DRAFT 대상
- 두 스케줄러가 서로 다른 데이터 대상 → 충돌 없음
- 동일 기사를 중복 처리하지 않음 (sourceType 필터로 분리)

---

### Case 42: RSS 수집 → AI 요약 순서 보장

**Input**: RSS 피드 수집 직후 AI 요약 스케줄러 실행

**Expected Output**:
- RSS 수집 시 기사 DRAFT 저장 (status=DRAFT)
- AI 요약 스케줄러가 DRAFT 기사 탐지 → 요약 실행
- 수집-요약 간 최대 지연: ~2분 (스케줄 주기)

---

### Case 43: `rss.summarize.interval-ms` 환경 변수 적용

**Input**: `application.yml`에 `rss.summarize.interval-ms: 180000` (3분) 설정

**Expected Output**:
- `@Scheduled(fixedDelayString = "${rss.summarize.interval-ms:120000}")` → 180,000ms (3분) 주기로 실행
- 기본값 미설정 시 120,000ms (2분) 적용

---

## 8. 기존 기능 하위 호환성

### Case 44: 기존 중복 체크 로직 유지

**Input**: 이미 수집된 URL의 기사가 다시 RSS 피드에 등장

**Expected Output**:
- `articleRepository.existsByOriginalUrl(item.link)` → true
- 스킵 처리 (skipped 카운터 +1)
- 새로운 전문 수집 로직 실행 없음 (중복 확인 후 바로 continue)

---

### Case 45: 분류 규칙 적용 — 기존 classifyArticleByRules 유지

**Input**: RSS 신규 기사 저장 후 분류 규칙 적용

**Expected Output**:
- `classifyArticleByRules(saved)` 호출 (기존 동일)
- `article.originalContent` 기준으로 키워드 매칭 (full_content 있으면 더 정확)
- article_themes 테이블에 테마 매핑 생성
- 기존 분류 규칙 로직 변경 없음

---

### Case 46: 텔레그램 기사 ProcessArticleUseCase 영향 없음

**Input**: 텔레그램 메시지 → `processMessage(message)` 실행

**Expected Output**:
- 기존 흐름 동일: RawMessage → AI 요약 → Article(PUBLISHED)
- `SummarizeRssArticlesUseCase`는 미호출
- `content_source`, `rss_description`, `full_content` 필드는 기본값(LEGACY, null, null) 유지

---

### Case 47: V18 마이그레이션 이전 기사 API 응답 호환성

**Input**: `GET /api/v1/articles/{id}` — LEGACY 기사 조회

**Expected Output**:
- `contentSource`: "LEGACY" (nullable이 아닌 값으로 반환)
- `rssDescription`: null (기존 기사는 null)
- `fullContent`: null
- 기존 `summary`, `originalContent`, `keywords` 등은 동일하게 반환
- API 클라이언트 오류 없음

---

## 9. Edge Cases

| 상황 | 예상 동작 |
|------|----------|
| RSS 피드에 100건의 기사 중 50건이 이미 수집된 URL | 50건만 수집, 50건 skipped 카운터 |
| content:encoded가 500자 정확히 | `WEB_SCRAPED` 시도 없이 `CONTENT_ENCODED` |
| 웹 스크래핑 결과에 광고/메뉴 텍스트만 있고 본문 없음 | NOISE_SELECTORS 제거 후 유효 본문 없음 → RSS_FEED |
| 동일 기사 AI 요약 중 중복 실행 | `status != DRAFT` → 스킵 (재요약 방지) |
| OpenAI API Key 미설정 | `createFallbackResult()` 반환, 기사 DRAFT 유지, 경고 로그 |
| 스크래핑 결과 HTML에 <script> 내용만 가득함 | NOISE_SELECTORS에 script 포함 → 제거 후 빈 본문 → RSS_FEED |
| article.id == null (저장 전 상태) | `SummarizeRssArticlesUseCase.summarizeArticle()` 내 null check → 스킵 |
| `submitForReview()` 호출 시 SUMMARIZED 아닌 상태 | DomainException.InvalidArticleTransition → 배치 failed 카운터 증가 |
| content_length가 Integer.MAX_VALUE 초과 | 현실적으로 불가능하나, DB INT 범위 내 (약 21억자) |
| 멀티바이트(한국어) 텍스트 contentLength 계산 | String.length = Kotlin char 단위, DB CHAR_LENGTH = 문자 수 일치 |

---

## 검증 지표 (Phase 완료 기준)

| 지표 | 목표 | 측정 방법 |
|------|------|----------|
| 전문 수집 성공률 | ≥ 70% | `content_source IN ('CONTENT_ENCODED', 'WEB_SCRAPED')` 비율 |
| 평균 content_length | ≥ 1,000자 | AVG(content_length) WHERE source_type='NEWS_OUTLET' |
| AI 요약 적용률 (RSS) | ≥ 90% | `summary != ''` 비율, sourceType=NEWS_OUTLET |
| 영문 기사 한국어 요약률 | 100% | AI 프롬프트 강제, 수동 샘플 검증 |
| RSS AI 요약 배치 처리 속도 | 20건/2분 이내 | 스케줄러 실행 로그 확인 |
| 스크래핑 타임아웃 | ≤ 10초/건 | `SCRAPE_TIMEOUT_MS = 10_000` 설정 확인 |
| Paywall 오탐률 | ≤ 5% | 정상 기사가 PAYWALL로 분류되는 비율 |
