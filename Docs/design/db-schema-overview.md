# TeleNews — 전체 DB 스키마 & 시스템 아키텍처

**작성일**: 2026-04-14  
**버전**: v1.0.0  
**마이그레이션 기준**: V1 ~ V20

---

## 1. 시스템 아키텍처 전체도

```
┌──────────────────────────────────────────────────────────────────────────────────┐
│                          데이터 수집 레이어                                        │
│                                                                                  │
│  [텔레그램 채널]      [RSS 뉴스 19개]     [DART 전자공시]    [주가 데이터]           │
│   Bot API             HTTP/XML            OpenAPI           Yahoo Finance        │
│   5분 주기            10분 주기            10분 주기          평일 18:30 cron       │
└──────────┬──────────────────┬─────────────────┬──────────────────┬───────────────┘
           │                  │                  │                  │
           ▼                  ▼                  ▼                  ▼
┌──────────────────────────────────────────────────────────────────────────────────┐
│                          정규화 / 저장 레이어                                      │
│                                                                                  │
│  raw_messages           articles (NEWS)      articles (DISC.)   stock_prices     │
│  (원본 보존)             source: TELEGRAM      source: DART       technical_       │
│                          / NEWS_OUTLET                           indicators       │
└──────────────────────────────┬───────────────────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────────────────┐
│                    AI 처리 레이어 (Prompt Layer 0)                                 │
│                                                                                  │
│  OpenAiSummarizerAdapter                                                         │
│  SUMMARIZE_NEWS / SUMMARIZE_DISCLOSURE / SUMMARIZE_RESEARCH                      │
│  → articles.summary / keywords / importanceScore / sentiment                     │
│  → article_stock_tags (종목 자동 태깅)                                             │
│  → article_themes (테마 자동 분류)                                                  │
└──────────────────────────────┬───────────────────────────────────────────────────┘
                               │
                               ▼
┌──────────────────────────────────────────────────────────────────────────────────┐
│                    큐레이션 워크플로우                                              │
│                                                                                  │
│  DRAFT → SUMMARIZED → REVIEW_PENDING → IN_REVIEW                                │
│                                              │                                   │
│                                    ┌─────────┴──────────┐                       │
│                                    ▼                    ▼                        │
│                              PUBLISHED           AUTO_PUBLISHED                  │
│                              (수동 발행)          (공시HIGH/리서치 자동)           │
│                              REJECTED / ON_HOLD / ARCHIVED                       │
└──────────────────────────────┬───────────────────────────────────────────────────┘
                               │
           ┌───────────────────┴────────────────────┐
           ▼                                        ▼
┌─────────────────────────┐            ┌────────────────────────────────────────┐
│  에이전트 시그널 엔진     │            │  AI 콘텐츠 생성 파이프라인              │
│                         │            │                                        │
│  NewsAgent    (0.35)    │            │  [Layer 1 — REFINE_COMMON]             │
│  ChartAgent   (0.40)    │            │  N개 articles → refined_context JSON   │
│  PortfolioAgent(0.25)   │            │            ↓                           │
│         ↓               │            │  [Layer 2 — GENERATE_{FORMAT}]         │
│  SignalAggregator        │            │  Twitter / Blog / Newsletter / Report  │
│  → agent_signals        │            │            ↓                           │
│  → signal_accuracy_     │            │  generated_contents (DRAFT)            │
│    checks               │            │            ↓                           │
└─────────────────────────┘            │  관리자 승인 → APPROVED                 │
                                       └────────────────────────────────────────┘
```

---

## 2. DB 스키마 전체 테이블 맵 (V1~V20)

### 그룹 1. 콘텐츠 수집 코어

