# 📋 PRD: 종목 차트 × 뉴스 분석 (Stock Chart News Analysis)

**버전**: v1.0.0  
**작성일**: 2026-03-15  
**최종 수정일**: 2026-03-15  
**작성자**: Product Team  
**상태**: 기획 검토(Planning Review)  
**상위 PRD**: [multi-source-investment-insight-prd.md](./multi-source-investment-insight-prd.md) (v1.3.0)  
**레퍼런스**: [byul.ai](https://byul.ai), [TradingView Lightweight Charts](https://tradingview.github.io/lightweight-charts/)  
**검토 예정일**: 2026-03-22

---

## 목차

1. [배경 및 동기](#1-배경-및-동기)
2. [제품 비전](#2-제품-비전)
3. [사용자 페르소나](#3-사용자-페르소나)
4. [문제 정의](#4-문제-정의)
5. [핵심 기능 정의](#5-핵심-기능-정의)
6. [UX/UI 설계](#6-uxui-설계)
7. [데이터 아키텍처 & DB 스키마](#7-데이터-아키텍처--db-스키마)
8. [API 명세](#8-api-명세)
9. [뉴스-종목-시간 매핑 엔진](#9-뉴스-종목-시간-매핑-엔진)
10. [외부 데이터 연동](#10-외부-데이터-연동)
11. [프론트엔드 컴포넌트 설계](#11-프론트엔드-컴포넌트-설계)
12. [백엔드 구현 설계](#12-백엔드-구현-설계)
13. [마일스톤 및 로드맵](#13-마일스톤-및-로드맵)
14. [비기능 요구사항](#14-비기능-요구사항)
15. [리스크 및 대응](#15-리스크-및-대응)
16. [보안 요구사항](#16-보안-요구사항)
17. [에러 및 실패 시나리오](#17-에러-및-실패-시나리오)
18. [성공 지표](#18-성공-지표)
19. [변경 이력](#19-변경-이력)

---

## 1. 배경 및 동기

### 1.1 byul.ai에서 얻은 인사이트

[byul.ai](https://byul.ai)는 **주가 캔들 차트와 뉴스를 시간축으로 매핑**하는 핵심 기능을 제공합니다:

```
┌─────────────────────────────────────────────────────────────────────┐
│  📊 byul.ai 핵심 UX 분석                                           │
│                                                                     │
│  1. 관심종목 빠른 접근 탭                                            │
│     [NVDA] [AAPL] [TSLA] [PLTR]  ← 가로 탭, 빠른 전환              │
│                                                                     │
│  2. 캔들스틱 차트 + 기간 선택                                        │
│     [1일] [5일] [1달] [6달] [YTD]  ← 기간별 캔들 해상도 변경        │
│     ┌───────────────────────────┐                                   │
│     │  📈 캔들 차트              │  ← 인터랙티브 캔들차트            │
│     │     ▏▍ ▎ ▌               │     클릭 시 해당 날짜 뉴스 표시    │
│     │  ▏▎ ▍▎▌ ▍▌ ▍▎           │                                   │
│     └──────────┬────────────────┘                                   │
│                │ 캔들 클릭                                           │
│                ▼                                                     │
│  3. 해당 시간대 뉴스 목록                                            │
│     ┌───────────────────────────┐                                   │
│     │ TSLA | 2026년 3월 10일     │                                   │
│     │                           │                                   │
│     │ 📰 10년물 국채 금리 상승…  │  ← 종목 관련 뉴스, 시간순 정렬    │
│     │ barchart.com · 4일 전      │                                   │
│     │                           │                                   │
│     │ 📰 테슬라 주가 약세 속…    │  ← 출처 + 게시 시간 표시          │
│     │ barchart.com · 4일 전      │                                   │
│     └───────────────────────────┘                                   │
│                                                                     │
│  핵심 가치: "주가가 움직인 이유를 즉시 확인"                          │
└─────────────────────────────────────────────────────────────────────┘
```

### 1.2 TeleNews와의 시너지

현재 TeleNews는 이미 다음을 보유하고 있어 **byul.ai 스타일 기능의 구현 기반이 탄탄**합니다:

| 기존 자산 | 활용 방안 |
|----------|----------|
| `articles` 통합 콘텐츠 테이블 | 뉴스 + 공시 + 리서치를 종목별로 필터링 |
| `article_stock_tags` 종목 매핑 | 기사-종목 관련도(relevance) 기반 매핑 |
| `stocks` 종목 마스터 | 종목 검색 + 코드 매핑 |
| `stock_prices` 테이블 설계 완료 | 캔들 차트 데이터 소스 (PRD v1.3.0) |
| AI 요약 + 감성 분석 | 차트 위 뉴스 요약 + 긍정/부정 표시 |
| ContentType 필터링 | 차트 뉴스에서 뉴스/공시/리서치 구분 표시 |
| DART 공시 수집 파이프라인 | 공시 → 자동 종목 매핑 → 차트 위 공시 마커 |

### 1.3 기존 종목 타임라인과의 차별점

```
[기존] 종목 타임라인 (/stocks/[code])
  - 텍스트 기반 시간순 리스트
  - 가격 정보 없음
  - 뉴스-주가 인과관계 확인 불가

[신규] 종목 차트 × 뉴스 분석 (/analysis)
  ✅ 캔들스틱 차트 시각화 (가격 흐름 직관적)
  ✅ 캔들 클릭 → 해당 날짜 뉴스 (인과관계 확인)
  ✅ 관심종목 빠른 전환 (탭 형태)
  ✅ 공시/리서치 차트 마커 오버레이
  ✅ 뉴스 감성별 색상 구분
  ✅ 기간 선택 (1일/5일/1달/6달/YTD/1년)
```

---

## 2. 제품 비전

### 2.1 비전 선언문

> **"주가 차트 위에서 뉴스를 읽고, 움직임의 이유를 즉시 파악하는 투자 분석 경험"**

### 2.2 핵심 가치 제안

```
사용자 관점:
  "왜 이 주식이 오늘 떨어졌지?" 
    → 차트에서 캔들 클릭 
    → "아, 이 공시 때문이구나" 
    → 인사이트 확인 
    → 매매 결정

기존 방식:                              TeleNews 방식:
  네이버 증권에서 차트 확인              차트에서 캔들 클릭 한 번으로
  → 별도 탭에서 뉴스 검색               해당 날짜 관련 뉴스/공시/리서치
  → DART에서 공시 검색                   모두 한 화면에서 확인
  → 증권사 리포트 검색
  → 시간대 매칭을 수동으로
```

---

## 3. 사용자 페르소나

### 페르소나 1: 개인 투자자 김민수 (35세, 직장인)

| 항목 | 내용 |
|------|------|
| **역할** | 국내 주식 중심 중기 투자자 |
| **니즈** | 보유 종목의 주가 변동 원인을 빠르게 파악 |
| **현재 행동** | 네이버증권 차트 → 별도 탭에서 뉴스 검색 → DART 공시 확인 |
| **불편함** | 3~4개 서비스를 오가며 수동으로 시간대 대조 |
| **기대** | 차트에서 캔들 한 번 클릭으로 해당 날짜 관련 콘텐츠 확인 |

### 페르소나 2: 주식 초보 이지은 (28세, 직장인)

| 항목 | 내용 |
|------|------|
| **역할** | 최근 투자 시작한 초보 투자자 |
| **니즈** | 주가가 왜 움직이는지 이해하고 싶음 |
| **현재 행동** | 주식 커뮤니티에서 정보 수집, 진위 판단 어려움 |
| **불편함** | 어떤 뉴스가 중요한지, 주가에 영향을 줬는지 판단 불가 |
| **기대** | 뉴스 중요도/감성 표시로 의미 있는 정보 빠르게 파악 |

### 페르소나 3: 관리자 박준영 (30세, 서비스 운영자)

| 항목 | 내용 |
|------|------|
| **역할** | TeleNews 서비스 운영/관리 |
| **니즈** | 종목 분석 기능의 데이터 품질 모니터링 |
| **현재 행동** | 뉴스 큐레이션, 소스 관리, 분류 규칙 운영 |
| **기대** | 뉴스-종목 매핑 품질 확인, 주가 데이터 수집 상태 모니터링 |

---

## 4. 문제 정의

### 4.1 사용자 문제

| # | 문제 | 심각도 | 빈도 |
|---|------|--------|------|
| SA-1 | **주가 움직임의 원인 파악 어려움**: 차트만 봐서는 왜 올랐거나 떨어졌는지 알 수 없음 | 🔴 높음 | 매일 |
| SA-2 | **분산된 정보 소스**: 주가 차트(증권사), 뉴스(포털), 공시(DART)를 별도로 확인해야 함 | 🔴 높음 | 매일 |
| SA-3 | **시간대 매칭 어려움**: 뉴스 발행 시각과 주가 변동 시점을 수동으로 대조해야 함 | 🟠 중간 | 매일 |
| SA-4 | **관심종목 빠른 전환 불가**: 여러 종목을 분석할 때 매번 검색을 반복해야 함 | 🟡 낮음 | 매일 |
| SA-5 | **뉴스 중요도 판단 어려움**: 어떤 뉴스가 실제로 주가에 영향을 줬는지 구분 불가 | 🟠 중간 | 매일 |

### 4.2 기존 TeleNews에서의 Gap

```
현재 TeleNews:
  ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
  │  뉴스 피드   │     │  종목 타임라인 │     │  공시 목록   │
  │  (카테고리별) │     │  (텍스트 리스트)│     │  (날짜별)    │
  └──────┬──────┘     └──────┬──────┘     └──────┬──────┘
         │                    │                    │
         └────────────────────┼────────────────────┘
                              │
                     ❌ 가격 차트 없음
                     ❌ 시간축 매핑 없음
                     ❌ 관심종목 빠른 전환 없음

목표:
  ┌─────────────────────────────────────────────────────────┐
  │                   종목 분석 페이지                        │
  │                                                         │
  │  [관심종목 탭]  → 빠른 종목 전환                         │
  │  [캔들 차트]    → 가격 시각화 + 뉴스 마커               │
  │  [뉴스 패널]    → 선택 날짜의 관련 콘텐츠               │
  │  [인사이트]     → AI 기반 움직임 원인 분석               │
  │                                                         │
  │  ✅ 가격 + 뉴스 + 공시 + 리서치 한 화면 통합             │
  │  ✅ 캔들 클릭 → 시간축 매핑 뉴스                         │
  │  ✅ 관심종목 빠른 전환                                    │
  └─────────────────────────────────────────────────────────┘
```

---

## 5. 핵심 기능 정의

### 5.1 기능 목록

| ID | 기능 | 우선순위 | Phase | 설명 |
|----|------|---------|-------|------|
| **SA-F01** | 종목 분석 메뉴 (사이드바) | P0 | 3.5 | "기타" 카테고리 하단에 "🔍 종목 분석" 메뉴 추가 |
| **SA-F02** | 관심종목 빠른 탭 | P0 | 3.5 | 자주 보는 종목을 탭으로 빠르게 전환 (최대 10개) |
| **SA-F03** | 종목 검색 + 추가 | P0 | 3.5 | 종목 이름/코드 검색 → 관심종목 탭 추가 |
| **SA-F04** | 캔들스틱 차트 | P0 | 3.5 | 인터랙티브 캔들 차트 (OHLCV) + 기간 선택 |
| **SA-F05** | 기간 선택 필터 | P0 | 3.5 | 1일/5일/1달/6달/YTD/1년 기간 선택 |
| **SA-F06** | 캔들 클릭 → 뉴스 표시 | P0 | 3.5 | 특정 캔들 클릭 시 해당 날짜 뉴스/공시/리서치 표시 |
| **SA-F07** | 뉴스-종목-시간 매핑 | P0 | 3.5 | `article_stock_tags` + `published_at` 기반 시간축 매핑 |
| **SA-F08** | 콘텐츠 유형별 아이콘/뱃지 | P1 | 3.5 | 뉴스(📰)/공시(📋)/리서치(📊) 구분 뱃지 |
| **SA-F09** | 감성 분석 색상 표시 | P1 | 3.5 | 긍정(초록)/부정(빨강)/중립(회색) 뉴스 구분 |
| **SA-F10** | 차트 위 뉴스 마커 오버레이 | P1 | 4 | 캔들 위에 뉴스 밀도 표시 (마커/점) |
| **SA-F11** | 거래량 차트 | P1 | 4 | 캔들 하단 거래량 바 차트 |
| **SA-F12** | 차트 위 공시 마커 (HIGH 등급) | P2 | 4 | 중요 공시 발생 날짜에 ⚠️ 마커 표시 |
| **SA-F13** | AI 움직임 원인 분석 | P2 | 4+ | 선택 날짜의 주가 변동 원인 AI 자동 요약 |
| **SA-F14** | 뉴스 영향도 스코어 | P2 | 4+ | 각 뉴스가 주가에 미친 영향도 점수 (AI) |
| **SA-F15** | 관심종목 알림 연동 | P2 | 4+ | 관심종목의 중요 뉴스/공시 발생 시 알림 |
| **SA-F16** | 주가-뉴스 상관관계 분석 | P3 | 5+ | 뉴스 감성 변화와 주가 변동의 상관관계 시각화 |

### 5.2 기능 상세: SA-F06 (캔들 클릭 → 뉴스 표시)

```
사용자 플로우:
  1. 종목 분석 페이지 진입
  2. 관심종목 탭에서 "TSLA" 선택 (또는 검색)
  3. 캔들 차트 로드 (기본: 1달 기간)
  4. 특정 캔들 클릭 (예: 2026-03-10)
  5. 하단 뉴스 패널에 해당 날짜 TSLA 관련 뉴스 표시
     - 뉴스: "테슬라 주가 약세 속 360달러 풋옵션..." (barchart.com · 4일 전)
     - 공시: "분기 실적 보고서" (DART · 3일 전) [📋 공시]
     - 리서치: "목표가 하향 조정" (미래에셋 · 2일 전) [📊 리서치]
  6. 뉴스 클릭 → 기사 상세 페이지로 이동 (/articles/{id})

시스템 처리:
  캔들 클릭 이벤트
    → 날짜 추출 (2026-03-10)
    → API 호출: GET /api/v1/stocks/{code}/news-by-date?date=2026-03-10
    → articles JOIN article_stock_tags WHERE stock_code='TSLA' AND date='2026-03-10'
    → 결과 렌더링 (감성별 색상 + 콘텐츠유형 뱃지)
```

---

## 6. UX/UI 설계

### 6.1 네비게이션 구조 (사이드바 확장)

```
📡 전체 뉴스
──────────── 카테고리
💰 경제
📈 주식
₿  암호화폐
💱 외환
🏠 부동산
💻 IT/기술
🚀 스타트업
🏛️ 정치
🌍 해외
📌 기타
──────────── ⭐ 신규 섹션
🔍 종목 분석     ← NEW! 별도 섹션으로 분리
────────────
🔧 관리자
📰 뉴스피드로 이동
```

### 6.2 종목 분석 페이지 전체 레이아웃

```
┌─────────────────────────────────────────────────────────────────┐
│ 🔍 종목 분석                                                     │
│                                                                   │
│ ┌──────────────────────────────────────────────────────────────┐ │
│ │ 관심종목 탭 바                                                │ │
│ │ [삼성전자] [NVDA] [AAPL] [TSLA] [PLTR] [+종목 추가]          │ │
│ └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│ ┌──────────────────────────────────────────────────────────────┐ │
│ │ 종목 헤더                                                     │ │
│ │ 삼성전자 (005930) · KOSPI                                     │ │
│ │ ₩72,500  ▲ +1,200 (+1.68%)                                   │ │
│ │                                                               │ │
│ │ 기간: [1일] [5일] [1달*] [6달] [YTD] [1년]                    │ │
│ └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│ ┌──────────────────────────────────────────────────────────────┐ │
│ │ 📈 캔들스틱 차트                                               │ │
│ │                                                               │ │
│ │    ╻                                                          │ │
│ │   ┃█┃     ╻                                                   │ │
│ │   ┃█┃    ┃█┃   ╻     ● ← 뉴스 마커 (Phase 2)               │ │
│ │   ┃█┃    ┃█┃  ┃█┃    ╻                                      │ │
│ │  ╺┃█┃╸  ╺┃█┃╸ ┃█┃  ┃ ┃  ⚠️ ← 중요 공시 마커              │ │
│ │            ╹    ╹   ╺┃█┃╸                                    │ │
│ │   ┃▓┃    ┃▓┃  ┃▓┃  ┃▓┃  ┃▓┃  ← 거래량 바                  │ │
│ │ ──┴─┴────┴─┴──┴─┴──┴─┴──┴─┴── 시간축                       │ │
│ │  3/4    3/5   3/6   3/7   3/10  [선택: 3/10]                 │ │
│ └──────────────────────────────────────────────────────────────┘ │
│                                                                   │
│ ┌──────────────────────────────────────────────────────────────┐ │
│ │ 📰 관련 뉴스 · 2026년 3월 10일 (월)                           │ │
│ │                                                               │ │
│ │ ┌────────────────────────────────────────────────────────┐   │ │
│ │ │ 📰 NEWS · 🔴 부정                                      │   │ │
│ │ │ 테슬라 주가 약세 속 360달러 풋옵션 또는 역추종 ETF       │   │ │
│ │ │ 활용 전략 부각, 1분기 인도량 전망치 하회                 │   │ │
│ │ │ barchart.com · 4일 전 · 중요도 0.85                     │   │ │
│ │ └────────────────────────────────────────────────────────┘   │ │
│ │                                                               │ │
│ │ ┌────────────────────────────────────────────────────────┐   │ │
│ │ │ 📋 DISCLOSURE · ⚠️ HIGH                                │   │ │
│ │ │ [최대주주 변경] 테슬라코리아 — 주요사항보고서             │   │ │
│ │ │ DART · 3일 전 · 영향: 부정                               │   │ │
│ │ └────────────────────────────────────────────────────────┘   │ │
│ │                                                               │ │
│ │ ┌────────────────────────────────────────────────────────┐   │ │
│ │ │ 📊 RESEARCH · 📉 SELL                                   │   │ │
│ │ │ 미래에셋증권 — 목표가 하향 $280→$240                     │   │ │
│ │ │ 애널리스트: 김OO · 2일 전                                │   │ │
│ │ └────────────────────────────────────────────────────────┘   │ │
│ │                                                               │ │
│ │ * 실시간 데이터를 기반으로 제공되며, 시간대별로             │ │
│ │   뉴스가 없을 수 있습니다.                                 │ │
│ └──────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────┘
```

### 6.3 반응형 디자인

```
데스크톱 (≥1024px):
  ┌──────────┬────────────────────────┐
  │ Sidebar  │  종목 분석 페이지        │
  │          │  [탭] [차트] [뉴스]      │
  └──────────┴────────────────────────┘

태블릿 (768~1023px):
  ┌────────────────────────┐
  │  종목 분석 페이지        │
  │  [탭] [차트] [뉴스]      │
  │  (Sidebar 햄버거 메뉴)   │
  └────────────────────────┘

모바일 (<768px):
  ┌────────────────────┐
  │  [종목 탭 가로 스크롤] │
  │  [차트 - 전체 너비]   │
  │  [뉴스 목록 - 카드]   │
  └────────────────────┘
```

### 6.4 뉴스 카드 디자인 상세

```
┌──────────────────────────────────────────────────────┐
│ [📰 뉴스] [🔴 부정]                     중요도 ●●●●○ │
│                                                      │
│ 테슬라 주가 약세 속 360달러 풋옵션 또는 역추종 ETF    │
│ 활용 전략 부각, 1분기 인도량 전망치 하회              │
│                                                      │
│ 테슬라의 1분기 인도량이 시장 전망치를 크게 밑돌면서   │
│ 주가 하방 압력이 가중되고 있다. 일부 투자자들은...    │
│                                                      │
│ barchart.com · 2026-03-10 14:30 · 관련도 95%          │
│                                          [기사 보기 →] │
└──────────────────────────────────────────────────────┘

카드 변형:
  📰 NEWS     → 파란 좌측 보더 + 뉴스 아이콘
  📋 DISCLOSURE → 주황 좌측 보더 + 공시 아이콘 + 영향도 뱃지
  📊 RESEARCH  → 보라 좌측 보더 + 리서치 아이콘 + 투자의견/목표가
```

### 6.5 캔들 없는 날짜 / 뉴스 없는 날짜 처리

```
뉴스 없는 날짜 클릭 시:
  ┌──────────────────────────────────┐
  │  📰 관련 뉴스 · 2026년 3월 8일    │
  │                                  │
  │  (빈 상태 아이콘)                 │
  │  이 날짜에 해당 종목 관련         │
  │  뉴스가 없습니다.                 │
  │                                  │
  │  * 실시간 데이터를 기반으로 제공   │
  │    되며, 시간대별로 뉴스가 없을   │
  │    수 있습니다.                   │
  └──────────────────────────────────┘

주말/공휴일 (캔들 없는 날):
  차트에서 자동 스킵 (주말 캔들 없음, TradingView 기본 동작)
```

---

## 7. 데이터 아키텍처 & DB 스키마

### 7.1 기존 테이블 활용 (변경 없음)

> **핵심 원칙**: 가능한 한 기존 테이블을 최대한 재사용하고, 신규 테이블은 최소화합니다.

#### 직접 활용하는 기존 테이블

| 테이블 | 활용 | 쿼리 패턴 |
|--------|------|----------|
| `articles` | 뉴스/공시/리서치 콘텐츠 | `WHERE status IN ('PUBLISHED','AUTO_PUBLISHED') AND published_at BETWEEN ? AND ?` |
| `article_stock_tags` | 기사-종목 매핑 | `WHERE stock_id = ? AND article_id IN (...)` |
| `stocks` | 종목 마스터 (코드/이름/시장) | `WHERE code = ? AND is_active = TRUE` |
| `disclosure_details` | 공시 상세 (공시 유형, 영향도) | `LEFT JOIN WHERE article_id = ?` |
| `research_details` | 리서치 상세 (목표가, 투자의견) | `LEFT JOIN WHERE article_id = ?` |

#### ER 관계 (기존 테이블 기반)

```
stocks ─── 1:N ─── article_stock_tags ─── N:1 ─── articles
  │                                                  │
  │                                              1:1(opt)
  │                                         ┌────────┴────────┐
  │                                    disclosure_     research_
  │                                    details         details
  │
  └─── 1:N ─── stock_prices  ⭐ (신규 활용)
  └─── 1:N ─── user_watchlists  (Phase 4+)
```

### 7.2 신규 테이블: `stock_prices` (주가 데이터)

> ⚠️ `stock_prices`는 PRD v1.3.0에서 이미 설계되었으나 아직 구현 전입니다.  
> 이 기능에서 **실제 마이그레이션 + 데이터 수집**을 수행합니다.

```sql
-- V11__add_stock_prices.sql
-- 종목별 일봉 주가 데이터 (캔들 차트 + 인사이트 적중률 검증용)
-- ※ 실시간 시세가 아님 — 장 마감 후 일 1회 수집 또는 외부 API 호출

CREATE TABLE IF NOT EXISTS stock_prices (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드 (예: 005930, TSLA)',
    trade_date        DATE NOT NULL COMMENT '거래일',
    
    -- OHLCV 데이터 (캔들 차트 핵심)
    open_price        BIGINT NOT NULL COMMENT '시가 (원 또는 센트)',
    high_price        BIGINT NOT NULL COMMENT '고가',
    low_price         BIGINT NOT NULL COMMENT '저가',
    close_price       BIGINT NOT NULL COMMENT '종가',
    volume            BIGINT NOT NULL COMMENT '거래량',
    
    -- 보조 지표
    change_pct        DECIMAL(6,2) COMMENT '전일 대비 등락률 (%)',
    market_cap        BIGINT COMMENT '시가총액',
    
    -- 메타
    market            VARCHAR(20) NOT NULL DEFAULT 'KOSPI' COMMENT '시장 (KOSPI/KOSDAQ/NYSE/NASDAQ)',
    source            VARCHAR(50) NOT NULL DEFAULT 'KRX' COMMENT '데이터 소스',
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_stock_date (stock_code, trade_date),
    INDEX idx_trade_date (trade_date),
    INDEX idx_stock_code (stock_code),
    INDEX idx_market (market)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 7.3 신규 테이블: `user_favorite_stocks` (빠른 접근 관심종목)

> 이 테이블은 `user_watchlists` (Phase 4 사용자 인증 기반)와 별개로,  
> **비로그인 상태에서도 사용 가능한 로컬 + 서버 동기화 관심종목**입니다.  
> Phase 3.5에서는 **localStorage 기반 클라이언트 저장**으로 시작하고,  
> Phase 4에서 `user_watchlists`와 통합합니다.

```
Phase 3.5 (현재):
  - localStorage에 관심종목 저장 (stock_code 배열)
  - 최대 10개 제한
  - 비로그인 사용자도 사용 가능

Phase 4 (통합):
  - 로그인 사용자: user_watchlists 테이블과 동기화
  - 비로그인 사용자: localStorage 유지
  - 마이그레이션: localStorage → user_watchlists
```

### 7.4 신규 테이블: `stock_news_daily_summary` (뉴스 밀도 캐시)

> 캔들 차트 위 뉴스 마커 표시를 위해, 종목별·날짜별 뉴스 건수를 미리 집계해둡니다.

```sql
-- V11__add_stock_prices.sql (같은 마이그레이션에 포함)
CREATE TABLE IF NOT EXISTS stock_news_daily_summary (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드',
    summary_date      DATE NOT NULL COMMENT '집계 날짜',
    
    -- 콘텐츠 유형별 건수
    news_count        INT NOT NULL DEFAULT 0 COMMENT '뉴스 기사 수',
    disclosure_count  INT NOT NULL DEFAULT 0 COMMENT '공시 수',
    research_count    INT NOT NULL DEFAULT 0 COMMENT '리서치 수',
    total_count       INT NOT NULL DEFAULT 0 COMMENT '전체 콘텐츠 수',
    
    -- 감성 집계
    positive_count    INT NOT NULL DEFAULT 0,
    negative_count    INT NOT NULL DEFAULT 0,
    neutral_count     INT NOT NULL DEFAULT 0,
    
    -- 주요 키워드 (상위 5개)
    top_keywords      JSON COMMENT '["반도체","실적","AI"]',
    
    -- 최고 중요도 콘텐츠
    max_importance    DOUBLE NOT NULL DEFAULT 0.0,
    has_high_disclosure BOOLEAN NOT NULL DEFAULT FALSE COMMENT 'HIGH 등급 공시 존재 여부',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_stock_summary_date (stock_code, summary_date),
    INDEX idx_summary_date (summary_date),
    INDEX idx_stock_code (stock_code),
    INDEX idx_has_high_disclosure (has_high_disclosure)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 7.5 전체 ER 다이어그램 (종목 분석 기능 관점)

```
┌───────────────┐     1:N      ┌──────────────────┐
│    stocks     │──────────────│  stock_prices     │
│               │              │  (캔들 차트 데이터) │
│  code         │              │  trade_date       │
│  name         │              │  open/high/low/   │
│  market       │              │  close_price      │
│  dart_corp_   │              │  volume           │
│  code         │              │  change_pct       │
└───────┬───────┘              └──────────────────┘
        │
        │ 1:N                   1:N
        │              ┌───────────────────────┐
        ├──────────────│ article_stock_tags     │
        │              │ (기사-종목 매핑)        │
        │              │ stock_id, article_id   │
        │              │ relevance              │
        │              └──────────┬────────────┘
        │                         │ N:1
        │              ┌──────────┴────────────┐
        │              │      articles          │
        │              │  (통합 콘텐츠)          │
        │              │  content_type:         │
        │              │  NEWS|DISCLOSURE|      │
        │              │  RESEARCH              │
        │              │  published_at ←─── 시간축 매핑 핵심  │
        │              │  importance_score      │
        │              │  sentiment             │
        │              └──────────┬────────────┘
        │                    1:1(opt) │
        │              ┌─────────┴──┴────────┐
        │         disclosure_     research_
        │         details         details
        │         (공시 상세)     (리서치 상세)
        │
        │ 1:N
        ├──────────────┐
        │              │ stock_news_daily_summary
        │              │ (뉴스 밀도 캐시)
        │              │ stock_code, summary_date
        │              │ news_count, disclosure_count
        │              │ has_high_disclosure
        │              └───────────────────────
        │
        │ N:M (Phase 4+ via user_watchlists)
        └──── users (로그인 사용자 관심종목)
```

### 7.6 핵심 쿼리 패턴

#### 캔들 차트 데이터 조회

```sql
-- 특정 종목의 1달 캔들 데이터
SELECT trade_date, open_price, high_price, low_price, close_price, 
       volume, change_pct
FROM stock_prices
WHERE stock_code = '005930'
  AND trade_date BETWEEN DATE_SUB(CURDATE(), INTERVAL 1 MONTH) AND CURDATE()
ORDER BY trade_date ASC;
```

#### 캔들 클릭 → 해당 날짜 뉴스 조회 (핵심 쿼리)

```sql
-- 특정 종목 + 특정 날짜의 관련 콘텐츠
SELECT a.id, a.content_type, a.title, a.summary, a.original_url,
       a.importance_score, a.sentiment, a.published_at, a.category,
       ast.relevance,
       dd.disclosure_type, dd.impact_level, dd.impact_direction,
       rd.securities_firm, rd.target_price, rd.opinion
FROM articles a
JOIN article_stock_tags ast ON a.id = ast.article_id
JOIN stocks s ON ast.stock_id = s.id
LEFT JOIN disclosure_details dd ON a.id = dd.article_id AND a.content_type = 'DISCLOSURE'
LEFT JOIN research_details rd ON a.id = rd.article_id AND a.content_type = 'RESEARCH'
WHERE s.code = '005930'
  AND a.status IN ('PUBLISHED', 'AUTO_PUBLISHED')
  AND DATE(a.published_at) = '2026-03-10'
ORDER BY a.importance_score DESC, a.published_at DESC;
```

#### 차트 기간별 뉴스 밀도 조회 (마커용)

```sql
-- 1달 기간의 일별 뉴스 밀도 (차트 마커 표시용)
SELECT summary_date, total_count, news_count, disclosure_count, 
       research_count, has_high_disclosure, max_importance,
       positive_count, negative_count
FROM stock_news_daily_summary
WHERE stock_code = '005930'
  AND summary_date BETWEEN DATE_SUB(CURDATE(), INTERVAL 1 MONTH) AND CURDATE()
ORDER BY summary_date ASC;
```

#### 종목 검색

```sql
-- 종목 검색 (코드 또는 이름)
SELECT id, code, name, market, dart_corp_code
FROM stocks
WHERE is_active = TRUE
  AND (code LIKE '005930%' OR name LIKE '%삼성%')
ORDER BY 
  CASE WHEN code = '005930' THEN 0  -- 정확 매치 우선
       WHEN code LIKE '005930%' THEN 1
       ELSE 2 END,
  name ASC
LIMIT 10;
```

---

## 8. API 명세

### 8.1 종목 주가 API

```
# 캔들 차트 데이터 (OHLCV)
GET  /api/v1/stocks/{code}/prices
     Query:
       period: string  — "1D" | "5D" | "1M" | "6M" | "YTD" | "1Y"
       dateFrom?: string — "2026-01-01" (커스텀 범위)
       dateTo?: string   — "2026-03-15"
     Response: ApiResponse<StockPriceResponse>
     
     StockPriceResponse {
       stock: StockSummary,          // { code, name, market }
       prices: StockPrice[],         // OHLCV 배열
       latestPrice: StockPrice,      // 최신 가격 (헤더 표시용)
       periodLabel: string,          // "1개월" | "6개월" | ...
     }
     
     StockPrice {
       date: string,                 // "2026-03-10"
       open: number,
       high: number,
       low: number,
       close: number,
       volume: number,
       changePct: number | null,
     }
```

### 8.2 종목별 날짜 뉴스 API (핵심)

```
# 특정 종목 + 특정 날짜의 관련 콘텐츠
GET  /api/v1/stocks/{code}/news-by-date
     Query:
       date: string         — "2026-03-10" (필수)
       contentType?: string — "NEWS" | "DISCLOSURE" | "RESEARCH" (선택, 기본: 전체)
       size?: number        — 최대 결과 수 (기본: 20)
     Response: ApiResponse<StockNewsByDateResponse>
     
     StockNewsByDateResponse {
       stock: StockSummary,
       date: string,
       articles: StockDateArticle[],
       totalCount: number,
       priceInfo: {                   // 해당 날짜 주가 요약
         close: number,
         changePct: number,
         volume: number,
       } | null,
     }
     
     StockDateArticle {
       id: number,
       contentType: ContentType,
       title: string,
       summary: string,
       originalUrl: string | null,
       importanceScore: number,
       sentiment: Sentiment,
       relevanceScore: number,        // article_stock_tags.relevance
       publishedAt: string,
       sourceName: string,            // 출처 (barchart.com, DART 등)
       // content_type별 추가 정보
       disclosureDetail?: {
         disclosureType: string,
         impactLevel: string,
         impactDirection: string,
       },
       researchDetail?: {
         securitiesFirm: string,
         targetPrice: number | null,
         opinion: string | null,
       },
     }
```

### 8.3 뉴스 밀도 API (차트 마커용)

```
# 기간별 뉴스 밀도 데이터 (차트 마커/히트맵용)
GET  /api/v1/stocks/{code}/news-density
     Query:
       period: string       — "1M" | "6M" | "YTD" | "1Y"
       dateFrom?: string
       dateTo?: string
     Response: ApiResponse<NewsDensityResponse>
     
     NewsDensityResponse {
       stock: StockSummary,
       dailySummaries: DailySummary[],
     }
     
     DailySummary {
       date: string,
       totalCount: number,
       newsCount: number,
       disclosureCount: number,
       researchCount: number,
       hasHighDisclosure: boolean,    // ⚠️ 마커 표시용
       maxImportance: number,
       dominantSentiment: Sentiment,  // 해당 날짜 다수 감성
     }
```

### 8.4 종목 검색 API (기존 확장)

```
# 종목 검색 (관심종목 추가용)
GET  /api/v1/stocks/search
     Query:
       query: string        — 종목코드 또는 종목명 (부분 검색)
       market?: string      — "KOSPI" | "KOSDAQ" | "NYSE" | "NASDAQ"
       limit?: number       — 최대 결과 수 (기본: 10)
     Response: ApiResponse<StockSearchResult[]>
     
     StockSearchResult {
       code: string,
       name: string,
       market: string,
       marketDisplayName: string,
       latestPrice?: number,          // 최신 종가 (있으면)
       changePct?: number,            // 최신 등락률 (있으면)
     }
```

### 8.5 해외 주가 프록시 API (선택)

```
# 해외 종목 실시간/일봉 데이터 프록시
# 외부 API(Yahoo Finance, Alpha Vantage 등)를 프록시하여 CORS 해결
GET  /api/v1/stocks/{code}/prices/external
     Query:
       period: string
       source: string — "YAHOO" | "ALPHA_VANTAGE"
     Response: (stock_prices 테이블과 동일 구조)
     
     ※ 이 API는 stock_prices 테이블에 데이터가 없을 때 fallback으로 사용
     ※ 호출 결과를 stock_prices에 캐시 저장 (TTL: 1일)
```

---

## 9. 뉴스-종목-시간 매핑 엔진

### 9.1 매핑 전략

```
┌─────────────────────────────────────────────────────────────────┐
│                  뉴스-종목-시간 3차원 매핑                        │
│                                                                 │
│  축 1: 종목 (Stock)                                              │
│    ├─ DART 공시 → 100% 정확 매핑 (종목코드 포함)                 │
│    ├─ 리서치 → 100% 정확 매핑 (종목코드 포함)                    │
│    └─ 뉴스 → AI NER 기반 매핑 (85%+ 정확도)                     │
│                                                                 │
│  축 2: 시간 (Time)                                               │
│    ├─ published_at → 기사 발행 시각 (1차 매핑)                   │
│    ├─ created_at → 수집 시각 (발행 시각 없을 때 fallback)        │
│    └─ 매핑 해상도: 일 단위 (DATE(published_at))                  │
│                                                                 │
│  축 3: 관련도 (Relevance)                                        │
│    ├─ article_stock_tags.relevance (0.0~1.0)                    │
│    ├─ 정렬 우선순위: importance_score DESC → published_at DESC   │
│    └─ 필터: relevance ≥ 0.3 (노이즈 제거)                       │
└─────────────────────────────────────────────────────────────────┘
```

### 9.2 시간 매핑 해상도 정책

| 차트 기간 | 캔들 해상도 | 뉴스 매핑 기준 | 예시 |
|----------|-----------|---------------|------|
| **1일** | 5분봉 | 시간대별 (±1시간) | 09:00~10:00 사이 뉴스 |
| **5일** | 30분봉 | 일별 | 2026-03-10 뉴스 |
| **1달** | 일봉 | 일별 | 2026-03-10 뉴스 |
| **6달** | 일봉 | 일별 | 2026-03-10 뉴스 |
| **YTD** | 일봉 | 일별 | 2026-03-10 뉴스 |
| **1년** | 주봉 | 주별 (월~금) | 2026-03-10~14 뉴스 |

> ⚠️ **Phase 3.5에서는 일봉(일별) 매핑만 지원합니다.**  
> 5분봉/30분봉/주봉은 Phase 4+에서 지원 예정입니다.

### 9.3 뉴스 밀도 캐시 업데이트 전략

```
트리거 1: 새 기사 수집 시 (articles INSERT → article_stock_tags INSERT)
  → 해당 stock_code + DATE(published_at)의 stock_news_daily_summary UPSERT

트리거 2: 일일 배치 (매일 02:00)
  → 전날 전체 stock_news_daily_summary 재집계 (정합성 보장)

트리거 3: 수동 재집계 (어드민 트리거)
  → 특정 종목 또는 전체 재집계
```

```sql
-- UPSERT 패턴 (새 기사 수집 시)
INSERT INTO stock_news_daily_summary 
  (stock_code, summary_date, news_count, disclosure_count, research_count, 
   total_count, positive_count, negative_count, neutral_count, max_importance, has_high_disclosure)
SELECT 
  s.code,
  DATE(a.published_at),
  SUM(CASE WHEN a.content_type = 'NEWS' THEN 1 ELSE 0 END),
  SUM(CASE WHEN a.content_type = 'DISCLOSURE' THEN 1 ELSE 0 END),
  SUM(CASE WHEN a.content_type = 'RESEARCH' THEN 1 ELSE 0 END),
  COUNT(*),
  SUM(CASE WHEN a.sentiment = 'POSITIVE' THEN 1 ELSE 0 END),
  SUM(CASE WHEN a.sentiment = 'NEGATIVE' THEN 1 ELSE 0 END),
  SUM(CASE WHEN a.sentiment = 'NEUTRAL' THEN 1 ELSE 0 END),
  MAX(a.importance_score),
  MAX(CASE WHEN dd.impact_level = 'HIGH' THEN 1 ELSE 0 END)
FROM articles a
JOIN article_stock_tags ast ON a.id = ast.article_id
JOIN stocks s ON ast.stock_id = s.id
LEFT JOIN disclosure_details dd ON a.id = dd.article_id
WHERE s.code = ? AND DATE(a.published_at) = ?
  AND a.status IN ('PUBLISHED', 'AUTO_PUBLISHED')
GROUP BY s.code, DATE(a.published_at)
ON DUPLICATE KEY UPDATE
  news_count = VALUES(news_count),
  disclosure_count = VALUES(disclosure_count),
  research_count = VALUES(research_count),
  total_count = VALUES(total_count),
  positive_count = VALUES(positive_count),
  negative_count = VALUES(negative_count),
  neutral_count = VALUES(neutral_count),
  max_importance = VALUES(max_importance),
  has_high_disclosure = VALUES(has_high_disclosure),
  updated_at = CURRENT_TIMESTAMP;
```

---

## 10. 외부 데이터 연동

### 10.1 주가 데이터 수집 전략

| 시장 | 소스 | 방법 | 비용 | 데이터 | 수집 주기 |
|------|------|------|------|--------|----------|
| **KOSPI/KOSDAQ** | KRX 정보데이터 | REST API | 무료 | OHLCV 일봉 | 장 마감 후 18:00 |
| **KOSPI/KOSDAQ** | 한국투자증권 API | REST API | 무료 (API 신청) | OHLCV 일봉 + 실시간 | 실시간 (Phase 4+) |
| **NYSE/NASDAQ** | Yahoo Finance (yfinance) | Python 크롤링 | 무료 | OHLCV 일봉 | 장 마감 후 08:00 (KST) |
| **NYSE/NASDAQ** | Alpha Vantage | REST API | 무료 (25 calls/day) | OHLCV 일봉 | 장 마감 후 08:00 (KST) |
| **전체** (fallback) | TradingView Widget | 클라이언트 위젯 | 무료 | 실시간 차트 | 클라이언트 직접 |

### 10.2 Phase 3.5 데이터 전략 (MVP)

```
Phase 3.5 MVP:
  ┌──────────────────────────────────────────────┐
  │  옵션 A: TradingView Lightweight Charts      │
  │  + 자체 stock_prices 데이터                   │
  │                                              │
  │  장점: 완전한 커스터마이징, 캔들 클릭 이벤트   │
  │  단점: 데이터 수집 파이프라인 필요             │
  │                                              │
  │  데이터 소스:                                 │
  │  - 한국: KRX API (무료, 일봉)                 │
  │  - 해외: Yahoo Finance API (무료, 일봉)       │
  │  - 수집: 장 마감 후 1일 1회 배치              │
  └──────────────────────────────────────────────┘

  ┌──────────────────────────────────────────────┐
  │  옵션 B: TradingView Advanced Widget (embed) │
  │  + 뉴스 패널은 자체 구현                      │
  │                                              │
  │  장점: 데이터 수집 불필요, 실시간 차트         │
  │  단점: 캔들 클릭 이벤트 커스터마이징 제한       │
  │       TradingView 로고 표시 필수              │
  └──────────────────────────────────────────────┘

  ➡️ 권장: 옵션 A (TradingView Lightweight Charts)
     - 오픈소스 (Apache 2.0 라이선스)
     - 캔들 클릭 이벤트 완전 지원
     - 커스텀 마커/오버레이 가능
     - npm: lightweight-charts@4.x
```

### 10.3 주가 데이터 수집 파이프라인

```
┌──────────────┐   ┌──────────────┐   ┌──────────────┐
│  KRX API     │   │ Yahoo Finance│   │ Alpha Vantage│
│  (한국 주식) │   │ (미국 주식)  │   │ (fallback)   │
└──────┬───────┘   └──────┬───────┘   └──────┬───────┘
       │                  │                  │
       ▼                  ▼                  ▼
┌─────────────────────────────────────────────────────┐
│         StockPriceCollectorService                   │
│                                                     │
│  - 스케줄: 한국 18:00, 미국 08:00 (KST)             │
│  - 종목 범위: stocks 테이블에서 is_active=TRUE       │
│  - 중복 방지: UNIQUE KEY (stock_code, trade_date)    │
│  - 누락 보정: 지난 7일간 빠진 날짜 자동 보정         │
│  - 에러 처리: 3회 재시도 → 실패 시 관리자 알림       │
└──────────────────────┬──────────────────────────────┘
                       │
                       ▼
               ┌──────────────┐
               │ stock_prices │
               │   테이블      │
               └──────────────┘
```

---

## 11. 프론트엔드 컴포넌트 설계

### 11.1 컴포넌트 트리

```
frontend/src/
├── app/
│   └── analysis/                          ⭐ 신규 라우트
│       └── page.tsx                       종목 분석 메인 페이지
│
├── features/
│   └── stock-analysis/                    ⭐ 신규 feature 모듈
│       ├── api/
│       │   └── stockAnalysisApi.ts        주가/뉴스 API 클라이언트
│       ├── components/
│       │   ├── StockAnalysisPage.tsx       메인 페이지 컨테이너
│       │   ├── FavoriteStockTabs.tsx       관심종목 탭 바
│       │   ├── StockHeader.tsx            종목 헤더 (이름, 가격, 등락률)
│       │   ├── PeriodSelector.tsx          기간 선택 버튼 그룹
│       │   ├── CandlestickChart.tsx        캔들스틱 차트 (lightweight-charts)
│       │   ├── ChartNewsMarker.tsx         차트 위 뉴스 마커 (Phase 2)
│       │   ├── StockNewsByDate.tsx         날짜별 뉴스 패널
│       │   ├── StockNewsCard.tsx           개별 뉴스 카드 (감성/유형별)
│       │   ├── StockSearchDialog.tsx       종목 검색 다이얼로그
│       │   └── EmptyNewsState.tsx          뉴스 없음 빈 상태
│       ├── hooks/
│       │   ├── useStockPrices.ts           주가 데이터 조회 훅
│       │   ├── useStockNewsByDate.ts       날짜별 뉴스 조회 훅
│       │   ├── useNewsDensity.ts           뉴스 밀도 조회 훅
│       │   ├── useStockSearch.ts           종목 검색 훅
│       │   └── useFavoriteStocks.ts        관심종목 관리 훅 (localStorage)
│       ├── stores/
│       │   └── stockAnalysisStore.ts       상태 관리 (선택 종목, 기간, 날짜)
│       └── types/
│           └── stockAnalysis.types.ts      타입 정의
│
├── entities/
│   └── stock.ts                           기존 Stock 타입 확장
│
└── shared/
    └── hooks/
        └── useLocalStorage.ts             localStorage 훅 (관심종목용)
```

### 11.2 상태 관리 설계 (Zustand)

```typescript
// features/stock-analysis/stores/stockAnalysisStore.ts

interface StockAnalysisState {
  // 선택된 종목
  selectedStockCode: string | null;
  
  // 기간 선택
  period: StockPeriod; // '1D' | '5D' | '1M' | '6M' | 'YTD' | '1Y'
  
  // 선택된 날짜 (캔들 클릭)
  selectedDate: string | null; // '2026-03-10'
  
  // 관심종목 (localStorage 동기화)
  favoriteStocks: FavoriteStock[]; // { code, name, market }[]
  
  // 액션
  setSelectedStock: (code: string) => void;
  setPeriod: (period: StockPeriod) => void;
  setSelectedDate: (date: string | null) => void;
  addFavoriteStock: (stock: FavoriteStock) => void;
  removeFavoriteStock: (code: string) => void;
  reorderFavoriteStocks: (stocks: FavoriteStock[]) => void;
}
```

### 11.3 TanStack Query 키 설계

```typescript
// features/stock-analysis/hooks/queryKeys.ts

export const stockAnalysisKeys = {
  all: ['stock-analysis'] as const,
  
  // 주가 데이터
  prices: () => [...stockAnalysisKeys.all, 'prices'] as const,
  price: (code: string, period: string) => 
    [...stockAnalysisKeys.prices(), code, period] as const,
  
  // 날짜별 뉴스
  newsByDate: () => [...stockAnalysisKeys.all, 'news-by-date'] as const,
  newsByDateForStock: (code: string, date: string) => 
    [...stockAnalysisKeys.newsByDate(), code, date] as const,
  
  // 뉴스 밀도
  density: () => [...stockAnalysisKeys.all, 'density'] as const,
  densityForStock: (code: string, period: string) => 
    [...stockAnalysisKeys.density(), code, period] as const,
  
  // 종목 검색
  search: (query: string) => [...stockAnalysisKeys.all, 'search', query] as const,
};
```

### 11.4 CandlestickChart 컴포넌트 상세

```typescript
// features/stock-analysis/components/CandlestickChart.tsx
// TradingView Lightweight Charts 기반

interface CandlestickChartProps {
  stockCode: string;
  period: StockPeriod;
  prices: StockPrice[];
  newsDensity?: DailySummary[];        // 뉴스 마커 데이터
  selectedDate: string | null;
  onCandleClick: (date: string) => void;  // 캔들 클릭 이벤트
}

// lightweight-charts API 활용:
// 1. createChart() → 차트 인스턴스 생성
// 2. addCandlestickSeries() → 캔들 데이터 설정
// 3. addHistogramSeries() → 거래량 바 차트
// 4. subscribeCrosshairMove() → 마우스 이동 이벤트
// 5. subscribeClick() → 캔들 클릭 이벤트 ← 핵심!
// 6. createPriceLine() → 현재가 수평선
// 7. 마커 (markers): 뉴스 밀도에 따른 마커 표시
```

---

## 12. 백엔드 구현 설계

### 12.1 Clean Architecture 구조

```
backend/src/main/kotlin/com/telenews/

├── domain/
│   └── stock/
│       ├── Stock.kt                   (기존)
│       ├── StockPrice.kt              ⭐ 신규 도메인 엔티티
│       ├── StockNewsDailySummary.kt    ⭐ 신규 도메인 엔티티
│       ├── StockPriceRepository.kt     ⭐ 신규 포트
│       └── StockNewsSummaryRepository.kt ⭐ 신규 포트
│
├── application/
│   └── stock/usecase/
│       ├── GetStockPricesUseCase.kt    ⭐ 주가 조회
│       ├── GetStockNewsByDateUseCase.kt ⭐ 날짜별 뉴스 (핵심!)
│       ├── GetNewsDensityUseCase.kt    ⭐ 뉴스 밀도 조회
│       ├── SearchStocksUseCase.kt      (기존 확장)
│       └── UpdateNewsSummaryUseCase.kt ⭐ 뉴스 밀도 갱신
│
├── infrastructure/
│   ├── persistence/stock/
│   │   ├── StockPriceJpaEntity.kt      ⭐ JPA 엔티티
│   │   ├── StockPriceJpaRepository.kt  ⭐ Spring Data
│   │   ├── StockPriceRepositoryImpl.kt ⭐ 어댑터
│   │   ├── StockNewsDailySummaryJpaEntity.kt  ⭐
│   │   └── StockNewsDailySummaryRepositoryImpl.kt ⭐
│   ├── external/
│   │   ├── KrxPriceClient.kt          ⭐ KRX 주가 수집
│   │   └── YahooFinancePriceClient.kt  ⭐ 해외 주가 수집
│   └── scheduler/
│       └── StockPriceScheduler.kt      ⭐ 주가 수집 스케줄러
│
└── presentation/
    └── rest/stock/
        └── StockAnalysisController.kt  ⭐ API 컨트롤러
```

### 12.2 도메인 엔티티

```kotlin
// domain/stock/StockPrice.kt
data class StockPrice(
    val id: Long? = null,
    val stockCode: String,
    val tradeDate: LocalDate,
    val openPrice: Long,
    val highPrice: Long,
    val lowPrice: Long,
    val closePrice: Long,
    val volume: Long,
    val changePct: BigDecimal?,
    val market: String,
    val source: String,
    val createdAt: Instant = Instant.now(),
)

// domain/stock/StockNewsDailySummary.kt
data class StockNewsDailySummary(
    val id: Long? = null,
    val stockCode: String,
    val summaryDate: LocalDate,
    val newsCount: Int,
    val disclosureCount: Int,
    val researchCount: Int,
    val totalCount: Int,
    val positiveCount: Int,
    val negativeCount: Int,
    val neutralCount: Int,
    val topKeywords: List<String>,
    val maxImportance: Double,
    val hasHighDisclosure: Boolean,
)
```

### 12.3 핵심 UseCase: GetStockNewsByDateUseCase

```kotlin
class GetStockNewsByDateUseCase(
    private val articleRepository: ArticleRepository,
    private val stockRepository: StockRepository,
    private val stockPriceRepository: StockPriceRepository,
) {
    fun execute(stockCode: String, date: LocalDate, contentType: ContentType? = null): StockNewsByDateResult {
        val stock = stockRepository.findByCode(stockCode)
            ?: throw DomainException.StockNotFound(stockCode)
        
        // 1. 해당 날짜 + 종목 관련 기사 조회
        val articles = articleRepository.findByStockCodeAndDate(
            stockCode = stockCode,
            date = date,
            contentType = contentType,
            statuses = listOf(ArticleStatus.PUBLISHED, ArticleStatus.AUTO_PUBLISHED),
            minRelevance = 0.3,  // 노이즈 제거
        )
        
        // 2. 해당 날짜 주가 정보
        val priceInfo = stockPriceRepository.findByCodeAndDate(stockCode, date)
        
        return StockNewsByDateResult(
            stock = stock,
            date = date,
            articles = articles,
            totalCount = articles.size,
            priceInfo = priceInfo,
        )
    }
}
```

---

## 13. 마일스톤 및 로드맵

### Phase 3.5: 종목 분석 기반 구축 (3주)

| 주차 | 작업 | 담당 | 산출물 |
|------|------|------|--------|
| **W1** | V11 마이그레이션 (stock_prices + stock_news_daily_summary) | Backend | DB 스키마 |
| **W1** | StockPrice/StockNewsSummary 도메인 엔티티 + Repository 포트 | Backend | 도메인 레이어 |
| **W1** | JPA 엔티티 + Repository 구현체 | Backend | 인프라 레이어 |
| **W1** | KRX/Yahoo Finance 주가 수집 클라이언트 | Backend | 외부 연동 |
| **W2** | GetStockPricesUseCase + GetStockNewsByDateUseCase | Backend | 유즈케이스 |
| **W2** | GetNewsDensityUseCase + UpdateNewsSummaryUseCase | Backend | 유즈케이스 |
| **W2** | StockAnalysisController (4개 API 엔드포인트) | Backend | REST API |
| **W2** | 주가 수집 스케줄러 (StockPriceScheduler) | Backend | 자동 수집 |
| **W3** | 종목 분석 페이지 (/analysis) + Sidebar 메뉴 추가 | Frontend | 라우트 |
| **W3** | CandlestickChart (lightweight-charts) + 캔들 클릭 이벤트 | Frontend | 차트 |
| **W3** | FavoriteStockTabs + StockSearchDialog | Frontend | 관심종목 |
| **W3** | StockNewsByDate + StockNewsCard + PeriodSelector | Frontend | 뉴스 패널 |

### Phase 4: 고도화 (Phase 4 인사이트와 병행)

| 작업 | 산출물 |
|------|--------|
| 차트 위 뉴스 마커 오버레이 (SA-F10) | ChartNewsMarker |
| 거래량 차트 통합 (SA-F11) | Volume histogram |
| 차트 위 공시 마커 (SA-F12) | ⚠️ disclosure marker |
| user_watchlists 연동 (SA-F15) | 로그인 사용자 관심종목 동기화 |
| 5분봉/주봉 지원 | 다중 캔들 해상도 |

### Phase 5+: AI 고도화

| 작업 | 산출물 |
|------|--------|
| AI 움직임 원인 분석 (SA-F13) | 날짜별 AI 요약 |
| 뉴스 영향도 스코어 (SA-F14) | 뉴스-주가 상관분석 |
| 주가-뉴스 상관관계 시각화 (SA-F16) | 감성-주가 오버레이 차트 |

### 전체 타임라인

```
Phase 3.5 (W1~W3) ████████████░░░░░░░░  종목 분석 MVP (차트+뉴스 매핑)
Phase 4   (W4~W8) ░░░░░░░░████████████  마커 오버레이 + 관심종목 동기화
Phase 5+  (W9+)   ░░░░░░░░░░░░░░░░████  AI 움직임 분석 + 상관관계
```

---

## 14. 비기능 요구사항

### 14.1 성능

| 지표 | 목표값 | 비고 |
|------|--------|------|
| 캔들 차트 로드 (p95) | ≤ 500ms | stock_prices 쿼리 + 렌더링 |
| 캔들 클릭 → 뉴스 표시 (p95) | ≤ 300ms | API 호출 + 렌더링 |
| 종목 검색 응답 (p95) | ≤ 200ms | LIKE 검색 + 인덱스 |
| 차트 인터랙션 (줌/패닝) | 60fps | lightweight-charts Canvas |
| stock_prices 쿼리 (1년 데이터) | ≤ 50ms | UNIQUE KEY 활용 |

### 14.2 데이터

| 항목 | 목표 |
|------|------|
| 한국 주가 데이터 지연 | ≤ 1일 (장 마감 후 당일 수집) |
| 미국 주가 데이터 지연 | ≤ 1일 (미국 장 마감 후 수집) |
| stock_prices 데이터 보존 기간 | 최소 2년 (730일) |
| stock_news_daily_summary 갱신 주기 | 실시간 (새 기사 수집 시) + 일일 배치 |

---

## 15. 리스크 및 대응

| # | 리스크 | 확률 | 영향 | 대응 |
|---|--------|------|------|------|
| R1 | Yahoo Finance API 차단/변경 | 🟡 중간 | 🟠 높음 | Alpha Vantage fallback + TradingView widget 대안 |
| R2 | KRX API 서비스 중단 | 🟢 낮음 | 🔴 높음 | 한국투자증권 API 대안 + 캐시 데이터 활용 |
| R3 | 뉴스-종목 매핑 정확도 낮음 | 🟡 중간 | 🟡 중간 | relevance 0.3 이상만 표시 + AI 정확도 개선 |
| R4 | lightweight-charts 버전 호환 이슈 | 🟢 낮음 | 🟡 중간 | 버전 고정 + 래퍼 컴포넌트 추상화 |
| R5 | 해외 종목 뉴스 부족 | 🟡 중간 | 🟡 중간 | RSS 소스 확장 + 영문 뉴스 수집 강화 |

---

## 16. 보안 요구사항

| # | 요구사항 | 설명 | 우선순위 |
|---|---------|------|---------|
| SEC-1 | **API Rate Limiting** | 종목 주가/뉴스 API에 분당 60회 호출 제한 (IP 기반) | P0 |
| SEC-2 | **외부 API Key 보호** | KRX/Yahoo Finance API Key는 서버 사이드에서만 사용, 클라이언트 노출 금지 | P0 |
| SEC-3 | **입력값 검증** | 종목코드 형식 검증 (한국: 6자리 숫자, 미국: 1-5자리 영문), 날짜 형식 검증 | P0 |
| SEC-4 | **SQL Injection 방지** | LIKE 검색 시 파라미터 바인딩 필수 (`?` 플레이스홀더), 동적 쿼리 금지 | P0 |
| SEC-5 | **localStorage 보안** | 관심종목 데이터만 저장, 민감 정보(토큰 등) 저장 금지 | P1 |
| SEC-6 | **CORS 설정** | `/api/v1/stocks/**` 엔드포인트 CORS 허용 도메인 명시적 설정 | P0 |
| SEC-7 | **데이터 캐시 무효화** | stock_prices 캐시 TTL 설정 (1일), 오래된 데이터 자동 갱신 | P1 |

---

## 17. 에러 및 실패 시나리오

### 17.1 외부 API 실패

| 시나리오 | 증상 | 대응 | 사용자 안내 |
|---------|------|------|-----------|
| KRX API 타임아웃 | 주가 데이터 수집 실패 | 3회 재시도 (30초 간격) → 실패 시 관리자 알림 | "주가 데이터를 불러오는 중입니다. 잠시 후 다시 시도해주세요." |
| Yahoo Finance 차단 | 해외 주가 수집 불가 | Alpha Vantage fallback 자동 전환 | 차트에 "데이터 소스: Alpha Vantage" 표시 |
| 모든 외부 API 실패 | 신규 주가 데이터 없음 | 기존 캐시 데이터로 차트 렌더링 | "최신 데이터를 가져올 수 없습니다. 마지막 업데이트: {날짜}" |

### 17.2 내부 시스템 실패

| 시나리오 | 증상 | 대응 | 사용자 안내 |
|---------|------|------|-----------|
| DB 연결 실패 | API 500 에러 | Circuit Breaker 패턴, 캐시 서빙 | "일시적 오류가 발생했습니다. 잠시 후 다시 시도해주세요." |
| 뉴스 밀도 캐시 불일치 | 마커와 실제 뉴스 수 불일치 | 일일 배치로 정합성 보정 | 사용자에게 표시하지 않음 (백그라운드 보정) |
| 종목 마스터 미등록 | 검색 결과 없음 | 관리자에게 종목 추가 요청 알림 | "해당 종목을 찾을 수 없습니다. 관리자에게 문의해주세요." |

### 17.3 사용자 에러

| 시나리오 | 대응 |
|---------|------|
| 잘못된 종목코드 입력 | 입력 형식 검증 + "올바른 종목코드를 입력해주세요" 안내 |
| 관심종목 10개 초과 시도 | "관심종목은 최대 10개까지 등록 가능합니다. 기존 종목을 삭제 후 추가해주세요." |
| 주말/공휴일 캔들 클릭 | 차트에서 자동 스킵 (주말 캔들 미표시, TradingView 기본 동작) |
| 뉴스 없는 날짜 캔들 클릭 | EmptyNewsState 컴포넌트 표시: "이 날짜에 해당 종목 관련 뉴스가 없습니다." |

---

## 18. 성공 지표

### Phase 3.5 완료 시

| 지표 | 목표값 | 측정 방법 |
|------|--------|----------|
| 종목 분석 페이지 DAU | 전체 DAU의 ≥ 20% | GA4 페이지뷰 |
| 캔들 클릭률 | 페이지 방문 시 ≥ 60% | 클릭 이벤트 추적 |
| 뉴스 표시 성공률 | 클릭 시 1건 이상 뉴스 ≥ 70% | API 응답 추적 |
| 관심종목 평균 등록 수 | ≥ 3종목/유저 | localStorage 집계 |
| 종목 분석 → 기사 상세 이동률 | ≥ 30% | 페이지 이동 추적 |
| 평균 세션 시간 증가 | 기존 대비 +30% | GA4 세션 |

### Phase 4 완료 시

| 지표 | 목표값 | 측정 방법 |
|------|--------|----------|
| 차트 마커 클릭률 | ≥ 40% | 마커 클릭 이벤트 |
| 공시 마커 인지율 | ≥ 80% | 사용자 설문 |
| 관심종목 동기화 사용률 | 로그인 유저의 ≥ 50% | API 호출 추적 |

---

## 19. 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|------|------|----------|--------|
| v1.0.0 | 2026-03-15 | 초안 작성 — byul.ai 분석, 핵심 기능 정의, UX 설계, DB 스키마, API 명세, 뉴스-종목-시간 매핑 엔진, 프론트엔드/백엔드 구현 설계, 마일스톤 | Product Team |

---

> 📌 **검토 요청**: 본 PRD는 기획 검토(Planning Review) 상태입니다.  
> 검토 예정일: **2026-03-22**  
> 검토 시 확인 사항:
> 1. TradingView Lightweight Charts vs TradingView Widget 선택 타당성
> 2. 주가 데이터 소스 (KRX + Yahoo Finance) 안정성
> 3. 뉴스-종목-시간 3차원 매핑의 일봉 단위 해상도 적정성
> 4. Phase 3.5 → Phase 4 기능 분리 기준 적절성
> 5. 사이드바 "종목 분석" 메뉴 위치 (기타 하단) 적절성
> 6. localStorage 기반 관심종목 → user_watchlists 통합 전략

---

## 부록: 기존 시스템과의 DB 연동 매트릭스

| 기존 테이블 | 이 기능에서의 역할 | 변경 필요 여부 |
|------------|-------------------|---------------|
| `articles` | 뉴스/공시/리서치 콘텐츠 소스 | ❌ 변경 없음 |
| `article_stock_tags` | 기사-종목 매핑 (핵심 JOIN) | ❌ 변경 없음 |
| `stocks` | 종목 마스터 (코드/이름/시장) | ❌ 변경 없음 (market 확장 완료) |
| `disclosure_details` | 공시 유형/영향도 정보 | ❌ 변경 없음 |
| `research_details` | 리서치 목표가/투자의견 | ❌ 변경 없음 |
| `themes` | 관련 없음 (이 기능은 종목 기반) | ❌ 변경 없음 |
| `category_rules` | 관련 없음 | ❌ 변경 없음 |
| `channels` | 뉴스 카드에 출처명 표시 시 JOIN | ❌ 변경 없음 |
| **`stock_prices`** | **캔들 차트 데이터** | ⭐ **신규 생성** |
| **`stock_news_daily_summary`** | **뉴스 밀도 캐시** | ⭐ **신규 생성** |

### 기존 도메인/인프라 코드 재사용

| 기존 코드 | 재사용 방법 |
|----------|-----------|
| `ArticleRepository.findByStockCodeAndDate()` | 새 메서드 추가 (기존 인터페이스 확장) |
| `StockRepository.findByCode()` | 그대로 사용 |
| `Article.contentType` | 뉴스 카드 유형 뱃지 표시 |
| `Article.sentiment` | 뉴스 카드 감성 색상 표시 |
| `Article.importanceScore` | 뉴스 정렬 + 중요도 표시 |
| `DisclosureDetail.impactLevel` | 공시 마커 HIGH 표시 |
| `ResearchDetail.targetPrice/opinion` | 리서치 카드 목표가/의견 표시 |
| `CONTENT_TYPE_MAP` (프론트) | 뉴스 카드 유형별 아이콘/색상 |
| `SENTIMENT_MAP` (프론트) | 뉴스 카드 감성 색상 |
| `useIntersectionObserver` | 뉴스 패널 무한스크롤 (많은 뉴스일 때) |

### 추후 확장: 뉴스-종목 매핑 고도화 (Phase 4+)

```
현재 매핑 방식:
  DART 공시 → 종목코드 직접 → article_stock_tags (relevance=1.0)
  리서치 → 종목코드 직접 → article_stock_tags (relevance=1.0)
  뉴스 → AI NER 추출 → article_stock_tags (relevance=0.5~0.95)

고도화 방향:
  1. 뉴스 → 직접 언급 종목 + 관련 종목 (예: 삼성전자 뉴스 → LG전자도 매핑)
  2. 업종 전체 영향 뉴스 (예: "반도체 수출 호조" → 삼성전자, SK하이닉스 모두)
  3. 글로벌 매크로 뉴스 (예: "미 금리 인상" → 전체 시장 매핑)
  4. AI 영향도 점수 (뉴스별 주가 영향 예측)
  5. 시간 정밀 매핑 (장중 뉴스 → 분봉 차트와 시각 매핑)
```
