# 📋 PRD: Instrument Resolution — 유효성 기반 종목·Instrument 매칭

**버전**: v1.0.0
**작성일**: 2026-05-19
**최종 수정일**: 2026-05-19
**작성자**: Product / Architecture Team
**상태**: 기획 검토 (Planning Review)
**제품명**: TeleNews Instrument Resolution (IR)
**상위 PRD**:
- [multi-source-investment-insight-prd.md](./multi-source-investment-insight-prd.md) (v1.3.1)
- [stock-chart-news-analysis-prd.md](./stock-chart-news-analysis-prd.md) (v1.0.0)
- [20260517-news-clustering-curation-prd.md](./20260517-news-clustering-curation-prd.md) (v1.0.0)
- [agent-based-trading-system-prd.md](./agent-based-trading-system-prd.md) (v1.0.0)
- [20260519-tradespace-decision-architecture-prd.md](./20260519-tradespace-decision-architecture-prd.md) (v1.0.0)

**레퍼런스**:
- [byul.ai](https://byul.ai) — 종목 차트 × 뉴스 시간축 매핑 UX
- Tradespace Analysis — Event → Instrument → Signal 파이프라인

**검토 예정일**: 2026-06-02

---

## 목차

1. [개요 (Overview)](#1-개요-overview)
2. [제품 비전](#2-제품-비전)
3. [문제 정의 및 배경](#3-문제-정의-및-배경)
4. [사용자 페르소나 및 시나리오](#4-사용자-페르소나-및-시나리오)
5. [핵심 개념 및 용어](#5-핵심-개념-및-용어)
6. [핵심 기능 정의](#6-핵심-기능-정의)
7. [소스별 매칭 레인 (Matching Lanes)](#7-소스별-매칭-레인-matching-lanes)
8. [신뢰도·유효성 모델](#8-신뢰도유효성-모델)
9. [데이터 아키텍처 및 DB 설계](#9-데이터-아키텍처-및-db-설계)
10. [AI 프롬프트 및 NER 레이어](#10-ai-프롬프트-및-ner-레이어)
11. [API 설계](#11-api-설계)
12. [상태 머신 및 배치 워크플로우](#12-상태-머신-및-배치-워크플로우)
13. [프론트엔드 설계](#13-프론트엔드-설계)
14. [백엔드 클린 아키텍처](#14-백엔드-클린-아키텍처)
15. [기존 시스템 연동](#15-기존-시스템-연동)
16. [구현 우선순위 및 마일스톤](#16-구현-우선순위-및-마일스톤)
17. [비기능 요구사항](#17-비기능-요구사항)
18. [보안·규제 요구사항](#18-보안규제-요구사항)
19. [성공 지표](#19-성공-지표)
20. [리스크 및 대응](#20-리스크-및-대응)
21. [Eval 검증 케이스](#21-eval-검증-케이스)
22. [변경 이력](#22-변경-이력)

---

## 1. 개요 (Overview)

### 1.1 한 줄 정의

> **Instrument Resolution(IR)** 은 TeleNews에 수집·클러스터링된 콘텐츠(뉴스, SNS, 공시)를 **투자 가능 Instrument(국내·해외 주식, Phase 2+ 코인)** 에 **소스 유형별 유효성 규칙**으로 연결하고, 클러스터 단위로 **집계·노출·시그널 입력**까지 이어주는 공통 데이터 레이어이다.

### 1.2 해결하는 문제

TeleNews는 다음까지 구현되어 있다.

| 레이어 | 구현 상태 | 한계 |
|--------|-----------|------|
| 수집 | RSS, 텔레그램, DART | 소스별 품질 편차 큼 |
| 이벤트 묶음 | `article_clusters` (임베딩 클러스터) | **종목과 무관** — 주제 유사도만 |
| 기사–종목 링크 | `article_stock_tags` | **DART 위주** 저장, RSS/텔레그램 미저장 |
| byul UI | `/analysis` 차트+뉴스 | 태그 없는 기사는 **우측 패널 빈약** |
| 시그널 | NewsAgent → Aggregator | **종목 태그 품질**에 전적 의존 |

**핵심 Gap**: "클러스터된 뉴스", "일반 기사", "SNS(텔레그램)", "코드·법인명이 명확한 공시"가 **동일한 종목 축**으로 합쳐지지 않는다.

### 1.3 해결 목표

| # | 목표 | 측정 |
|---|------|------|
| G1 | 소스별 매칭 전략 분리 | 4개 Lane + `match_method` 메타 |
| G2 | 기사 단위 `article_instrument_links` (기존 `article_stock_tags` 확장) 커버리지 | SUMMARIZED 뉴스의 **≥70%** 1개 이상 종목 태그 |
| G3 | 클러스터 단위 `cluster_instrument_links` | 활성 NEWS 클러스터 **≥60%** 대표 종목 1개 이상 |
| G4 | byul `/analysis` 연동 | 종목 선택 시 **관련 트렌딩 클러스터** 노출 |
| G5 | 시그널 입력 품질 | NewsAgent 입력 기사 중 **confidence ≥0.5** 비율 ↑ |

### 1.4 범위 (In Scope / Out of Scope)

**In Scope (v1.0)**:
- 국내 주식 (KOSPI/KOSDAQ/KONEX) + 기존 `stocks` 마스터
- 해외 주식 (NYSE/NASDAQ) — `stocks.market` 이미 지원
- Lane: DART 공시, RSS/뉴스, TELEGRAM(SNS), 클러스터 집계
- DB 확장, 배치·이벤트 재계산, Admin/공개 API, `/analysis` UI 보강

**Out of Scope (v1.0, Future)**:
- 코인 Instrument 마스터 및 시세 (`asset_type=CRYPTO`) — **v1.1**
- 자동 주문 실행 (ExecutionAgent) — Phase 7+
- 실시간 WebSocket byul 스트림
- KIND/증권사 리서치 수집기 (enum만 존재)

### 1.5 Tradespace / OPD 정합

| OPD Level 1 | IR 역할 |
|-------------|---------|
| 이벤트 추출 | 기사·클러스터 → **영향 Instrument 집합** |
| 시장분석 | NewsAgent/차트가 **종목 코드**로 조회 가능 |
| 신호생성 | Aggregator 입력 팩터 품질 개선 |

Risk Control은 독립 Decision Variable이 아니며, **낮은 confidence SNS 태그는 시그널 가중에서 제외**하는 Constraints로 반영한다.

---

## 2. 제품 비전

> **"같은 이슈·같은 종목을 한 축으로 묶어, 차트에서 왜 움직였는지 설명 가능하게 한다."**


```
[매체 A/B/C 뉴스] ──클러스터──► [이슈: 반도체 수출 규제]
                                      │
                    Instrument Resolution
                                      ▼
                         [삼성전자 0.82] [SK하이닉스 0.71]
                                      │
              ┌───────────────────────┼───────────────────────┐
              ▼                       ▼                       ▼
        /analysis 차트          NewsAgent 시그널        트렌딩 피드 카드
        (byul 우측+이슈)         (confidence 가중)      (종목 칩)
```



---

## 3. 문제 정의 및 배경

### 3.1 현재 코드 기준 As-Is

| 입력 유형 | 수집 | AI 요약 | `article_stock_tags` | 클러스터 |
|-----------|------|---------|----------------------|----------|
| DART 공시 | ✅ | ✅ | ✅ `tagStock()` relevance=1.0 | △ 백그라운드 |
| RSS 뉴스 | ✅ | ✅ `SummarizeRssArticlesUseCase` | ❌ **미저장** (`stockTags` 파싱만) | ✅ |
| 텔레그램 | ✅ | △ `ProcessArticleUseCase` | ❌ 미저장 | ✅ |
| 클러스터 | — | — | ❌ 집계 없음 | ✅ |

### 3.2 사용자가 겪는 증상

1. **byul 화면**: 종목을 골라도 해당 날짜 뉴스가 적거나 무관 — 태그 누락.
2. **트렌딩 클러스터**: "무슨 종목 이슈인지" 한눈에 안 보임.
3. **시그널**: NewsAgent가 `article_stock_tags` 없으면 중립 시그널.
4. **중복 노출 vs 종목**: 클러스터는 사건 단위인데, 종목 필터와 연결 안 됨.

### 3.3 Root Cause

- **단일 테이블**(`article_stock_tags`)은 있으나 **쓰기 경로가 공시 1개뿐**.
- **클러스터 도메인**에 Instrument 개념 없음.
- **소스별 신뢰도**가 스키마·로직에 없음 (`tagged_by`만 AI/ADMIN).

---

## 4. 사용자 페르소나 및 시나리오

### 4.1 페르소나

| ID | 페르소나 | 니즈 |
|----|----------|------|
| P1 | **투자자 이지은** | TSLA/삼성 차트 보며 "오늘 왜 올랐지" → 뉴스·이슈·종목 한 화면 |
| P2 | **관리자 김민수** | 잘못된 종목 태그 수정, 클러스터 대표 종목 확인 후 발행 |
| P3 | **개발자/리서처** | 시그널 팩터에 어떤 기사·confidence가 쓰였는지 추적 |

### 4.2 시나리오

#### S1 — 공시 (Lane A: 최고 신뢰)

1. DART에서 `005930` 삼성전자 분기 실적 공시 수집.
2. `CollectDartDisclosuresUseCase.tagStock()` → `match_method=DART_CODE`, `confidence=1.0`, `relevance=1.0`.
3. HIGH 영향도 → `AUTO_PUBLISHED` + 클러스터 흡수(백그라운드).
4. 사용자 `/analysis`에서 삼성 선택 → 당일 공시 카드 + 차트 마커.
5. NewsAgent → 공시 팩터 가중 0.4, confidence 1.0 반영.

#### S2 — RSS 뉴스 (Lane B: AI + 검증)

1. 매경 "삼성전자 HBM3E 양산" 기사 SUMMARIZED.
2. `ResolveArticleInstrumentsUseCase` → AI `stockTags: [{005930, 삼성전자, 0.92}]`.
3. `stocks` 마스터에 005930 존재 확인 → 저장.
4. 동일 이슈 한경·로이터 기사 3건 → 클러스터 흡수.
5. `RecomputeClusterInstrumentsUseCase` → 클러스터 대표 종목 삼성전자 score 0.85.

#### S3 — 텔레그램 SNS (Lane C: 감점)

1. 텔레그램 채널 "○○증권 리서치 방" 에서 "삼성 매수 추천" 메시지 수집.
2. AI stockTags 추출 + `source_penalty(TELEGRAM)=0.75` 적용 → `confidence=0.69`.
3. 시그널 Aggregator: confidence &lt; 0.7 → News 팩터 **50% 감쇠**.
4. byul 우측에는 표시하되 "SNS·참고용" 뱃지.

#### S4 — 거시 뉴스 다종목 (Lane B + cap)

1. "반도체 전반 호황" 기사 → AI가 삼성·하이닉스·DB하이텍 3종목 태그.
2. `max_tags_per_article=5` 통과 → 3건 저장, relevance 정규화.
3. 클러스터 집계 시 3종목 모두 score &gt; 0.4 → UI에 **복수 종목 칩**.

#### S5 — 잘못된 태그 수정 (Admin)

1. 관리자가 클러스터 상세에서 "대표 종목: 현대차"가 부적절 판단.
2. 멤버 기사 중 잘못된 `article_stock_tags` 1건 삭제·수정 (`tagged_by=ADMIN`).
3. `RecomputeClusterInstruments` 수동 트리거 → 집계 갱신.

#### S6 — byul + 클러스터 (통합 UX)

1. 사용자가 `/analysis`에서 PLTR 선택.
2. 좌측 캔들, 우측 `2026-05-18` 뉴스 리스트 (기존).
3. **신규** 우측 상단 "관련 이슈" — 트렌딩 클러스터 2건, 각각 PLTR relevance 0.78, 0.55.
4. 이슈 카드 클릭 → 멤버 기사 펼침 + `SignalPanel` 재생성 optional.

---

## 5. 핵심 개념 및 용어

| 용어 | 정의 |
|------|------|
| **Instrument** | 투자 판단·시세·시그널의 대상. v1= `stocks` 행. v1.1+= 주식+코인 |
| **Article Instrument Link** | 기사 1건 ↔ Instrument 1건 연결 (`article_stock_tags` 확장) |
| **Cluster Instrument Link** | 클러스터 1건 ↔ Instrument 1건 **집계** 연결 |
| **Match Method** | 매칭에 사용한 알고리즘 (DART_CODE, AI_EXTRACT, …) |
| **Confidence** | 매칭 신뢰도 0~1 (소스·검증 결과 반영) |
| **Relevance** | 기사 내 해당 종목 **관련도** 0~1 (AI 또는 공시=1) |
| **Lane** | 소스 유형별 처리 파이프라인 |
| **Resolution** | 위 링크를 생성·갱신하는 행위 |

---

## 6. 핵심 기능 정의

### 6.1 기능 목록

| ID | 기능 | 우선순위 | Phase |
|----|------|---------|-------|
| **IR-F01** | `article_stock_tags` 스키마 확장 (`match_method`, `confidence`) | P0 | 1 |
| **IR-F02** | `PersistArticleInstrumentsService` (공통 저장) | P0 | 1 |
| **IR-F03** | Lane A — DART 공시 매칭 (기존 강화) | P0 | 1 |
| **IR-F04** | Lane B — RSS/뉴스 AI 매칭 + 마스터 검증 | P0 | 1 |
| **IR-F05** | Lane C — TELEGRAM SNS 매칭 + penalty | P0 | 1 |
| **IR-F06** | Lane D — 클러스터 Instrument 집계 | P0 | 1 |
| **IR-F07** | `cluster_instrument_links` 테이블 | P0 | 1 |
| **IR-F08** | 기사 요약 후 자동 Resolution 훅 | P0 | 1 |
| **IR-F09** | 클러스터 할당 후 재집계 훅 | P0 | 1 |
| **IR-F10** | 스케줄러 백필 (무태그 SUMMARIZED 기사) | P1 | 1 |
| **IR-F11** | API — 클러스터/종목 양방향 조회 | P0 | 1 |
| **IR-F12** | `/analysis` 관련 클러스터 UI | P1 | 1 |
| **IR-F13** | 트렌딩 클러스터 카드 종목 칩 | P1 | 1 |
| **IR-F14** | NewsAgent confidence 가중 | P1 | 1 |
| **IR-F15** | Admin 수동 태그·재집계 | P1 | 1 |
| **IR-F16** | 키워드·종목명 사전 Fallback (Lane B 보조) | P2 | 2 |
| **IR-F17** | `stock_news_daily_summary` confidence 반영 | P2 | 2 |
| **IR-F18** | 코인 Instrument (BTC, ETH) | P2 | 1.1 |
| **IR-F19** | `SelectionMode.CLUSTERED` 콘텐츠 Job 연동 | P2 | 2 |
| **IR-F20** | Resolution 품질 대시보드 | P2 | 2 |

---

## 7. 소스별 매칭 레인 (Matching Lanes)

### 7.1 Lane A — DART 공시 (Deterministic)

**입력**: `DartDisclosureItemDto.stockCode`, `corpName`, `corpCode`
**전제**: 공시는 **법정 종목코드**가 있으면 최우선 신뢰.

| 단계 | 처리 |
|------|------|
| 1 | `stockCode` blank → **스킵** (태그 없음) |
| 2 | `stocks.findByCode(stockCode)` 없으면 `Stock.create` + `dartCorpCode` |
| 3 | `article_stock_tags` UPSERT, `relevance=1.0`, `confidence=1.0`, `match_method=DART_CODE` |
| 4 | `tagged_by=AI` (자동 수집) |

**관계사·공시 본문만 있고 코드 없는 경우 (Future)**:
- `corpName` → `stocks.name` fuzzy match (Levenshtein ≥ 0.9)
- `match_method=DART_CORP_NAME`, `confidence=0.9`

**기존 코드**: `CollectDartDisclosuresUseCase.tagStock()` — IR-F03에서 메타 필드만 추가.

---

### 7.2 Lane B — 일반 기사 (RSS / NEWS_OUTLET)

**입력**: SUMMARIZED `Article` + `AiSummarizerPort.SummaryResult.stockTags`
**트리거**: `SummarizeRssArticlesUseCase.summarizeArticle()` **직후**

| 단계 | 처리 |
|------|------|
| 1 | AI `stockTags` 파싱 (이미 `OllamaSummarizerAdapter`) |
| 2 | 종목당: code 6자리(한국) / 심볼(미국) 정규화 |
| 3 | `InstrumentValidator.validate(code)` → 마스터 존재 또는 **auto-create 정책** (아래) |
| 4 | `relevance = relevanceScore` (AI), clamp 0~1 |
| 5 | `confidence = base_conf(AI_EXTRACT) × validation_multiplier` |
| 6 | 최대 `max_tags_per_article=5`, relevance 상위만 |
| 7 | `PersistArticleInstrumentsService.saveAll()` |

**Auto-create 정책 (v1)**:
- 한국 6자리 숫자 + AI name 있음 → `Stock.create` 허용
- 미국 심볼 1~5자 + NYSE/NASDAQ 휴리스틱 → 허용
- 그 외 → **저장 스킵** + `instrument_resolution_logs` WARN

**키워드 Fallback (IR-F16)**:
- AI stockTags 빈 배열 + `category in (STOCK, ECONOMY, TECH)` →
- `stocks` name index에서 제목·summary substring 매칭 (최대 2건, confidence ≤ 0.45)

---

### 7.3 Lane C — SNS / 텔레그램 (TELEGRAM)

**입력**: `SourceType.TELEGRAM` 기사, 동일 AI stockTags
**차이**: Lane B와 동일 파이프라인 + **소스 감점**


```text
confidence_final = confidence_lane_b × TELEGRAM_SOURCE_PENALTY
TELEGRAM_SOURCE_PENALTY = 0.75  (설정 가능)
```



| 추가 규칙 | 값 |
|-----------|-----|
| 단일 메시지 max tags | 3 (SNS는 노이즈) |
| 루머 키워드 ("찌라시", "단독", "폭등") | confidence × 0.5 또는 스킵 |
| 시그널 반영 threshold | confidence ≥ 0.70 만 NewsAgent 가중 100% |

**Constraints (Tradespace C1 유사)**:
- `TELEGRAM` + `match_method=KEYWORD_ONLY` → **금지** (환각·오매칭)

---

### 7.4 Lane D — 클러스터 집계 (Roll-up)

**입력**: `cluster_id`, `article_cluster_members`, 멤버별 `article_stock_tags`
**원칙**: 클러스터에 **직접 AI 종목 추론하지 않음** — 기사 링크의 가중 합.

**집계 공식**:


```text
raw_score(cluster, stock_id) =
  Σ over members m:
    similarity(m) × relevance(m, stock) × confidence(m, stock) × importance(m)

normalized_score = raw_score / max(raw_score over all stocks)   // 0~1

저장 조건:
  - normalized_score ≥ CLUSTER_INSTRUMENT_MIN_SCORE (default 0.15)
  - contributing_articles ≥ 1
  - 상위 K=5 종목만 (cluster_instrument_links)
```



| 가중치 | 기본값 | 설명 |
|--------|--------|------|
| `similarity` | member.similarity | centroid 유사도 |
| `relevance` | tag.relevance | 기사–종목 관련도 |
| `confidence` | tag.confidence | Lane 신뢰도 |
| `importance` | article.importanceScore | 0~1 |

**공시 클러스터** (`content_type=DISCLOSURE`):
- 동일 `stock_id` 멤버가 많으면 score 급상승 — 별도 boost `×1.2` (cap 1.0).

**재계산 트리거**:
- `AssignArticleToClusterUseCase` absorb/create 후
- `article_stock_tags` 변경 시 (해당 article의 `cluster_id` 조회)
- 스케줄 5분 백필 (stale `computed_at` &gt; 1h)

---

## 8. 신뢰도·유효성 모델

### 8.1 MatchMethod enum

| 값 | 설명 | 기본 confidence 상한 |
|----|------|---------------------|
| `DART_CODE` | 공시 종목코드 | 1.0 |
| `DART_CORP_NAME` | 공시 법인명 매칭 | 0.9 |
| `AI_EXTRACT` | LLM stockTags | 0.85 |
| `KEYWORD` | 종목명 substring | 0.45 |
| `ADMIN_MANUAL` | 관리자 수동 | 1.0 |
| `CLUSTER_AGGREGATE` | 집계 전용 (cluster 테이블) | N/A (별도 score) |

### 8.2 Confidence 계산 (Lane B 예시)


```text
base = 0.80  // AI_EXTRACT
validation_multiplier:
  - code in stocks AND name fuzzy match AI name     → 1.0
  - code in stocks AND name mismatch                → 0.85
  - auto-created stock                              → 0.75
  - keyword fallback only                           → 0.45

confidence = min(1.0, base × validation_multiplier × source_penalty)
```



### 8.3 소비처별 threshold

| 소비처 | min confidence | 비고 |
|--------|----------------|------|
| NewsAgent 팩터 | 0.50 | 미만 기사 제외 |
| NewsAgent TELEGRAM | 0.70 | SNS 추가 |
| 클러스터 링크 저장 | 0.15 (normalized) | 상위 K |
| `/analysis` 뉴스 리스트 | 0.35 | 참고용 표시 |
| 시그널 자동 트리거 (Future) | 0.65 | Semi-auto 전제 |

### 8.4 다종목·상충 처리

| 상황 | 정책 |
|------|------|
| 한 기사에 BUY/SELL 상충 종목 | 각각 저장, Aggregator는 **종목별** 시그널 (기존) |
| 거시 이슈 10종목 태그 | 상위 5 relevance만 저장 |
| 클러스터 1위·2위 점수 차 &lt; 0.1 | UI "복합 이슈" 라벨, 1위만 시그널 기본 |

---

## 9. 데이터 아키텍처 및 DB 설계

### 9.1 ERD (개념)


```text
articles ─────┬──── article_stock_tags ───── stocks
              │         (확장)
              │
              └──── article_cluster_members ─── article_clusters
                                              │
                                              └── cluster_instrument_links ─── stocks
```



### 9.2 Flyway V32 — `article_stock_tags` 확장


```sql
-- V32__instrument_resolution.sql

ALTER TABLE article_stock_tags
    ADD COLUMN match_method VARCHAR(30) NOT NULL DEFAULT 'AI_EXTRACT'
        COMMENT 'DART_CODE | AI_EXTRACT | KEYWORD | ADMIN_MANUAL | DART_CORP_NAME'
        AFTER tagged_by,
    ADD COLUMN confidence DOUBLE NOT NULL DEFAULT 0.5
        COMMENT '매칭 신뢰도 0.0~1.0'
        AFTER match_method,
    ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP
        AFTER created_at;

-- 기존 DART 태그 백필
UPDATE article_stock_tags ast
INNER JOIN articles a ON a.id = ast.article_id
SET ast.match_method = 'DART_CODE',
    ast.confidence = 1.0,
    ast.relevance = 1.0
WHERE a.content_type = 'DISCLOSURE' AND a.source_type = 'DART';

CREATE INDEX idx_ast_stock_confidence ON article_stock_tags (stock_id, confidence);
CREATE INDEX idx_ast_article ON article_stock_tags (article_id);
```



### 9.3 Flyway V32 — `cluster_instrument_links`


```sql
CREATE TABLE cluster_instrument_links (
    cluster_id          BIGINT NOT NULL,
    stock_id            BIGINT NOT NULL,
    relevance_score     DOUBLE NOT NULL COMMENT '0~1 normalized',
    raw_score           DOUBLE NOT NULL COMMENT '집계 전 점수',
    article_count       INT NOT NULL DEFAULT 0 COMMENT '기여 기사 수',
    top_similarity      DOUBLE NULL COMMENT '최고 멤버 유사도',
    match_method        VARCHAR(30) NOT NULL DEFAULT 'CLUSTER_AGGREGATE',
    computed_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (cluster_id, stock_id),
    CONSTRAINT fk_cil_cluster FOREIGN KEY (cluster_id) REFERENCES article_clusters(id) ON DELETE CASCADE,
    CONSTRAINT fk_cil_stock FOREIGN KEY (stock_id) REFERENCES stocks(id) ON DELETE CASCADE,
    INDEX idx_cil_stock_score (stock_id, relevance_score DESC),
    INDEX idx_cil_cluster_score (cluster_id, relevance_score DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
  COMMENT='클러스터-종목 집계 링크';
```



### 9.4 Flyway V32 — Resolution 로그 (선택, P1)


```sql
CREATE TABLE instrument_resolution_logs (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    article_id      BIGINT NULL,
    cluster_id      BIGINT NULL,
    stock_code      VARCHAR(20) NULL,
    lane            VARCHAR(20) NOT NULL COMMENT 'DART | NEWS | TELEGRAM | CLUSTER',
    outcome         VARCHAR(20) NOT NULL COMMENT 'SUCCESS | SKIPPED | FAILED',
    match_method    VARCHAR(30) NULL,
    confidence      DOUBLE NULL,
    message         VARCHAR(500) NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_irl_article (article_id),
    INDEX idx_irl_created (created_at)
) ENGINE=InnoDB ... COMMENT='디버그·품질 추적 (append-only)';
```



### 9.5 Phase 1.1 — 코인 (예정 V33)


```sql
ALTER TABLE stocks
    ADD COLUMN asset_type VARCHAR(10) NOT NULL DEFAULT 'EQUITY'
        COMMENT 'EQUITY | CRYPTO' AFTER market;

-- BTC, ETH 시드 별도 migration
```



### 9.6 도메인 모델 변경

**`StockTag` (domain)** 확장:


```kotlin
data class StockTag(
    val id: Long? = null,
    val articleId: Long,
    val stockId: Long,
    val relevance: Double,
    val confidence: Double,      // NEW
    val matchMethod: MatchMethod, // NEW
    val taggedBy: TagSource,
    val createdAt: Instant,
    val updatedAt: Instant? = null,
)
```



**신규 `ClusterInstrumentLink` (domain)**:


```kotlin
data class ClusterInstrumentLink(
    val clusterId: Long,
    val stockId: Long,
    val relevanceScore: Double,
    val rawScore: Double,
    val articleCount: Int,
    val topSimilarity: Double?,
    val computedAt: Instant,
)
```



---

## 10. AI 프롬프트 및 NER 레이어

### 10.1 기존 프롬프트 (V20 `SUMMARIZE_NEWS`)

이미 `stockTags` JSON 스키마 포함:


```json
"stockTags": [{"stockCode": "005930", "stockName": "삼성전자", "relevanceScore": 0.95}]
```



**IR 변경 없음** — **저장 경로만 추가** (IR-F04).

### 10.2 프롬프트 보강 (v1.1, 선택)

`SUMMARIZE_NEWS` system에 추가 지시:


```text
- 종목 언급이 없으면 stockTags는 빈 배열 [].
- 확실하지 않은 종목은 포함하지 말 것.
- 한국 종목코드는 6자리 숫자만.
- 거시 뉴스는 직접 영향 받는 종목 최대 3개.
- 텔레그램·비공식 출처성 문구는 relevanceScore를 0.6 이하로.
```



### 10.3 검증 레이어 (`InstrumentValidator`)

| 검사 | 실패 시 |
|------|---------|
| code format KR | 6 digits |
| code format US | 1~5 uppercase |
| stock exists | auto-create or skip |
| name similarity | code↔name Levenshtein &lt; 0.7 → confidence 감점 |
| duplicate (article, stock) | UPSERT (relevance/confidence 더 높은 쪽) |

---

## 11. API 설계

### 11.1 공개 API

| Method | Path | 설명 |
|--------|------|------|
| GET | `/api/v1/clusters/{id}/instruments` | 클러스터 연관 종목 Top K |
| GET | `/api/v1/clusters/trending?withInstruments=true` | 트렌딩 + 대표 종목 1~3 |
| GET | `/api/v1/stocks/{code}/clusters` | 종목 역방향 클러스터 (trending_score 순) |
| GET | `/api/v1/articles/{id}/instruments` | 기사 연관 종목 + confidence |

**응답 DTO 예 (`ClusterInstrumentDto`)**:


```json
{
  "stockCode": "005930",
  "stockName": "삼성전자",
  "market": "KOSPI",
  "relevanceScore": 0.82,
  "confidence": 0.91,
  "articleCount": 7,
  "matchMethod": "CLUSTER_AGGREGATE"
}
```



### 11.2 Admin API

| Method | Path | 설명 |
|--------|------|------|
| POST | `/api/v1/admin/articles/{id}/instruments` | 수동 태그 추가 |
| DELETE | `/api/v1/admin/articles/{id}/instruments/{stockId}` | 수동 제거 |
| POST | `/api/v1/admin/clusters/{id}/recompute-instruments` | 집계 재실행 |
| POST | `/api/v1/admin/instruments/backfill` | 무태그 기사 배치 Resolution |
| GET | `/api/v1/admin/instruments/stats` | 커버리지 통계 |

### 11.3 기존 API 확장

| API | 확장 |
|-----|------|
| `GET /api/v1/clusters/{id}` (`ClusterDetailResponse`) | `instruments: List<ClusterInstrumentDto>` |
| `GET /api/v1/stocks/{code}/news-by-date` | `relevance`, `confidence`, `matchMethod` 필드 |
| `GET /api/v1/stocks/{code}/news-density` | confidence-weighted count (IR-F17) |

---

## 12. 상태 머신 및 배치 워크플로우

### 12.1 기사 Resolution (논리 상태)


```text
[Article SUMMARIZED]
       │
       ▼
  RESOLUTION_PENDING  (tags 없음)
       │
       ├── Lane A/B/C 실행
       │
       ├── SUCCESS (≥1 tag) ──► RESOLVED
       │
       └── SKIPPED (0 tag)  ──► NO_INSTRUMENT (로그만)
```



DB 컬럼 추가는 **선택** (`articles.instrument_status`). v1은 **태그 존재 여부**로 판단.

### 12.2 클러스터 집계


```text
[Cluster member added/removed]
       │
       ▼
  CLUSTER_INSTRUMENTS_STALE
       │
       ▼
  RecomputeClusterInstrumentsUseCase
       │
       ▼
  cluster_instrument_links UPSERT (delete old + insert top K)
```



### 12.3 스케줄러 (`ScrapingScheduler` 추가)

| Job | 주기 | UseCase |
|-----|------|---------|
| `scheduleArticleInstrumentBackfill` | 10분 | 무태그 SUMMARIZED 100건 |
| `scheduleClusterInstrumentRecompute` | 5분 | stale cluster 50건 |
| (기존) `scheduleArticleClustering` | 2분 | 변경 없음, **후킹만 추가** |

---

## 13. 프론트엔드 설계

### 13.1 `/analysis` (byul) — IR-F12


```
┌─────────────────────────────────────────────────────────────┐
│ [삼성전자] [TSLA] ...                                        │
├──────────────────────────────┬──────────────────────────────┤
│  CandlestickChart            │ RelatedIssuesPanel (NEW)      │
│                              │ 🔥 실적 발표 이슈 (5건)       │
│                              │    005930 82% · 000660 41%   │
│                              ├──────────────────────────────┤
│                              │ StockNewsSidebar (기존)       │
│                              │ 2026-05-18 뉴스...            │
├──────────────────────────────┴──────────────────────────────┤
│  SignalPanel                                                 │
└─────────────────────────────────────────────────────────────┘
```



**컴포넌트**:
- `RelatedIssuesPanel.tsx` — `GET /stocks/{code}/clusters`
- `ClusterInstrumentChips.tsx` — code, score, 클릭 → cluster detail modal

### 13.2 트렌딩 / 피드 — IR-F13

`TrendingClusterCard` 하단:


```text
[ECONOMY] 삼성전자 1Q 실적 (8건)
종목: 삼성전자 · SK하이닉스
```



### 13.3 Admin — IR-F15

`/dashboard/clusters/{id}`:
- 탭 **연관 종목** — score bar, 기여 기사 수, 재집계 버튼
- 멤버 기사별 tags 인라인 편집

### 13.4 뱃지 규칙

| confidence | UI |
|------------|-----|
| ≥ 0.85 | (뱃지 없음) |
| 0.5~0.85 | "참고" |
| &lt; 0.5 | "낮은 신뢰도" 회색 |
| TELEGRAM | "SNS" 오렌지 |

---

## 14. 백엔드 클린 아키텍처

### 14.1 패키지 구조


```
application/instrument/
  ResolveArticleInstrumentsUseCase.kt      # Lane A/B/C 라우팅
  RecomputeClusterInstrumentsUseCase.kt    # Lane D
  BackfillArticleInstrumentsUseCase.kt
  GetClusterInstrumentsUseCase.kt
  GetStockClustersUseCase.kt
  service/
    PersistArticleInstrumentsService.kt
    InstrumentValidator.kt
    ClusterInstrumentScorer.kt

domain/instrument/
  MatchMethod.kt
  ClusterInstrumentLink.kt
  ClusterInstrumentLinkRepository.kt
  InstrumentResolutionLog.kt (optional)

infrastructure/persistence/instrument/
  ClusterInstrumentLinkEntity.kt
  ClusterInstrumentLinkRepositoryImpl.kt
  InstrumentResolutionLogEntity.kt
```



### 14.2 UseCase 의사코드

**`ResolveArticleInstrumentsUseCase.execute(articleId)`**:


```kotlin
fun execute(articleId: Long): ResolutionResult {
    val article = articleRepository.findById(articleId) ?: return NotFound
    when {
        article.sourceType == DART && article.contentType == DISCLOSURE ->
            return dartLane.resolve(article)
        article.sourceType == TELEGRAM ->
            return newsLane.resolve(article, sourcePenalty = 0.75)
        article.sourceType == NEWS_OUTLET ->
            return newsLane.resolve(article, sourcePenalty = 1.0)
        else -> return Skipped("Unsupported source")
    }
}
```



**`RecomputeClusterInstrumentsUseCase.execute(clusterId)`**:


```kotlin
fun execute(clusterId: Long) {
    val members = memberRepository.findByClusterId(clusterId)
    val scores = clusterInstrumentScorer.score(members)
    linkRepository.replaceAll(clusterId, scores.topK(5))
}
```



### 14.3 기존 UseCase 수정 지점

| 파일 | 변경 |
|------|------|
| `SummarizeRssArticlesUseCase` | `summarizeArticle` 후 `resolveArticleInstruments.execute(id)` |
| `ProcessArticleUseCase` | 동일 (텔레그램) |
| `CollectDartDisclosuresUseCase.tagStock` | confidence/match_method 설정 |
| `AssignArticleToClusterUseCase` | absorb/create 후 `recomputeClusterInstruments` |
| `NewsAgentUseCase` | tag confidence 필터 + 가중 |

---

## 15. 기존 시스템 연동

### 15.1 클러스터링 PRD (F2)와의 관계

| 클러스터링 | IR |
|------------|-----|
| 주제 유사도로 묶음 | **종목 축 집계** |
| `trending_score` | 종목 칩 + `/analysis` |
| 자동 발행 규칙 | 변경 없음 (종목은 발행 조건에 **미포함** v1) |

### 15.2 byul PRD (SA-F06, SA-F07)

| SA-F07 요구 | IR 충족 |
|-------------|---------|
| `article_stock_tags` + `published_at` | Lane B/C로 **태그 채움** |
| 캔들 클릭 뉴스 | confidence 필터 optional |

### 15.3 Agent PRD

| 컴포넌트 | IR 입력 |
|----------|---------|
| NewsAgent | confidence ≥ threshold 기사만 |
| ChartAgent | 변경 없음 (주가) |
| PortfolioAgent | 변경 없음 |
| SignalAggregator | 간접 개선 |

### 15.4 Content Factory

| 항목 | 정책 |
|------|------|
| `SelectionMode.CLUSTERED` | IR-F19: 트렌딩 클러스터 → 멤버 기사 + **대표 종목 라벨** |
| Generated content | **Trading Signal 입력 금지** (제품선 분리) |

---

## 16. 구현 우선순위 및 마일스톤

### 16.1 Phase IR-1 (2주) — P0

| 주차 | 작업 |
|------|------|
| W1 | V32 migration, domain/entity, `PersistArticleInstrumentsService`, `InstrumentValidator` |
| W1 | DART 메타, `SummarizeRssArticles` 훅 |
| W2 | `RecomputeClusterInstruments`, cluster 훅, scheduler |
| W2 | API 4종, 단위 테스트 30+ |

**Exit criteria**: RSS 요약 기사 70% 태그, 클러스터 60% 대표 종목.

### 16.2 Phase IR-2 (1주) — P1

- `ProcessArticleUseCase` TELEGRAM lane
- `/analysis` RelatedIssuesPanel
- TrendingClusterCard chips
- NewsAgent confidence 가중
- Admin recompute/backfill

### 16.3 Phase IR-3 (2주) — P2

- KEYWORD fallback
- `stock_news_daily_summary` weighted
- `CLUSTERED` content job
- Resolution dashboard
- 코인 v1.1 (별도 PRD slice)

---

## 17. 비기능 요구사항

| 항목 | 요구 |
|------|------|
| 성능 | 기사 Resolution &lt; 200ms (AI 제외, DB only) |
| 성능 | 클러스터 집계 &lt; 500ms (멤버 ≤ 50) |
| 배치 | backfill 100건/10분, Ollama 부하 고려 |
| 멱등성 | 동일 (article, stock) UPSERT |
| 일관성 | 클러스터 집계 eventual consistency ≤ 5분 |
| 관측성 | `instrument_resolution_logs`, Micrometer counter |
| 장애 | AI stockTags 실패 → SKIPPED, 기사 파이프라인 **중단 없음** |

---

## 18. 보안·규제 요구사항

| 항목 | 대응 |
|------|------|
| 투자자문 오인 | UI "정보 제공·참고용", 시그널 disclaimer 유지 |
| SNS 루머 | TELEGRAM penalty + 낮은 confidence 표시 |
| Admin 태그 | JWT ADMIN, audit `tagged_by=ADMIN` |
| PII | 종목 매칭에 개인정보 없음 |

---

## 19. 성공 지표

| 지표 | Baseline (추정) | Target (IR-1 완료 후) |
|------|-----------------|------------------------|
| SUMMARIZED NEWS 태그율 | &lt; 10% | ≥ 70% |
| DISCLOSURE 태그율 | ~95% | 100% (메타 포함) |
| 활성 클러스터 대표 종목율 | 0% | ≥ 60% |
| `/analysis` 뉴스 0건 비율 | 높음 | 50% 감소 |
| NewsAgent non-neutral (태그 종목) | 낮음 | 30% ↑ |
| Admin 수동 수정율 | — | &lt; 5% (품질 양호 시) |

---

## 20. 리스크 및 대응

| 리스크 | 영향 | 대응 |
|--------|------|------|
| AI 종목 환각 | 잘못된 시그널 | 마스터 검증 + confidence cap |
| Auto-create 오종목 | DB 오염 | v1 한국 6자리만 auto-create |
| 클러스터·종목 불일치 | UX 혼란 | "복합 이슈" 라벨, 복수 칩 |
| TELEGRAM 노이즈 | 피드 오염 | penalty + 시그널 threshold |
| 성능 (대형 클러스터) | 지연 | 멤버 100 cap, 비동기 recompute |
| V 번호 충돌 | migration 실패 | LOCK.md DEV-DB lane 확인 |

---

## 21. Eval 검증 케이스

| ID | 입력 | 기대 |
|----|------|------|
| E01 | DART 005930 공시 | tag 1건, confidence=1, DART_CODE |
| E02 | RSS "삼성전자 실적" | 005930, confidence≥0.7 |
| E03 | RSS 거시 "금리 인하" 종목 없음 | stockTags [] 또는 0 tag |
| E04 | TELEGRAM "삼성 간다" | tag confidence ≤ 0.75×base |
| E05 | 클러스터 5건 모두 삼성 태그 | cluster link 삼성 1위 ≥0.7 |
| E06 | 클러스터 멤버 태그 0 | cluster instruments empty |
| E07 | Admin 잘못된 태그 삭제 | recompute 후 1위 변경 |
| E08 | GET stocks/005930/clusters | relevance_score DESC |
| E09 | NewsAgent | confidence 0.3 기사 제외 |
| E10 | US TSLA RSS | stock TSLA NASDAQ, 저장 |

---

## 22. 변경 이력

| 버전 | 날짜 | 변경 내용 |
|------|------|-----------|
| v1.0.0 | 2026-05-19 | 초안 — Instrument Resolution PRD (4 Lane, DB, API, UI, 마일스톤) |

---

## 부록 A. 설정값 (`application.yml`)


```yaml
instrument-resolution:
  article:
    max-tags-per-article: 5
    ai-extract-base-confidence: 0.80
    keyword-max-confidence: 0.45
    auto-create-korean: true
    auto-create-us: true
  source-penalty:
    telegram: 0.75
    news-outlet: 1.0
    dart: 1.0
  cluster:
    min-normalized-score: 0.15
    top-k: 5
    disclosure-boost: 1.2
    recompute-stale-hours: 1
  news-agent:
    min-confidence: 0.50
    telegram-min-confidence: 0.70
  backfill:
    batch-size: 100
    interval-ms: 600000
```


## 부록 B. LOCK.md 슬롯 제안

| Lane | 슬롯 ID | 담당 범위 |
|------|---------|-----------|
| DEV-DB | DEV-BE-IR-001 | V32 migration |
| DEV-BE | DEV-BE-IR-002 | Article lanes + persist |
| DEV-BE | DEV-BE-IR-003 | Cluster recompute + API |
| DEV-FE | DEV-FE-IR-001 | analysis + trending chips |

## 부록 C. 관련 코드 (As-Is 앵커)

| 영역 | 파일 |
|------|------|
| DART 태깅 | `CollectDartDisclosuresUseCase.kt` |
| RSS 요약 | `SummarizeRssArticlesUseCase.kt` |
| 클러스터 | `AssignArticleToClusterUseCase.kt` |
| byul UI | `frontend/src/app/analysis/page.tsx` |
| NewsAgent | `NewsAgentUseCase.kt` |
| stock_tags 스키마 | `V2__extend_schema_for_curation.sql` |