#### `channels` — 소스 마스터 (V1 생성, V2 확장)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| telegram_id | VARCHAR(100) NULL | 텔레그램 채널 ID (RSS는 NULL) |
| name | VARCHAR(255) | 소스명 |
| source_type | VARCHAR(20) | TELEGRAM / NEWS_OUTLET / DART / KIND / SECURITIES |
| rss_url | VARCHAR(500) NULL | RSS 피드 URL |
| website_url | VARCHAR(500) NULL | 웹사이트 URL |
| logo_url | VARCHAR(500) NULL | 로고 이미지 URL |
| status | VARCHAR(20) | ACTIVE / INACTIVE |
| reliability_score | DOUBLE | 신뢰도 점수 (0.0~1.0) |
| scrape_interval_seconds | INT | 수집 주기 (초) |
| last_scraped_at | TIMESTAMP NULL | 마지막 수집 시각 |

#### `raw_messages` — 텔레그램/RSS 원본 (V1 생성, V2 확장)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| channel_id | BIGINT FK | → channels |
| telegram_message_id | BIGINT NULL | 텔레그램 메시지 ID (RSS는 NULL) |
| source_type | VARCHAR(20) | TELEGRAM / NEWS_OUTLET |
| content | LONGTEXT | 원본 텍스트 |
| original_url | VARCHAR(500) NULL | 원문 URL |
| original_title | VARCHAR(500) NULL | 원문 제목 |
| author | VARCHAR(200) NULL | 작성자 |
| thumbnail_url | VARCHAR(500) NULL | 썸네일 URL |
| content_hash | VARCHAR(64) NULL | SHA-256 중복 방지 |
| processed | BOOLEAN | AI 처리 여부 |
| sent_at | TIMESTAMP | 발행 시각 |

#### `articles` — 통합 콘텐츠 핵심 테이블 (V1~V10 순차 확장)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| channel_id | BIGINT FK | → channels |
| raw_message_id | BIGINT FK NULL | → raw_messages (RSS 직접 수집 시 NULL) |
| **content_type** | VARCHAR(20) | **NEWS / DISCLOSURE / RESEARCH** |
| **source_type** | VARCHAR(20) | **TELEGRAM / NEWS_OUTLET / DART / KIND / SECURITIES** |
| **content_hash** | VARCHAR(64) UNIQUE | **SHA-256 중복 방지** |
| title | VARCHAR(500) | AI 정제 제목 |
| summary | TEXT | AI 요약 (Layer 0 출력) |
| original_content | LONGTEXT | 원문 전체 |
| keywords | JSON | AI 추출 키워드 (최대 5개) |
| category | VARCHAR(30) | ECONOMY / STOCK / CRYPTO / TECH / ... |
| importance_score | DOUBLE | AI 중요도 (0.0~1.0) |
| sentiment | VARCHAR(20) | POSITIVE / NEUTRAL / NEGATIVE |
| status | VARCHAR(20) | DRAFT → SUMMARIZED → IN_REVIEW → PUBLISHED / AUTO_PUBLISHED / REJECTED / ON_HOLD / ARCHIVED |
| original_url | VARCHAR(500) NULL | 원문 링크 |
| author | VARCHAR(200) NULL | 작성자 |
| thumbnail_url | VARCHAR(500) NULL | 썸네일 |
| reviewed_by | VARCHAR(100) NULL | 검토자 |
| reviewed_at | TIMESTAMP NULL | 검토 시각 |
| reject_reason | TEXT NULL | 반려 사유 |
| editor_note | TEXT NULL | 편집자 메모 |
| published_at | TIMESTAMP NULL | 발행 시각 |

---

### 그룹 2. 테마 & 분류 (V3~V7)

#### `themes` — 테마 마스터 (12개 시드)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| name | VARCHAR(100) UNIQUE | 테마명 (예: 반도체, AI/인공지능) |
| slug | VARCHAR(100) UNIQUE | URL 슬러그 (예: semiconductor) |
| description | TEXT | 테마 설명 |
| color | VARCHAR(7) | Hex 컬러 코드 |
| icon | VARCHAR(50) | Lucide 아이콘명 |
| display_order | INT | 표시 순서 |
| is_active | BOOLEAN | 활성 여부 |

#### `source_themes` — 소스-테마 N:M 매핑

| 컬럼 | 타입 | 설명 |
|------|------|------|
| source_id | BIGINT FK | → channels |
| theme_id | BIGINT FK | → themes |
| is_primary | BOOLEAN | 주요 테마 여부 |

#### `article_themes` — 아티클-테마 N:M 매핑

| 컬럼 | 타입 | 설명 |
|------|------|------|
| article_id | BIGINT FK | → articles |
| theme_id | BIGINT FK | → themes |
| tagged_by | VARCHAR(20) | AI / ADMIN / RULE |
| confidence | DOUBLE | AI 신뢰도 (0.0~1.0) |

#### `category_rules` — 자동 분류 규칙 (30개 시드)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| theme_id | BIGINT FK | → themes (분류 대상 테마) |
| rule_type | VARCHAR(20) | KEYWORD / SOURCE_BASED / AI_PROMPT |
| config | JSON | 규칙 설정 (keywords 배열, sourceIds 등) |
| content_type | VARCHAR(20) | ALL / NEWS / DISCLOSURE / RESEARCH |
| priority | INT | 우선순위 |
| is_active | BOOLEAN | 활성 여부 |

---

### 그룹 3. 확장 상세 — Extension 테이블 패턴 (V10, V12)

#### `disclosure_details` — 공시 상세 (articles 1:1)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| article_id | BIGINT PK/FK | → articles (1:1) |
| dart_rcept_no | VARCHAR(20) | DART 접수번호 (중복 방지) |
| dart_corp_code | VARCHAR(8) | DART 고유번호 |
| disclosure_type | VARCHAR(50) | 공시 유형 (유상증자, 합병 등) |
| filing_date | DATE | 공시 접수일 |
| reporter_name | VARCHAR(100) | 공시 제출인 |
| stock_code | VARCHAR(20) | 종목코드 |
| stock_name | VARCHAR(100) | 종목명 |
| impact_level | VARCHAR(20) | HIGH / MEDIUM / LOW |
| impact_direction | VARCHAR(20) | POSITIVE / NEGATIVE / NEUTRAL |

#### `research_details` — 리서치 상세 (articles 1:1)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| article_id | BIGINT PK/FK | → articles (1:1) |
| securities_firm | VARCHAR(100) | 증권사명 |
| analyst_name | VARCHAR(100) | 애널리스트명 |
| target_price | BIGINT | 목표가 (원) |
| investment_opinion | VARCHAR(20) | BUY / SELL / HOLD / NEUTRAL |
| report_date | DATE | 리포트 발행일 |
| stock_code | VARCHAR(20) | 대상 종목코드 |
| stock_name | VARCHAR(100) | 대상 종목명 |

---

### 그룹 4. 종목 & 주가 (V2, V10~V12, V17)

#### `stocks` — 종목 마스터

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| code | VARCHAR(20) UNIQUE | 종목코드 (예: 005930) |
| dart_corp_code | VARCHAR(8) NULL | DART 고유번호 |
| name | VARCHAR(100) | 종목명 |
| market | VARCHAR(20) | KOSPI / KOSDAQ / KONEX / NYSE / NASDAQ |
| sector | VARCHAR(100) | 업종 |
| is_active | BOOLEAN | 활성 여부 |

#### `article_stock_tags` — 아티클-종목 N:M 태깅

| 컬럼 | 타입 | 설명 |
|------|------|------|
| article_id | BIGINT FK | → articles |
| stock_id | BIGINT FK | → stocks |
| relevance | DOUBLE | 관련도 (0.0~1.0) |
| tagged_by | VARCHAR(20) | AI / ADMIN |

#### `stock_prices` — 일봉 OHLCV 캔들 데이터 (V11)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| stock_code | VARCHAR(20) | 종목코드 |
| trade_date | DATE | 거래일 |
| open_price | BIGINT | 시가 |
| high_price | BIGINT | 고가 |
| low_price | BIGINT | 저가 |
| close_price | BIGINT | 종가 |
| volume | BIGINT | 거래량 |
| change_pct | DECIMAL(6,2) | 등락률 (%) |
| market | VARCHAR(20) | KOSPI / KOSDAQ / NYSE / NASDAQ |
| source | VARCHAR(50) | 데이터 소스 (YAHOO_FINANCE 등) |
| **UNIQUE KEY** | (stock_code, trade_date) | 중복 방지 |

#### `stock_news_daily_summary` — 뉴스 밀도 캐시 (V11)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| stock_code | VARCHAR(20) | 종목코드 |
| summary_date | DATE | 집계 날짜 |
| news_count | INT | 뉴스 수 |
| disclosure_count | INT | 공시 수 |
| research_count | INT | 리서치 수 |
| total_count | INT | 전체 |
| positive_count | INT | 긍정 |
| negative_count | INT | 부정 |
| neutral_count | INT | 중립 |
| top_keywords | JSON | 상위 5개 키워드 |
| max_importance | DOUBLE | 최고 중요도 |
| has_high_disclosure | BOOLEAN | HIGH 등급 공시 존재 여부 |
| **UNIQUE KEY** | (stock_code, summary_date) | |

#### `technical_indicators` — 기술적 지표 캐시 (V17)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| stock_code | VARCHAR(20) | 종목코드 |
| trade_date | DATE | 계산 기준일 |
| rsi_14 | DECIMAL(6,2) | RSI 14일 |
| macd_line | DECIMAL(10,2) | MACD 라인 |
| macd_signal | DECIMAL(10,2) | MACD 시그널 |
| macd_histogram | DECIMAL(10,2) | MACD 히스토그램 |
| bollinger_upper/middle/lower | BIGINT | 볼린저 밴드 |
| ma_5/20/60/120 | BIGINT | 이동평균선 |
| trend_direction | VARCHAR(10) | UP / DOWN / SIDEWAYS |
| ma_alignment | VARCHAR(20) | GOLDEN / DEATH / MIXED |

---

### 그룹 5. 사용자 & 개인화 (V15~V17)

#### `users` — 사용자 마스터

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| username | VARCHAR(50) UNIQUE | 로그인 ID |
| email | VARCHAR(200) UNIQUE NULL | 이메일 |
| password_hash | VARCHAR(255) | BCrypt 해시 |
| display_name | VARCHAR(100) NULL | 표시명 |
| role | VARCHAR(20) | USER / ADMIN |
| is_active | BOOLEAN | 활성 여부 |
| last_login_at | DATETIME NULL | 최근 로그인 |

#### `user_portfolios` — 보유 종목

| 컬럼 | 타입 | 설명 |
|------|------|------|
| user_id | BIGINT FK | → users |
| stock_code | VARCHAR(20) | 종목코드 |
| quantity | INT | 보유 수량 |
| avg_buy_price | BIGINT | 평균 매수 단가 |
| memo | TEXT NULL | 메모 |
| **UNIQUE KEY** | (user_id, stock_code) | |

#### `user_watchlists` — 관심종목

| 컬럼 | 타입 | 설명 |
|------|------|------|
| user_id | BIGINT FK | → users |
| stock_code | VARCHAR(20) | 종목코드 |
| alert_enabled | BOOLEAN | 시그널 알림 활성화 |
| sort_order | INT | 정렬 순서 |
| memo | TEXT NULL | 메모 |
| **UNIQUE KEY** | (user_id, stock_code) | |

#### `user_decisions` — 매매 의사결정 기록

| 컬럼 | 타입 | 설명 |
|------|------|------|
| user_id | BIGINT FK | → users |
| stock_code | VARCHAR(20) | 종목코드 |
| decision_type | VARCHAR(10) | BUY / SELL / HOLD |
| quantity | INT NULL | 매매 수량 |
| price | BIGINT NULL | 매매 가격 |
| signal_id | BIGINT FK NULL | → agent_signals (참조 시그널) |
| signal_snapshot | JSON NULL | **불변 스냅샷 (판단 시점 시그널)** |
| memo | TEXT NULL | 판단 사유 |
| result_price | BIGINT NULL | 결과 확인 주가 |
| result_pnl_pct | DECIMAL(6,2) NULL | 손익률 (%) |
| result_checked_at | DATETIME NULL | 결과 확인 시각 |

#### `daily_briefings` — AI 일일 브리핑

| 컬럼 | 타입 | 설명 |
|------|------|------|
| user_id | BIGINT FK | → users |
| briefing_date | DATE | 브리핑 날짜 |
| title | VARCHAR(500) | 브리핑 제목 |
| content | TEXT | 마크다운 본문 |
| stock_summaries | JSON | 종목별 요약 배열 |
| is_read | BOOLEAN | 읽음 여부 |
| **UNIQUE KEY** | (user_id, briefing_date) | |

#### `notifications` — 사용자 알림

| 컬럼 | 타입 | 설명 |
|------|------|------|
| user_id | BIGINT FK | → users |
| notification_type | VARCHAR(30) | SIGNAL_CHANGE / HIGH_DISCLOSURE / PRICE_ALERT / DAILY_BRIEFING |
| title | VARCHAR(500) | 알림 제목 |
| content | TEXT | 알림 내용 |
| related_stock_code | VARCHAR(20) NULL | 관련 종목 |
| related_signal_id | BIGINT FK NULL | → agent_signals |
| related_article_id | BIGINT FK NULL | → articles |
| is_read | BOOLEAN | 읽음 여부 |
| read_at | DATETIME NULL | 읽은 시각 |

---

### 그룹 6. 에이전트 시그널 (V15~V17)

#### `agent_signals` — 시그널 핵심 테이블

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| stock_code | VARCHAR(20) | 종목코드 |
| agent_type | VARCHAR(30) | NEWS_AGENT / CHART_AGENT / PORTFOLIO_AGENT / AGGREGATED |
| signal_type | VARCHAR(20) | STRONG_BUY / BUY / HOLD / SELL / STRONG_SELL |
| score | DECIMAL(5,2) | 시그널 점수 (-100.0 ~ +100.0) |
| confidence | DECIMAL(3,2) | 확신도 (0.00 ~ 1.00) |
| rationale | TEXT | 판단 근거 (2~3문장) |
| user_id | BIGINT FK NULL | → users (PortfolioAgent 전용) |
| data_window_start/end | DATE NULL | 분석 데이터 기간 |
| session_id | VARCHAR(36) NULL | 멀티에이전트 토론 세션 (Phase 8+) |
| is_accuracy_checked | BOOLEAN | 적중률 검증 완료 여부 |
| generated_at | DATETIME | 시그널 생성 시각 |
| expires_at | DATETIME NULL | 만료 시각 |

> **가중치**: NewsAgent 35% + ChartAgent 40% + PortfolioAgent 25% → SignalAggregator 통합

#### `agent_signal_factors` — 시그널 근거 요소

| 컬럼 | 타입 | 설명 |
|------|------|------|
| signal_id | BIGINT FK | → agent_signals |
| factor_type | VARCHAR(30) | NEWS_SENTIMENT / DISCLOSURE_IMPACT / RSI / MACD / POSITION_SIZE / ... |
| factor_name | VARCHAR(100) | 요소명 |
| factor_value | DECIMAL(10,4) NULL | 정량 값 (예: RSI=72.5) |
| factor_score | DECIMAL(5,2) | 시그널 기여 점수 |
| description | TEXT NULL | 상세 설명 |
| related_article_id | BIGINT FK NULL | → articles |
| related_indicator | VARCHAR(30) NULL | 관련 기술적 지표명 |

#### `signal_accuracy_checks` — 적중률 추적

| 컬럼 | 타입 | 설명 |
|------|------|------|
| signal_id | BIGINT FK | → agent_signals |
| check_type | VARCHAR(10) | DAY_1 / DAY_3 / DAY_7 / DAY_30 |
| signal_price | BIGINT | 시그널 생성 시점 종가 |
| check_price | BIGINT NULL | 확인 시점 종가 |
| price_change_pct | DECIMAL(6,2) NULL | 등락률 |
| is_accurate | BOOLEAN NULL | TRUE=적중 / FALSE=빗나감 / NULL=미확인 |
| checked_at | DATETIME NULL | 확인 시각 |
| **UNIQUE KEY** | (signal_id, check_type) | |

#### `agent_conversations` — 에이전트 대화 로그 (Phase 8+ 대비)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| session_id | VARCHAR(36) | 토론 세션 UUID |
| stock_code | VARCHAR(20) | 토론 대상 종목 |
| sender_agent | VARCHAR(30) | NEWS_AGENT / CHART_AGENT / PORTFOLIO_AGENT / ORCHESTRATOR |
| receiver_agent | VARCHAR(30) NULL | 수신 에이전트 (NULL=브로드캐스트) |
| message_type | VARCHAR(20) | ANALYSIS / OPINION / CHALLENGE / AGREEMENT / CONSENSUS |
| content | TEXT | 에이전트 발언 (자연어) |
| structured_data | JSON NULL | 구조화 데이터 |
| sequence_num | INT | 대화 순서 |

---

### 그룹 7. AI 콘텐츠 생성 (V19)

#### `content_generation_jobs` — 생성 작업 마스터

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| title | VARCHAR(200) | 작업 제목 |
| output_format | VARCHAR(30) | TWITTER / BLOG / NEWSLETTER / REPORT |
| selection_mode | VARCHAR(30) | MANUAL / LATEST_N / CLUSTERED |
| filter_content_type | VARCHAR(20) NULL | NEWS / DISCLOSURE / RESEARCH / null(ALL) |
| filter_category | VARCHAR(30) NULL | 카테고리 필터 |
| filter_min_score | DECIMAL(3,2) | 최소 중요도 (기본 0.50) |
| filter_hours_ago | INT | 최근 N시간 (기본 24) |
| filter_n | INT NULL | 선택 개수 (LATEST_N 모드) |
| status | VARCHAR(20) | PENDING / REFINING / GENERATING / COMPLETED / FAILED |
| **refined_context** | JSON NULL | **Layer 1 출력 — 정제된 핵심 인사이트** |
| error_message | TEXT NULL | 실패 사유 |
| retry_count | INT | 재시도 횟수 (최대 2회) |
| created_by | BIGINT FK | → users |
| deleted_at | DATETIME NULL | Soft Delete |

#### `content_job_sources` — 소스 스냅샷 (N:M)

| 컬럼 | 타입 | 설명 |
|------|------|------|
| job_id | BIGINT FK | → content_generation_jobs |
| article_id | BIGINT FK | → articles |
| article_title | VARCHAR(500) | **Layer 0 출력의 스냅샷** |
| article_summary | TEXT | **Layer 0 요약 스냅샷 (Layer 1 입력)** |
| article_content_type | VARCHAR(20) | 선택 당시 content_type |
| article_category | VARCHAR(30) | 선택 당시 category |
| article_importance | DECIMAL(3,2) | 선택 당시 중요도 |
| article_sentiment | VARCHAR(20) | 선택 당시 sentiment |
| article_published_at | DATETIME NULL | 선택 당시 발행일 |
| priority_rank | INT | 소스 우선순위 |
| **UNIQUE KEY** | (job_id, article_id) | |

#### `generated_contents` — 생성된 콘텐츠

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| job_id | BIGINT FK | → content_generation_jobs |
| output_format | VARCHAR(30) | TWITTER / BLOG / NEWSLETTER / REPORT |
| **content_body** | LONGTEXT | **Layer 2 최종 출력** |
| content_meta | JSON NULL | 포맷별 메타 (tweet_count, seo_keywords 등) |
| quality_score | DECIMAL(3,2) NULL | AI 자체 품질 평가 (0.0~1.0) |
| status | VARCHAR(20) | DRAFT / APPROVED / PUBLISHED / REJECTED |
| approved_by | BIGINT FK NULL | → users |
| approved_at | DATETIME NULL | 승인 시각 |
| rejection_reason | TEXT NULL | 반려 사유 |
| edited_body | LONGTEXT NULL | 관리자 수정본 (null이면 content_body 사용) |
| is_edited | BOOLEAN | 수동 편집 여부 |
| deleted_at | DATETIME NULL | Soft Delete |

---

### 그룹 8. 프롬프트 템플릿 관리 (V20)

#### `prompt_templates` — 프롬프트 버전 관리

| 컬럼 | 타입 | 설명 |
|------|------|------|
| id | BIGINT PK | |
| template_key | VARCHAR(50) | SUMMARIZE_NEWS / SUMMARIZE_DISCLOSURE / SUMMARIZE_RESEARCH / REFINE_COMMON / GENERATE_TWITTER / GENERATE_BLOG / ... |
| layer | VARCHAR(10) | LAYER_0 / LAYER_1 / LAYER_2 |
| output_format | VARCHAR(30) NULL | NULL=ALL / TWITTER / BLOG / NEWSLETTER / REPORT |
| system_prompt | LONGTEXT | OpenAI system role 프롬프트 |
| user_template | TEXT NULL | 변수 치환 패턴 |
| version | INT | 버전 번호 (key당 단조 증가) |
| is_active | BOOLEAN | **현재 활성 버전 (key당 최대 1개)** |
| change_reason | VARCHAR(500) NULL | 수정 사유 |
| created_by | VARCHAR(100) | 수정자 (admin username) |

> **로딩 전략**: Redis 캐시 (`prompt:{KEY}:active`, TTL 30초) → DB → 코드 Fallback (3단계)

#### `prompt_dry_run_logs` — 드라이런 이력

| 컬럼 | 타입 | 설명 |
|------|------|------|
| template_id | BIGINT FK | → prompt_templates |
| template_key | VARCHAR(50) | 조회 편의용 |
| input_summary | TEXT NULL | 드라이런 입력 요약 |
| output_result | LONGTEXT NULL | OpenAI 응답 원문 |
| is_success | BOOLEAN | 성공 여부 |
| error_message | TEXT NULL | 오류 메시지 |
| duration_ms | INT NULL | 응답 시간 (ms) |
| prompt_tokens | INT NULL | 프롬프트 토큰 수 |
| completion_tokens | INT NULL | 완성 토큰 수 |
| created_by | VARCHAR(100) | 실행자 **(관리자 일 20회 제한)** |

---

## 3. 테이블 관계도 (ER 요약)

```
channels ──(1:N)──> raw_messages ──(1:N)──> articles <──(N:M)── themes
   │                                            │                    ▲
   └──(N:M via source_themes)──> themes         │                    │
                                                ├──(1:1)──> disclosure_details
                                                ├──(1:1)──> research_details
                                                └──(N:M via article_stock_tags)──> stocks
                                                └──(N:M via article_themes)──> themes
                                                           (category_rules로 자동 분류)

stocks ──────────────────────────────────────────────────────────────────────────┐
   ├──> stock_prices          (일봉 OHLCV)                                       │
   ├──> stock_news_daily_summary (뉴스 밀도 캐시)                                  │
   └──> technical_indicators  (기술적 지표 캐시)                                   │
                                                                                  │
users ──(1:N)──> user_portfolios                                                  │
      ──(1:N)──> user_watchlists                                                  │
      ──(1:N)──> user_decisions ──> agent_signals ──> agent_signal_factors        │
      ──(1:N)──> daily_briefings                   ──> signal_accuracy_checks     │
      ──(1:N)──> notifications                                                    │
      ──(1:N)──> content_generation_jobs                                          │
                      ├──(1:N via content_job_sources)──> articles (스냅샷)        │
                      └──(1:N)──> generated_contents                              │

prompt_templates ──(1:N)──> prompt_dry_run_logs
       ↑ Redis 캐시 (30초 TTL)
       ├── Layer 0: OpenAiSummarizerAdapter (SUMMARIZE_*)
       ├── Layer 1: OpenAiContentRefinerAdapter (REFINE_COMMON)
       └── Layer 2: OpenAiContentGeneratorAdapter (GENERATE_*)
```

---

## 4. AI 프롬프트 파이프라인 상세

```
[수집 트리거]                    [콘텐츠 만들기 트리거]
      │                                   │
      ▼                                   ▼
  Layer 0                             Layer 1
  SUMMARIZE_NEWS                      REFINE_COMMON
  SUMMARIZE_DISCLOSURE    입력 ──> content_job_sources.article_summary
  SUMMARIZE_RESEARCH              (Layer 0 결과의 스냅샷)
      │                               │
      ▼                               ▼
  articles 저장                   refined_context JSON 저장
  (summary, keywords,             content_generation_jobs.refined_context
   importanceScore, sentiment)        │
                                      ▼
                                  Layer 2
                                  GENERATE_TWITTER
                                  GENERATE_BLOG
                                  GENERATE_NEWSLETTER
                                  GENERATE_REPORT
                                      │
                                      ▼
                               generated_contents 저장
                               (status: DRAFT)
                                      │
                                      ▼
                               관리자 승인 (AI 호출 없음)
                               ApproveContentUseCase
                               DRAFT → APPROVED
```

---

## 5. 스케줄러 & 수집 주기

| 스케줄러 | 주기 | 환경변수 | 대상 |
|----------|------|---------|------|
| 텔레그램 스크래핑 | 5분 | `SCRAPING_INTERVAL_MS=300000` | `raw_messages` |
| RSS 수집 | 10분 | `RSS_COLLECTION_INTERVAL_MS=600000` | `raw_messages` → `articles` |
| AI 요약 처리 | 2분 | `PROCESSING_INTERVAL_MS=120000` | `articles` (DRAFT→SUMMARIZED) |
| DART 공시 수집 | 10분 | `DART_COLLECTION_INTERVAL_MS=600000` | `articles` + `disclosure_details` |
| 뉴스 밀도 집계 | 30분 | (고정) | `stock_news_daily_summary` |
| 주가 수집 | 평일 18:30 | `STOCK_PRICE_COLLECTION_CRON` | `stock_prices` |

---

## 6. Redis 캐싱 전략

| 키 패턴 | TTL | 용도 |
|---------|-----|------|
| `prompt:{KEY}:active` | 30초 | 프롬프트 템플릿 활성 버전 |
| `article-list:*` | 120초 | 기사 목록 조회 |
| `article-detail:*` | 300초 | 기사 상세 조회 |

---

## 7. 마이그레이션 이력

| 버전 | 내용 |
|------|------|
| V1 | 초기 스키마 — channels, raw_messages, articles |
| V2 | 멀티소스 확장 (source_type) + 큐레이션 컬럼 + stocks + article_stock_tags |
| V3 | themes + source_themes + article_themes |
| V4 | 시드 데이터 — 뉴스 소스 20개 + 테마 12개 |
| V5 | category_rules (자동 분류 규칙 기본 12개) |
| V6 | 분류 규칙 확장 시드 (총 30개) |
| V7 | 기존 articles.category 일괄 동기화 |
| V8 | RSS 소스 URL 교체/수정 |
| V9 | 이데일리 → 뉴시스 경제 소스 교체 |
| V10 | 통합 콘텐츠 모델 — articles.content_type + content_hash + disclosure_details |
| V11 | 종목 차트 분석 — stock_prices + stock_news_daily_summary |
| V12 | disclosure_details.impact_level/direction + research_details |
| V13 | 종목 시드 데이터 |
| V14 | 주가 더미 데이터 |
| V15 | 사용자 + 에이전트 시그널 — users + agent_signals + agent_signal_factors + signal_accuracy_checks |
| V16 | 사용자 개인화 — user_portfolios + user_decisions + user_watchlists |
| V17 | technical_indicators + daily_briefings + notifications + agent_conversations |
| V18 | generated_contents 컬럼 확장 |
| V19 | AI 콘텐츠 생성 — content_generation_jobs + content_job_sources + generated_contents |
| V20 | 프롬프트 템플릿 — prompt_templates + prompt_dry_run_logs + 시드 8개 |
