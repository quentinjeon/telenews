# 📋 PRD: 에이전트 기반 투자 의사결정 시스템 (Agent-Based Trading System)

**버전**: v1.0.0  
**작성일**: 2026-03-16  
**최종 수정일**: 2026-03-16  
**작성자**: Product Team  
**상태**: 기획 검토(Planning Review)  
**상위 PRD**: [multi-source-investment-insight-prd.md](./multi-source-investment-insight-prd.md) (v1.3.1)  
**레퍼런스**:
- [openclaw-trade](https://github.com/quentinjeon/openclaw-trade.git) — 멀티에이전트 자동매매 시스템
- [MiroFish](https://github.com/666ghj/MiroFish) — 군집 지능 예측 엔진
- [byul.ai](https://byul.ai) — 종목 차트 × 뉴스 매핑  

**검토 예정일**: 2026-03-30

---

## 목차

1. [배경 및 동기](#1-배경-및-동기)
2. [제품 비전](#2-제품-비전)
3. [문제 정의](#3-문제-정의)
4. [사용자 페르소나](#4-사용자-페르소나)
5. [핵심 기능 정의](#5-핵심-기능-정의)
6. [에이전트 아키텍처 설계](#6-에이전트-아키텍처-설계)
7. [데이터 파이프라인 & 신호 체계](#7-데이터-파이프라인--신호-체계)
8. [UX/UI 설계](#8-uxui-설계)
9. [데이터 아키텍처 & DB 스키마](#9-데이터-아키텍처--db-스키마)
10. [API 명세](#10-api-명세)
11. [기술 스택 & 인프라](#11-기술-스택--인프라)
12. [마일스톤 및 로드맵](#12-마일스톤-및-로드맵)
13. [비기능 요구사항](#13-비기능-요구사항)
14. [리스크 및 대응](#14-리스크-및-대응)
15. [보안 요구사항](#15-보안-요구사항)
16. [멀티에이전트 협업 비전 (OpenClaw v2)](#16-멀티에이전트-협업-비전-openclaw-v2)
17. [성공 지표](#17-성공-지표)
18. [변경 이력](#18-변경-이력)

---

## 1. 배경 및 동기

### 1.1 openclaw-trade에서 얻은 인사이트

[openclaw-trade](https://github.com/quentinjeon/openclaw-trade.git)는 **멀티에이전트 기반 자동매매 시스템**으로, 5개 전문 에이전트가 파이프라인으로 연결되어 자동매매를 수행합니다:

```
[MarketAnalyzerAgent]  →  시장 데이터 수집 + 기술적 분석 (RSI, MACD, 볼린저)
        ↓ MarketAnalysis (BULLISH / BEARISH / NEUTRAL)
[StrategyAgent]        →  매매 전략 실행 및 신호 생성
        ↓ TradingSignal (BUY / SELL / HOLD)
[RiskManagerAgent]     →  리스크 평가 및 포지션 크기 결정
        ↓ ApprovedOrder
[ExecutionAgent]       →  거래소 실제 주문 실행
        ↓ TradeResult
[PortfolioAgent]       →  포트폴리오 성과 추적 및 리포트
```

**핵심 설계 원칙 (재활용)**:

| openclaw-trade 요소 | TeleNews 적용 |
|---------------------|---------------|
| 5개 전문 에이전트 파이프라인 | 3개 의사결정 에이전트 + 오케스트레이터 |
| MarketAnalyzer (RSI, MACD, 볼린저) | ChartAgent — 기술적 분석 기반 의사결정 |
| StrategyAgent (매매 전략) | 에이전트 간 합의 도출 레이어 |
| RiskManagerAgent (리스크 관리) | PortfolioAgent — 지갑/리스크 기반 의사결정 |
| ExecutionAgent (거래소 주문) | Phase 7+ 실매매 연동 (ccxt) |
| PortfolioAgent (성과 추적) | 의사결정 기록 + 적중률 자동 추적 |
| WebSocket 실시간 대시보드 | 에이전트 활동 실시간 모니터링 |
| 페이퍼트레이딩 모드 | 시뮬레이션 모드 (실거래 없이 검증) |

### 1.2 TeleNews × openclaw-trade 시너지

현재 TeleNews에는 openclaw-trade에 **없는 핵심 자산**이 있습니다:

```
TeleNews 보유 자산 (openclaw-trade에 없음):
  ✅ 4,000+ 뉴스/공시/리서치 기사 (AI 요약 + 감성 분석 완료)
  ✅ 종목-기사 매핑 (article_stock_tags)
  ✅ 테마 분류 체계 (12개 테마 + 30개 분류 규칙)
  ✅ DART 공시 실시간 수집 파이프라인
  ✅ 종목 차트 × 뉴스 분석 UI (캔들 + 뉴스 마커)
  ✅ 관심종목 관리 (localStorage → user_watchlists 예정)

openclaw-trade 보유 자산 (TeleNews에 없음):
  ✅ 멀티에이전트 파이프라인 아키텍처
  ✅ 기술적 분석 엔진 (RSI, MACD, 볼린저 밴드, MA)
  ✅ 리스크 관리 시스템 (포지션 크기, 일일 손실 한도)
  ✅ 거래소 연동 (ccxt — Binance, Upbit, Bybit, OKX)
  ✅ 페이퍼트레이딩 검증 시스템
  ✅ 실시간 WebSocket 모니터링
```

**통합 시 기대 효과**:

```
현재 TeleNews:
  정보 수집 → AI 요약 → 인간이 읽고 판단 → 증권앱에서 매매

목표 (Agent-Based):
  정보 수집 → AI 요약 → ⭐ 3개 에이전트가 각자 분석 
                       → ⭐ 에이전트 간 토론/합의
                       → ⭐ 종합 시그널 생성
                       → 인간에게 추천 (Phase 5~6)
                       → 자동 매매 실행 (Phase 7+)
```

### 1.3 왜 "3개 에이전트"인가?

openclaw-trade의 5개 에이전트는 **매매 실행 관점**의 분리이지만, 투자 **의사결정 관점**에서 보면 3가지 근본적인 판단 축이 있습니다:

```
의사결정 삼각형:

              📰 NewsAgent
           (뉴스/공시/리서치 기반)
              /         \
             /    합의    \
            /   도출 영역   \
           /                 \
    📊 ChartAgent ——————— 💰 PortfolioAgent
   (차트/기술적 지표)     (지갑/리스크/히스토리)
```

| 에이전트 | 입력 데이터 | 판단 관점 | 역할 |
|----------|-----------|-----------|------|
| **NewsAgent** | 뉴스, 공시, 리서치, 감성 | "이 종목에 대한 시장의 시선은?" | 펀더멘탈 + 이벤트 분석 |
| **ChartAgent** | 주가, 거래량, RSI, MACD, 볼린저 | "차트가 말하는 추세와 타이밍은?" | 기술적 분석 + 매매 타이밍 |
| **PortfolioAgent** | 보유종목, 매매이력, 손익, 리스크 | "현재 내 상황에서 이 매매가 적절한가?" | 리스크 관리 + 포트폴리오 균형 |

---

## 2. 제품 비전

### 2.1 비전 선언문

> **"뉴스를 읽는 에이전트, 차트를 분석하는 에이전트, 지갑을 관리하는 에이전트가 서로 토론하여 최적의 투자 의사결정을 도출하는 AI 투자 어드바이저 플랫폼"**

### 2.2 핵심 가치 제안

```
사용자 관점:
  "삼성전자를 사야 할까?"
    → NewsAgent: "DART 공시에 HBM 2.4조 투자 결정, 긍정적 뉴스 12건 (감성 +78)"
    → ChartAgent: "RSI 45, MACD 골든크로스 임박, 볼린저 하단 지지 확인"
    → PortfolioAgent: "현재 반도체 섹터 비중 25%, 추가 매수 시 30% 초과. 
                       최근 3건 반도체 매수 중 2건 수익 실현"
    → 합의: "⬆️ 매수 권장 (신뢰도 82%) — 단, 포지션 5% 이하 소량 매수 권장"

기존 방식:                              에이전트 방식:
  뉴스 읽기 (40분) ──────────────→ NewsAgent가 자동 분석 (10초)
  차트 분석 (20분) ──────────────→ ChartAgent가 자동 분석 (5초)
  포트폴리오 점검 (10분) ────────→ PortfolioAgent가 자동 점검 (3초)
  종합 판단 (내 직감) ───────────→ 3개 에이전트 합의 (2초)
  증권앱에서 매매 ───────────────→ 시그널 확인 → 원클릭 매매 (Phase 7+)
```

### 2.3 진화 단계 (점진적 자동화)

```
Phase 5 (현재 목표):  에이전트 시그널 표시 (정보 제공만)
  └ 인간이 최종 판단, 증권앱에서 수동 매매

Phase 6:  에이전트 토론 시각화 + 시뮬레이션
  └ 에이전트 간 대화 기록 열람, 페이퍼트레이딩 검증

Phase 7:  실매매 연동 (사용자 승인 기반)
  └ "실행하시겠습니까?" → 승인 → 거래소 주문 (ccxt)

Phase 8+ (OpenClaw v2):  멀티에이전트 자율 협업
  └ 에이전트들이 자율적으로 대화하며 의사결정
  └ 사용자는 전략 설정 + 모니터링
```

---

## 3. 문제 정의

### 3.1 사용자 문제

| # | 문제 | 심각도 | 현재 해결 수준 |
|---|------|--------|--------------|
| AT-1 | 뉴스/공시/리서치를 읽고도 **"그래서 사야 하나 팔아야 하나"** 판단이 안 됨 | 🔴 | TeleNews: 정보 제공만, 판단은 사용자 몫 |
| AT-2 | 뉴스 감성과 차트 기술적 지표를 **동시에 고려한 종합 판단**이 어려움 | 🔴 | 별개 서비스에서 각각 확인 (정보 통합 없음) |
| AT-3 | 과거 내 매매 판단이 **맞았는지 틀렸는지 추적 안 됨** | 🔴 | 의사결정 기록/추적 시스템 전무 |
| AT-4 | 내 포트폴리오 상황을 고려한 **개인화된 매매 추천**이 없음 | 🟠 | 일반적 시그널만 제공 (포트폴리오 맥락 무시) |
| AT-5 | 차트 분석(기술적 분석)을 할 줄 모르는 초보자에게 **진입 장벽** | 🟠 | RSI, MACD 등 직접 해석해야 함 |
| AT-6 | 여러 정보원(뉴스, 차트, 자산)을 오가며 **판단 시간 70분+** 소요 | 🟠 | TeleNews 종목 분석이 일부 해소 (30분) |

### 3.2 기술 문제 (openclaw-trade에서 확인된 한계)

| # | 문제 | 심각도 | 해결 방안 |
|---|------|--------|----------|
| TT-1 | openclaw-trade의 MarketAnalyzer가 **뉴스/공시 데이터를 활용하지 않음** | 🔴 | NewsAgent가 TeleNews의 articles 데이터 활용 |
| TT-2 | openclaw-trade에 **주가 데이터 수집기가 없음** | 🔴 | KRX/Yahoo Finance 수집기 구현 (Phase 3.5 미완) |
| TT-3 | 에이전트 간 **의사소통 프로토콜이 없음** (단순 파이프라인) | 🟠 | AgentMessage 프로토콜 설계 (Phase 6+ 비전) |
| TT-4 | 단일 전략 고정 — **시장 상황별 전략 전환이 없음** | 🟡 | 에이전트 합의 기반 동적 전략 선택 |

---

## 4. 사용자 페르소나

### 페르소나 1: 전략적 개인 투자자 김투자 (32세) — 핵심 타겟

| 항목 | 설명 |
|------|------|
| 직업 | IT 회사 개발자, 주식 투자 3년차 |
| 투자 스타일 | 중장기 가치 투자, 10~15개 종목 보유 |
| 현재 행동 | TeleNews로 뉴스/공시 확인 → 네이버증권 차트 → 증권앱 매매 (총 70분) |
| 핵심 니즈 | **"내가 분석할 시간이 없으니, AI가 종합 분석해서 시그널만 줘"** |
| 기대 1 | 관심종목에 대한 3가지 관점(뉴스/차트/포트폴리오) 종합 시그널 |
| 기대 2 | 과거 시그널 적중률을 보고 신뢰 판단 |
| 기대 3 | "왜 이 시그널인지" 에이전트별 근거 열람 |
| 미래 기대 | 시그널 확인 → 원클릭 매매 (거래소 연동) |

### 페르소나 2: 트레이딩 전문가 박트레이더 (29세) — 파워 유저

| 항목 | 설명 |
|------|------|
| 직업 | 전업 트레이더, 5년차 |
| 투자 스타일 | 단타 + 스윙, 기술적 분석 중심 |
| 현재 행동 | 차트 분석 50% + 뉴스 확인 30% + 수급 확인 20% |
| 핵심 니즈 | **"내 전략과 에이전트 전략을 비교하고, 페이퍼트레이딩으로 검증하고 싶음"** |
| 기대 1 | RSI, MACD, 볼린저 밴드 기반 ChartAgent의 분석 결과 상세 열람 |
| 기대 2 | 에이전트 시그널 vs 실제 주가 변동 백테스트 |
| 기대 3 | 페이퍼트레이딩 시뮬레이션 모드 |

### 페르소나 3: 주식 초보 이지은 (28세) — 성장 유저

| 항목 | 설명 |
|------|------|
| 직업 | 직장인, 투자 시작 6개월 |
| 투자 스타일 | 잘 모름, ETF + 대형주 위주 |
| 핵심 니즈 | **"무엇을 사야 하는지, 왜 사야 하는지 쉽게 알려줘"** |
| 기대 1 | 에이전트별 판단 근거를 쉬운 말로 설명 |
| 기대 2 | "지금 사면 위험할까요?" — 리스크 점수 |
| 기대 3 | 포트폴리오 건강도 자동 진단 |

---

## 5. 핵심 기능 정의

### 5.1 기능 목록

| ID | 기능 | 우선순위 | Phase | 설명 |
|----|------|---------|-------|------|
| **AT-F01** | NewsAgent 시그널 | P0 | 5 | 뉴스/공시/리서치 기반 종목별 매수/매도 시그널 |
| **AT-F02** | ChartAgent 시그널 | P0 | 5 | RSI, MACD, 볼린저, MA 기반 기술적 분석 시그널 |
| **AT-F03** | PortfolioAgent 시그널 | P0 | 5 | 보유현황/리스크/매매이력 기반 적정성 판단 |
| **AT-F04** | 종합 시그널 카드 | P0 | 5 | 3개 에이전트 시그널 합산 → 최종 종합 시그널 |
| **AT-F05** | 시그널 근거 상세 | P1 | 5 | 각 에이전트가 "왜" 그 판단을 했는지 상세 표시 |
| **AT-F06** | 의사결정 기록 | P1 | 5 | 사용자 매수/매도 결정 기록 + 시그널 스냅샷 저장 |
| **AT-F07** | 적중률 자동 추적 | P1 | 5 | 시그널 발생 후 1/3/7/30일 주가 비교 → 적중률 |
| **AT-F08** | 기술적 지표 차트 오버레이 | P1 | 5 | 캔들차트 위에 RSI, MACD, 볼린저 밴드 표시 |
| **AT-F09** | 포트폴리오 입력/관리 | P1 | 5 | 보유 종목/수량/평균단가 입력, 손익 자동 계산 |
| **AT-F10** | 일일 브리핑 (AI 생성) | P2 | 5 | 매일 아침 관심종목 + 포트폴리오 기반 종합 브리핑 |
| **AT-F11** | 에이전트 토론 시각화 | P2 | 6 | 3개 에이전트의 대화/토론 과정 UI로 시각화 |
| **AT-F12** | 페이퍼트레이딩 시뮬레이션 | P2 | 6 | 실거래 없이 에이전트 시그널 기반 가상 매매 |
| **AT-F13** | 백테스트 엔진 | P2 | 6 | 과거 데이터로 에이전트 전략 성과 검증 |
| **AT-F14** | 알림 시스템 | P2 | 6 | 에이전트 시그널 발생 시 푸시/텔레그램 알림 |
| **AT-F15** | 거래소 연동 (ccxt) | P3 | 7+ | Upbit/Binance 실매매 연동 (사용자 승인 기반) |
| **AT-F16** | 멀티에이전트 자율 대화 | P3 | 8+ | 에이전트 간 구조화된 토론 → 합의 도출 |

### 5.2 기능 상세: AT-F04 (종합 시그널 카드)

```
사용자 플로우:
  1. 종목 분석 페이지에서 "삼성전자" 선택
  2. 캔들 차트 상단에 종합 시그널 카드 표시
  3. 3개 에이전트의 개별 시그널 + 종합 결과

시그널 카드 UI:
  ┌──────────────────────────────────────────────────────┐
  │  삼성전자 (005930)     종합 시그널: ⬆️ 매수 (82/100)  │
  │  ────────────────────────────────────────────────────│
  │  📰 NewsAgent      ⬆️ 매수 +15   "HBM 투자 결정 공시"│
  │  📊 ChartAgent     ⬆️ 매수 +12   "RSI 45, MACD 골든" │
  │  💰 PortfolioAgent  ➡️ 중립 -3    "반도체 비중 25%"   │
  │  ────────────────────────────────────────────────────│
  │  신뢰도: ★★★★☆ (82%)    적중률: 73% (최근 30일)      │
  │  ⚠️ 본 정보는 투자 참고 자료입니다                    │
  │                          [상세 보기] [매매 기록하기]    │
  └──────────────────────────────────────────────────────┘
```

### 5.3 기능 상세: AT-F11 (에이전트 토론 시각화 — Phase 6 비전)

```
에이전트 토론 과정 시각화 (채팅 UI):
  ┌──────────────────────────────────────────────────────┐
  │  🤖 에이전트 토론 — 삼성전자 매매 판단                  │
  │  ────────────────────────────────────────────────────│
  │                                                      │
  │  📰 NewsAgent:                                       │
  │  "DART에서 HBM 2.4조 투자 결정 공시가 나왔습니다.     │
  │   최근 24시간 긍정 뉴스 12건, 감성 점수 +78.          │
  │   외국인 순매수 3일 연속 — ⬆️ 매수 의견입니다."        │
  │                                                      │
  │  📊 ChartAgent:                                      │
  │  "동의합니다. RSI 45로 과매수 영역이 아니고,           │
  │   MACD 골든크로스가 3일 내 예상됩니다.                 │
  │   볼린저 하단 지지 확인 — ⬆️ 매수 타이밍 적절합니다."  │
  │                                                      │
  │  💰 PortfolioAgent:                                   │
  │  "주의가 필요합니다. 현재 반도체 섹터 비중이 25%로     │
  │   이미 높은 편입니다. 추가 매수 시 30% 초과합니다.     │
  │   최근 3건 반도체 매수 중 2건 수익이지만, 1건은        │
  │   -8% 손실 중입니다. → ➡️ 소량 매수(5% 이하) 권장"    │
  │                                                      │
  │  🤝 합의 도출:                                        │
  │  "⬆️ 매수 (82점) — 소량 매수 권장 (포지션 5% 이하)"   │
  │                                                      │
  └──────────────────────────────────────────────────────┘
```

---

## 6. 에이전트 아키텍처 설계

### 6.1 전체 아키텍처

```
┌─────────────────────────────────────────────────────────────────────┐
│                      TeleNews 기존 인프라                             │
│                                                                     │
│  [RSS 수집기]  [DART 수집기]  [텔레그램 수집기]  [KRX 주가 수집기]    │
│       │              │              │                │              │
│       ▼              ▼              ▼                ▼              │
│  ┌──────────────────────────┐  ┌──────────────────────────┐        │
│  │    articles 테이블         │  │    stock_prices 테이블    │        │
│  │  (뉴스/공시/리서치)        │  │   (OHLCV 일봉 데이터)     │        │
│  │  + article_stock_tags     │  │   + 기술적 지표 계산      │        │
│  │  + disclosure_details     │  │                          │        │
│  │  + research_details       │  │                          │        │
│  └────────────┬─────────────┘  └────────────┬─────────────┘        │
│               │                              │                      │
└───────────────┼──────────────────────────────┼──────────────────────┘
                │                              │
    ┌───────────┼──────────────────────────────┼───────────────────┐
    │           ▼           에이전트 레이어      ▼                  │
    │                                                              │
    │  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
    │  │ 📰 NewsAgent │  │ 📊 ChartAgent│  │ 💰 PortfolioAgent   │  │
    │  │              │  │              │  │                     │  │
    │  │ 입력:        │  │ 입력:        │  │ 입력:               │  │
    │  │ - articles   │  │ - stock_     │  │ - user_portfolios   │  │
    │  │ - stock_tags │  │   prices     │  │ - user_decisions    │  │
    │  │ - disclosure │  │ - 기술적 지표 │  │ - agent_signals     │  │
    │  │ - research   │  │   (RSI,MACD) │  │ - signal_history    │  │
    │  │              │  │              │  │                     │  │
    │  │ 출력:        │  │ 출력:        │  │ 출력:               │  │
    │  │ AgentSignal  │  │ AgentSignal  │  │ AgentSignal         │  │
    │  │ (NEWS_BASED) │  │ (CHART_BASED)│  │ (PORTFOLIO_BASED)   │  │
    │  └──────┬───────┘  └──────┬───────┘  └──────┬──────────────┘  │
    │         │                  │                  │                │
    │         ▼                  ▼                  ▼                │
    │  ┌─────────────────────────────────────────────────────────┐  │
    │  │              🎯 SignalAggregator (합의 도출)              │  │
    │  │                                                         │  │
    │  │  가중치 합산:                                            │  │
    │  │  NewsAgent × 0.35 + ChartAgent × 0.35                   │  │
    │  │  + PortfolioAgent × 0.30                                │  │
    │  │                                                         │  │
    │  │  → 종합 시그널 (BUY/SELL/HOLD) + 점수 + 신뢰도          │  │
    │  └─────────────────────┬───────────────────────────────────┘  │
    │                        │                                      │
    └────────────────────────┼──────────────────────────────────────┘
                             │
                             ▼
    ┌─────────────────────────────────────────────────────────────┐
    │                  📊 프론트엔드 표시 레이어                    │
    │                                                             │
    │  종합 시그널 카드 + 에이전트별 근거 상세                     │
    │  + 적중률 이력 + 의사결정 기록                               │
    │                                                             │
    │  [Phase 6+] 에이전트 토론 시각화 (채팅 UI)                   │
    │  [Phase 7+] 원클릭 매매 실행 버튼                            │
    └─────────────────────────────────────────────────────────────┘
```

### 6.2 NewsAgent 상세 설계

```kotlin
// 도메인 레이어 — 순수 Kotlin
data class NewsAgentSignal(
    val stockCode: String,
    val signalType: SignalType,        // BUY / SELL / HOLD / WATCH
    val score: Int,                    // 0~100
    val confidence: Double,            // 0.0~1.0
    val factors: List<SignalFactor>,
    val generatedAt: Instant,
)

data class SignalFactor(
    val factorType: FactorType,        // DISCLOSURE, NEWS, RESEARCH
    val title: String,
    val impact: Int,                   // -100 ~ +100
    val sentiment: Sentiment,
    val source: String,
    val publishedAt: Instant,
)
```

**NewsAgent 점수 계산 로직** (openclaw-trade의 MarketAnalyzer 패턴 차용):

```
입력 데이터 (최근 24~72시간):
  1. articles WHERE stock_tags CONTAINS stockCode
     AND content_type IN (NEWS, DISCLOSURE, RESEARCH)
     AND published_at > now - 72h

계산:
  A. 감성 점수 (0~100):
     = Σ(뉴스별_감성 × 뉴스별_중요도) / Σ(중요도)
     POSITIVE=80, NEUTRAL=50, NEGATIVE=20

  B. 공시 영향 점수 (0~100):
     HIGH + POSITIVE → 85~95
     HIGH + NEGATIVE → 5~15
     MEDIUM → 40~60
     LOW → 30~50 (기본)

  C. 리서치 의견 점수 (0~100):
     BUY → 80 (+10 if 목표가 상향)
     HOLD → 50
     SELL → 20 (-10 if 목표가 하향)

  최종 점수:
     = A × 0.40 + B × 0.35 + C × 0.25
     (리서치가 없으면: A × 0.55 + B × 0.45)
```

### 6.3 ChartAgent 상세 설계

**openclaw-trade의 MarketAnalyzer + StrategyAgent 통합 (기술적 분석)**:

```
입력 데이터:
  stock_prices WHERE stock_code = ? 
  AND trade_date BETWEEN (now - period) AND now
  ORDER BY trade_date ASC

기술적 지표 계산 (openclaw-trade 방식 차용):
  1. RSI (14일) — 과매수/과매도 판단
     RSI > 70 → 과매수 (매도 시그널)
     RSI < 30 → 과매도 (매수 시그널)
     30~70 → 중립 영역

  2. MACD (12, 26, 9) — 추세 전환 판단
     MACD > Signal → 골든크로스 (매수)
     MACD < Signal → 데드크로스 (매도)
     히스토그램 방향 → 추세 강도

  3. 볼린저 밴드 (20, 2) — 변동성 + 지지/저항
     가격 > 상단 → 과매수 (매도 시그널)
     가격 < 하단 → 과매도 (매수 시그널)
     밴드 폭 → 변동성 크기

  4. 이동평균 (MA 5/20/60/120)
     단기 > 장기 → 상승 추세 (매수)
     단기 < 장기 → 하락 추세 (매도)
     정배열 → 강한 상승
     역배열 → 강한 하락

  5. 거래량 분석
     가격 상승 + 거래량 증가 → 상승 확인 (매수 강화)
     가격 상승 + 거래량 감소 → 상승 약화 (주의)
     가격 하락 + 거래량 증가 → 투매 (매도 강화)

점수 계산:
  RSI 점수     = rsiToScore(rsiValue)        // 0~100
  MACD 점수    = macdToScore(macdState)      // 0~100
  볼린저 점수  = bollingerToScore(position)   // 0~100
  MA 점수      = maToScore(alignment)         // 0~100
  거래량 점수  = volumeToScore(priceVolCorr)  // 0~100

  최종 점수 = RSI×0.25 + MACD×0.25 + 볼린저×0.20 + MA×0.20 + 거래량×0.10
```

### 6.4 PortfolioAgent 상세 설계

**openclaw-trade의 RiskManagerAgent + PortfolioAgent 통합**:

```
입력 데이터:
  1. user_portfolios → 보유 종목, 수량, 평균단가, 현재가
  2. user_decisions → 과거 매매 이력 (매수/매도/수량/결과)
  3. agent_signals_history → 과거 시그널 적중 이력
  4. stock_prices → 현재 시세 (손익 계산)

판단 로직:

  A. 포지션 크기 판단 (0~100):
     현재 해당 섹터 비중 > 30% → 매수 억제 (점수 20~30)
     현재 해당 종목 비중 > 10% → 매수 억제 (점수 15~25)
     현재 전체 투자 비중 > 90% → 매수 억제 (점수 10~20)
     여유 현금 < 10% → 매수 억제 (점수 15~25)
     정상 범위 → 중립 (점수 50)
     새 종목/섹터 진입 → 약간 긍정 (점수 55~65)

  B. 매매 이력 판단 (0~100):
     최근 동일 종목 매수 후 수익 → 긍정 (60~75)
     최근 동일 종목 매수 후 손실 → 부정 (25~40)
     연속 3회 손실 → 강한 매수 억제 (10~20)
     적중률 70%+ → 신뢰도 보너스 (+10)

  C. 리스크 점수 (0~100):
     일일 손실 한도 초과 → 전 종목 매수 중단 (0)
     주간 최대 거래 횟수 초과 → 매수 억제 (20)
     포트폴리오 전체 손익 < -5% → 매수 억제 (20~30)
     정상 → 중립 (50)

  최종 점수 = A×0.40 + B×0.30 + C×0.30
  
  ※ PortfolioAgent는 "이 매매를 해도 되는가?"를 판단하므로,
     다른 에이전트가 BUY를 말해도 리스크가 높으면 HOLD로 조정
```

### 6.5 SignalAggregator (합의 도출)

```
입력: NewsAgent.signal, ChartAgent.signal, PortfolioAgent.signal

가중치 (기본값, 사용자 커스터마이징 가능):
  - NewsAgent:      0.35 (펀더멘탈 중시형)
  - ChartAgent:     0.35 (기술적 분석 동등)
  - PortfolioAgent: 0.30 (리스크 관리)

종합 점수 = Σ(에이전트_점수 × 가중치)

시그널 변환:
  80~100 → ⬆️ STRONG_BUY  (강력 매수)
  65~79  → ⬆️ BUY         (매수)
  45~64  → ➡️ HOLD        (관망)
  30~44  → ⬇️ SELL        (매도)
  0~29   → ⬇️ STRONG_SELL (강력 매도)

신뢰도 = min(에이전트별_개별_신뢰도) × 에이전트_합의도
  합의도 = 3개 에이전트 방향 일치 → 1.0
           2/3 일치 → 0.8
           모두 불일치 → 0.5

특수 규칙 (PortfolioAgent 거부권):
  PortfolioAgent.score < 20 (강한 리스크 경고)
    → 최종 시그널을 HOLD로 강제 변환 (리스크 보호)
    → 사유: "⚠️ 리스크 한도 초과 — 현재 매매 부적절"
```

---

## 7. 데이터 파이프라인 & 신호 체계

### 7.1 시그널 생성 파이프라인

```
==========================================================================
Step 1: 데이터 수집 (기존 TeleNews 파이프라인 재활용)
==========================================================================

[RSS 수집기]      → articles (content_type=NEWS)
[DART 수집기]     → articles (content_type=DISCLOSURE) + disclosure_details
[텔레그램 수집기] → articles (content_type=NEWS)
[KRX 수집기]      → stock_prices (OHLCV)    ⬅️ Phase 3.5에서 구현 필요

==========================================================================
Step 2: 에이전트 실행 (신규)
==========================================================================

트리거 조건:
  A. 정기 실행: 30분마다 관심종목 전체 시그널 갱신
  B. 이벤트 실행: 새 공시/뉴스 수집 시 관련 종목 즉시 시그널 갱신
  C. 사용자 요청: "삼성전자 분석해줘" → 즉시 3개 에이전트 실행

실행 순서:
  1. NewsAgent.analyze(stockCode, timeWindow=72h) → NewsSignal
  2. ChartAgent.analyze(stockCode, period="1M")   → ChartSignal
  3. PortfolioAgent.assess(userId, stockCode)      → PortfolioSignal
     (1~3은 병렬 실행 가능)
  4. SignalAggregator.aggregate(news, chart, portfolio) → FinalSignal

==========================================================================
Step 3: 시그널 저장 + 표시
==========================================================================

FinalSignal → agent_signals 테이블 INSERT
           → agent_signal_factors 테이블 INSERT (에이전트별 상세 근거)
           → 프론트엔드 종합 시그널 카드 표시
           → [Phase 6+] 알림 발송 (시그널 변경 시)

==========================================================================
Step 4: 적중률 추적 (비동기 배치)
==========================================================================

스케줄러 (매일 장 마감 후):
  agent_signals WHERE generated_at < now - 1d/3d/7d/30d
    → stock_prices에서 해당 시점 주가 비교
    → signal_accuracy_checks 테이블 UPDATE

  적중 판정:
    BUY + 주가 상승 3%+ → ✅ 적중
    SELL + 주가 하락 3%+ → ✅ 적중
    BUY + 주가 하락 3%+ → ❌ 미적중
    변동 3% 미만 → ➡️ 보류
```

### 7.2 기술적 지표 계산 엔진

openclaw-trade의 기술적 분석 로직을 Kotlin으로 재구현:

```kotlin
// application/stock/service/TechnicalIndicatorService.kt

class TechnicalIndicatorService {

    /**
     * RSI (Relative Strength Index) 계산
     * openclaw-trade의 MarketAnalyzer.calculate_rsi() 참조
     */
    fun calculateRsi(prices: List<StockPrice>, period: Int = 14): Double {
        // Wilder's smoothing method
        // 상승폭/하락폭 → 평균 상승/평균 하락 → RS → RSI
    }

    /**
     * MACD (Moving Average Convergence Divergence) 계산
     * openclaw-trade의 MarketAnalyzer.calculate_macd() 참조
     */
    fun calculateMacd(
        prices: List<StockPrice>,
        fastPeriod: Int = 12,
        slowPeriod: Int = 26,
        signalPeriod: Int = 9,
    ): MacdResult {
        // EMA(12) - EMA(26) = MACD Line
        // EMA(9) of MACD = Signal Line
        // MACD - Signal = Histogram
    }

    /**
     * 볼린저 밴드 계산
     * openclaw-trade의 MarketAnalyzer.calculate_bollinger() 참조
     */
    fun calculateBollingerBands(
        prices: List<StockPrice>,
        period: Int = 20,
        stdDev: Double = 2.0,
    ): BollingerResult {
        // SMA(20) = Middle Band
        // Middle + 2σ = Upper Band
        // Middle - 2σ = Lower Band
    }

    /**
     * 이동평균 계산 (5/20/60/120일)
     */
    fun calculateMovingAverages(prices: List<StockPrice>): MovingAverageResult {
        // SMA(5), SMA(20), SMA(60), SMA(120)
        // 배열 상태: 정배열/역배열/혼합
    }
}

data class MacdResult(
    val macdLine: Double,
    val signalLine: Double,
    val histogram: Double,
    val state: MacdState,  // GOLDEN_CROSS, DEAD_CROSS, BULLISH, BEARISH
)

data class BollingerResult(
    val upperBand: Double,
    val middleBand: Double,
    val lowerBand: Double,
    val percentB: Double,     // (현재가 - 하단) / (상단 - 하단)
    val bandwidth: Double,    // (상단 - 하단) / 중단
)
```

---

## 8. UX/UI 설계

### 8.1 종목 분석 페이지 확장 (기존 /analysis 페이지에 통합)

```
┌─────────────────────────────────────────────────────────────────────┐
│ 🔍 종목 분석                                                         │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 관심종목 탭                                                    │   │
│ │ [삼성전자] [NVDA] [카카오] [+추가]                              │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ ⭐ 종합 시그널 카드 (NEW!)                                     │   │
│ │                                                               │   │
│ │ 삼성전자 (005930) · KOSPI        ⬆️ 매수 권장 (82/100)        │   │
│ │                                                               │   │
│ │ 📰 뉴스 에이전트    ⬆️ +15   "HBM 투자 결정 공시"             │   │
│ │ 📊 차트 에이전트    ⬆️ +12   "RSI 45, MACD 골든크로스 임박"   │   │
│ │ 💰 포트폴리오 에이전트  ➡️ -3   "반도체 비중 높음 (25%)"       │   │
│ │                                                               │   │
│ │ 신뢰도: ★★★★☆   적중률: 73% (30일)   갱신: 5분 전            │   │
│ │ ⚠️ 투자 참고 자료입니다      [상세] [매매 기록] [토론 보기]    │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 종목 헤더                                                      │   │
│ │ 삼성전자 (005930)  ₩72,500  ▲+1,200 (+1.68%)                  │   │
│ │ 기간: [1D] [5D] [1M*] [6M] [YTD] [1Y]                        │   │
│ │                                                               │   │
│ │ 보조 지표: [MA] [볼린저] [RSI] [MACD] (NEW! 토글 스위치)       │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 📈 캔들스틱 차트 (기존 + 기술적 지표 오버레이)                  │   │
│ │                                                               │   │
│ │    ── MA20 (파란 점선)        ── 볼린저 상단 (회색 영역)       │   │
│ │    ╻                                                          │   │
│ │   ┃█┃     ╻                  ── 볼린저 하단                   │   │
│ │   ┃█┃    ┃█┃   ╻     ● ← 뉴스 마커 (기존)                   │   │
│ │   ┃█┃    ┃█┃  ┃█┃    ╻                                      │   │
│ │            ╹    ╹   ╺┃█┃╸   ⚠️ ← 시그널 변경 마커 (NEW!)    │   │
│ │   ┃▓┃    ┃▓┃  ┃▓┃  ┃▓┃  ┃▓┃  ← 거래량 바                  │   │
│ │ ──┴─┴────┴─┴──┴─┴──┴─┴──┴─┴──                               │   │
│ │                                                               │   │
│ │ [RSI 차트] ──────────── 45 ── (과매수 70 / 과매도 30 라인)    │   │
│ │ [MACD 차트] ─ MACD: 120 ── Signal: 85 ── Hist: +35           │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 📰 관련 뉴스 · 2026년 3월 15일                                 │   │
│ │ (기존 StockNewsByDate 컴포넌트 재활용)                         │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.2 에이전트 시그널 상세 페이지 (신규)

```
┌─────────────────────────────────────────────────────────────────────┐
│ ← 뒤로   삼성전자 시그널 상세                                        │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 📰 NewsAgent 상세                                              │   │
│ │                                                               │   │
│ │ 시그널: ⬆️ 매수  점수: 78/100  신뢰도: 85%                    │   │
│ │                                                               │   │
│ │ 근거:                                                         │   │
│ │ ┌───────────────────────────────────────────────────────┐     │   │
│ │ │ +15  📋 [공시] HBM 생산설비 2.4조원 투자 결정         │     │   │
│ │ │      DART · 2시간 전 · 영향: 긍정 HIGH                │     │   │
│ │ ├───────────────────────────────────────────────────────┤     │   │
│ │ │ +12  📰 [뉴스] 삼성전자 美 파운드리 투자 확정          │     │   │
│ │ │      한국경제 · 5시간 전 · 감성: 긍정 0.92            │     │   │
│ │ ├───────────────────────────────────────────────────────┤     │   │
│ │ │ +10  📊 [리서치] 미래에셋증권 목표가 상향 85,000원     │     │   │
│ │ │      BUY 유지 · 어제 · 이전 목표가 78,000원           │     │   │
│ │ ├───────────────────────────────────────────────────────┤     │   │
│ │ │  -5  📰 [뉴스] 반도체 업황 둔화 우려 재부각           │     │   │
│ │ │      매일경제 · 6시간 전 · 감성: 부정 0.65            │     │   │
│ │ └───────────────────────────────────────────────────────┘     │   │
│ │                                                               │   │
│ │ 24h 감성 분포: 긍정 65% | 중립 20% | 부정 15%                 │   │
│ │ 관련 기사 총 18건 | 공시 2건 | 리서치 1건                      │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 📊 ChartAgent 상세                                             │   │
│ │                                                               │   │
│ │ 시그널: ⬆️ 매수  점수: 72/100  신뢰도: 78%                    │   │
│ │                                                               │   │
│ │ 지표:                                                         │   │
│ │ ┌─────────┬────────┬──────────────────────────────────┐      │   │
│ │ │ RSI(14) │ 45.2   │ ████████░░░░░░░░ 중립 (과매도X)  │      │   │
│ │ ├─────────┼────────┼──────────────────────────────────┤      │   │
│ │ │ MACD    │ +120   │ 골든크로스 임박 (3일 내 예상)     │      │   │
│ │ ├─────────┼────────┼──────────────────────────────────┤      │   │
│ │ │ 볼린저  │ 하단근접│ 지지선 확인, 반등 가능성          │      │   │
│ │ ├─────────┼────────┼──────────────────────────────────┤      │   │
│ │ │ MA 배열 │ 정배열  │ 5일 > 20일 > 60일 (상승 추세)    │      │   │
│ │ ├─────────┼────────┼──────────────────────────────────┤      │   │
│ │ │ 거래량  │ +25%   │ 평균 대비 증가 (관심 유입)        │      │   │
│ │ └─────────┴────────┴──────────────────────────────────┘      │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 💰 PortfolioAgent 상세                                         │   │
│ │                                                               │   │
│ │ 시그널: ➡️ 관망  점수: 42/100  신뢰도: 90%                    │   │
│ │                                                               │   │
│ │ 판단:                                                         │   │
│ │ ⚠️ 반도체 섹터 비중 25% — 추가 매수 시 30% 초과               │   │
│ │ ✅ 최근 삼성전자 매수 2/3건 수익 실현                          │   │
│ │ ⚠️ 이번 달 매매 횟수 12/15회 (80% 소진)                       │   │
│ │ ✅ 포트폴리오 전체 수익 +3.2%                                  │   │
│ │                                                               │   │
│ │ 권장: 매수 시 포지션 5% 이하 소량 매수                        │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ [매매 기록하기]  [이전 시그널 이력]  [적중률 통계]                    │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.3 포트폴리오 관리 페이지 (신규 — /portfolio)

```
┌─────────────────────────────────────────────────────────────────────┐
│ 💰 내 포트폴리오                                    [종목 추가]      │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 포트폴리오 요약                                                │   │
│ │                                                               │   │
│ │ 총 평가금액: ₩45,230,000    총 투자금: ₩42,000,000            │   │
│ │ 총 손익: ₩3,230,000 (+7.69%)   현금 비중: 15%                 │   │
│ │                                                               │   │
│ │ 건강도: ★★★★☆ (양호)                                         │   │
│ │ ⚠️ 반도체 섹터 집중도 높음 (25%) — 분산 투자 권장              │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 보유 종목                                                      │   │
│ │                                                               │   │
│ │ ┌─────────────────────────────────────────────────────────┐   │   │
│ │ │ 삼성전자   005930   10주   ₩72,500   +5.1%   [분석]     │   │   │
│ │ │ 평단가: ₩69,000   평가: ₩725,000   시그널: ⬆️ 매수     │   │   │
│ │ ├─────────────────────────────────────────────────────────┤   │   │
│ │ │ 카카오     035720   20주   ₩52,300   -3.2%   [분석]     │   │   │
│ │ │ 평단가: ₩54,000   평가: ₩1,046,000  시그널: ➡️ 관망     │   │   │
│ │ └─────────────────────────────────────────────────────────┘   │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
│ ┌───────────────────────────────────────────────────────────────┐   │
│ │ 의사결정 기록                                    [전체 보기]    │   │
│ │                                                               │   │
│ │ 📅 2026-03-14  ⬆️ 매수  삼성전자 5주 × ₩72,000               │   │
│ │   시그널: BUY(78) → 현재가 ₩72,500 (+0.7%)  ⏳ 추적 중       │   │
│ │                                                               │   │
│ │ 📅 2026-03-10  ⬇️ 매도  LG에너지 3주 × ₩410,000              │   │
│ │   시그널: SELL(32) → 이후 ₩395,000 (-3.7%)  ✅ 적중          │   │
│ └───────────────────────────────────────────────────────────────┘   │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

### 8.4 네비게이션 확장

```
📡 전체 뉴스
──────────── 카테고리
💰 경제
📈 주식
₿  암호화폐
...
──────────── 분석
🔍 종목 분석     ← 기존 (캔들 차트 + 시그널 카드 통합)
💰 포트폴리오    ← NEW! 포트폴리오 관리 + 의사결정 기록
📋 일일 브리핑   ← NEW! AI 생성 일일 투자 브리핑
────────────
🔧 관리자
```

---

## 9. 데이터 아키텍처 & DB 스키마

### 9.1 기존 테이블 활용 (변경 없음)

| 기존 테이블 | 에이전트 활용 | 에이전트 |
|------------|-------------|----------|
| `articles` | 뉴스/공시/리서치 콘텐츠 + 감성/중요도 | NewsAgent |
| `article_stock_tags` | 종목-기사 매핑 | NewsAgent |
| `disclosure_details` | 공시 상세 (유형, 영향도) | NewsAgent |
| `research_details` | 리서치 상세 (목표가, 투자의견) | NewsAgent |
| `stocks` | 종목 마스터 | 전체 |
| `stock_prices` | 주가 OHLCV (기술적 분석) | ChartAgent |
| `stock_news_daily_summary` | 뉴스 밀도 (차트 마커) | 프론트엔드 |

### 9.2 신규 테이블 설계

> **설계 원칙**: Phase 8+ 멀티에이전트 자율 대화를 염두에 둔 스키마 설계  
> — 에이전트 메시지, 토론 세션, 합의 결과를 구조화하여 저장 가능하게

> **stock_code 비정규화 결정 (ADR-027)**:  
> 신규 테이블(`agent_signals`, `user_portfolios`, `technical_indicators` 등)은 `stock_id`(BIGINT FK) 대신 `stock_code`(VARCHAR)를 직접 저장합니다.  
> — **이유**: 에이전트 시그널/지표 조회 시 매번 `stocks` 테이블 JOIN을 피하고, 외부 API(KRX, Yahoo Finance) 연동 시 종목코드를 그대로 사용하기 위함  
> — **데이터 정합성**: `stocks.code`에 UNIQUE 제약이 있으므로 논리적 참조 무결성 보장. Application 레이어에서 종목코드 유효성 검증  
> — **참고**: 기존 `article_stock_tags`는 `stock_id`(BIGINT FK) 방식이며, 이는 Article-Stock 간 정규화된 N:M 매핑이 필요했기 때문. 에이전트 시그널은 1:N(종목→시그널) 구조로 비정규화가 적합

#### 9.2.0 `users` — 사용자 마스터 (선행 테이블)

> ⚠️ `user_portfolios`, `user_decisions`, `user_watchlists`, `daily_briefings`, `notifications` 테이블이 모두 `user_id` FK를 참조하므로 **반드시 먼저 생성**해야 합니다.  
> 기존 JWT 인증 시스템은 하드코딩된 Admin 계정(`AdminCredentials`)을 사용 중이며, 이 테이블 생성 시 기존 Admin을 시드 데이터로 마이그레이션합니다.

```sql
-- V15__add_users_and_agent_tables.sql

-- 사용자 마스터 (인증 + 개인화의 기반)
CREATE TABLE users (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    username          VARCHAR(50) NOT NULL UNIQUE COMMENT '로그인 ID',
    email             VARCHAR(200) NULL UNIQUE COMMENT '이메일',
    password_hash     VARCHAR(255) NOT NULL COMMENT 'BCrypt 해시',
    display_name      VARCHAR(100) NULL COMMENT '표시명',
    role              VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT 'USER / ADMIN',
    is_active         BOOLEAN NOT NULL DEFAULT TRUE,
    
    last_login_at     DATETIME NULL COMMENT '최근 로그인 시각',
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_users_email (email),
    INDEX idx_users_role (role),
    INDEX idx_users_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.1 `agent_signals` — 에이전트 시그널 (핵심 테이블)

```sql
-- V15__add_agent_trading_tables.sql

-- 에이전트 시그널 (3개 에이전트 + 종합)
CREATE TABLE agent_signals (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드',
    agent_type        VARCHAR(30) NOT NULL COMMENT 'NEWS_AGENT / CHART_AGENT / PORTFOLIO_AGENT / AGGREGATED',
    
    -- 시그널 결과
    signal_type       VARCHAR(20) NOT NULL COMMENT 'STRONG_BUY / BUY / HOLD / SELL / STRONG_SELL',
    score             INT NOT NULL DEFAULT 50 COMMENT '0~100 점수',
    confidence        DECIMAL(3,2) NOT NULL DEFAULT 0.50 COMMENT '신뢰도 (0.00~1.00)',
    
    -- 메타
    user_id           BIGINT NULL COMMENT '사용자 ID (PortfolioAgent는 사용자별 다름, 나머지는 NULL=공용)',
    session_id        VARCHAR(36) NULL COMMENT '⭐ 토론 세션 ID (Phase 8+ 멀티에이전트 토론 연결용)',
    rationale         TEXT COMMENT '판단 근거 요약 (자연어)',
    
    -- 타임스탬프
    generated_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '시그널 생성 시각',
    expires_at        DATETIME NULL COMMENT '시그널 만료 시각 (기본 24시간)',
    
    -- 적중률 추적
    is_accuracy_checked BOOLEAN NOT NULL DEFAULT FALSE COMMENT '적중 여부 확인 완료',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_stock_agent (stock_code, agent_type),
    INDEX idx_stock_generated (stock_code, generated_at DESC),
    INDEX idx_user_signals (user_id, stock_code, generated_at DESC),
    INDEX idx_session (session_id),
    -- FK (user_id는 PortfolioAgent 전용, NULL=공용 시그널)
    CONSTRAINT fk_signal_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    
    INDEX idx_accuracy_pending (is_accuracy_checked, generated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.2 `agent_signal_factors` — 시그널 근거 요소

```sql
-- 시그널 근거 상세 (에이전트별 판단 요소)
CREATE TABLE agent_signal_factors (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    signal_id         BIGINT NOT NULL COMMENT 'agent_signals FK',
    
    -- 요소 정보
    factor_type       VARCHAR(30) NOT NULL COMMENT 'DISCLOSURE / NEWS / RESEARCH / RSI / MACD / BOLLINGER / MA / VOLUME / POSITION_SIZE / TRADE_HISTORY / RISK_LIMIT',
    factor_title      VARCHAR(500) NOT NULL COMMENT '요소 제목 (예: "HBM 투자 결정 공시")',
    impact            INT NOT NULL DEFAULT 0 COMMENT '영향도 (-100 ~ +100)',
    detail_json       JSON NULL COMMENT '상세 데이터 (지표 값, 관련 기사 ID 등)',
    
    -- 관련 리소스 참조 (선택)
    related_article_id BIGINT NULL COMMENT '관련 기사 ID (articles FK)',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_factor_signal FOREIGN KEY (signal_id) REFERENCES agent_signals(id) ON DELETE CASCADE,
    CONSTRAINT fk_factor_article FOREIGN KEY (related_article_id) REFERENCES articles(id) ON DELETE SET NULL,
    INDEX idx_signal_id (signal_id),
    INDEX idx_factor_type (factor_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.3 `signal_accuracy_checks` — 적중률 추적

```sql
-- 시그널 적중률 자동 추적 (1/3/7/30일 후 검증)
CREATE TABLE signal_accuracy_checks (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    signal_id         BIGINT NOT NULL COMMENT 'agent_signals FK',
    
    -- 검증 시점
    check_period      VARCHAR(10) NOT NULL COMMENT '1D / 3D / 7D / 30D',
    check_date        DATE NOT NULL COMMENT '검증일',
    
    -- 비교 데이터
    signal_price      BIGINT NOT NULL COMMENT '시그널 발생 시 주가',
    check_price       BIGINT NOT NULL COMMENT '검증 시점 주가',
    price_change_pct  DECIMAL(6,2) NOT NULL COMMENT '주가 변동률 (%)',
    
    -- 적중 판정
    is_accurate       BOOLEAN NULL COMMENT 'TRUE=적중 / FALSE=미적중 / NULL=판정 불가',
    accuracy_note     VARCHAR(200) NULL COMMENT '판정 사유',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_accuracy_signal FOREIGN KEY (signal_id) REFERENCES agent_signals(id) ON DELETE CASCADE,
    UNIQUE KEY uk_signal_period (signal_id, check_period),
    INDEX idx_check_date (check_date),
    INDEX idx_accurate (is_accurate)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.4 `user_portfolios` — 사용자 포트폴리오

```sql
-- 사용자 포트폴리오 (보유 종목)
CREATE TABLE user_portfolios (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT NOT NULL COMMENT 'users FK',
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드',
    
    -- 보유 정보
    quantity          INT NOT NULL DEFAULT 0 COMMENT '보유 수량',
    avg_buy_price     BIGINT NOT NULL DEFAULT 0 COMMENT '평균 매수가',
    
    -- 메모
    memo              TEXT NULL COMMENT '사용자 메모',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_portfolio_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_stock (user_id, stock_code),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.5 `user_decisions` — 매매 의사결정 기록

```sql
-- 사용자 매매 의사결정 기록
CREATE TABLE user_decisions (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT NOT NULL COMMENT 'users FK',
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드',
    
    -- 의사결정 내용
    decision_type     VARCHAR(10) NOT NULL COMMENT 'BUY / SELL / HOLD',
    quantity          INT NULL COMMENT '매매 수량',
    price             BIGINT NULL COMMENT '매매 가격',
    
    -- 시그널 스냅샷 (불변 저장 — 판단 시점의 시그널 기록)
    signal_id         BIGINT NULL COMMENT '참조한 agent_signals ID',
    signal_snapshot   JSON NULL COMMENT '⭐ 시그널 시점 스냅샷 (JSON 불변 저장)',
    
    -- 메모
    memo              TEXT NULL COMMENT '판단 사유 메모',
    
    -- 결과 추적
    result_price      BIGINT NULL COMMENT '결과 확인 시점 주가',
    result_pnl_pct    DECIMAL(6,2) NULL COMMENT '손익률 (%)',
    result_checked_at DATETIME NULL COMMENT '결과 확인 시각',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_decisions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_decisions_signal FOREIGN KEY (signal_id) REFERENCES agent_signals(id) ON DELETE SET NULL,
    INDEX idx_user_stock (user_id, stock_code),
    INDEX idx_user_decisions_created (user_id, created_at DESC),
    INDEX idx_decision_type (decision_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.6 `user_watchlists` — 관심종목 (서버 동기화)

```sql
-- 관심종목 (Phase 3.5의 localStorage → Phase 5에서 서버 동기화)
CREATE TABLE user_watchlists (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT NOT NULL COMMENT 'users FK',
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드',
    
    -- 설정
    alert_enabled     BOOLEAN NOT NULL DEFAULT TRUE COMMENT '시그널 알림 활성화',
    sort_order        INT NOT NULL DEFAULT 0 COMMENT '정렬 순서',
    memo              TEXT NULL COMMENT '메모',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_watchlist_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_watchlist_stock (user_id, stock_code),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.7 `daily_briefings` — AI 일일 브리핑

```sql
-- AI 생성 일일 투자 브리핑
CREATE TABLE daily_briefings (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT NOT NULL COMMENT 'users FK',
    briefing_date     DATE NOT NULL COMMENT '브리핑 대상 날짜',
    
    -- 브리핑 내용
    title             VARCHAR(500) NOT NULL COMMENT '브리핑 제목',
    content           TEXT NOT NULL COMMENT '브리핑 본문 (마크다운)',
    
    -- 포함된 종목/시그널 요약
    stock_summaries   JSON NOT NULL COMMENT '[{stockCode, signal, keyEvent, ...}]',
    
    -- 상태
    is_read           BOOLEAN NOT NULL DEFAULT FALSE,
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_briefing_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY uk_user_briefing_date (user_id, briefing_date),
    INDEX idx_user_created (user_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.8 `technical_indicators` — 기술적 지표 캐시

```sql
-- 기술적 지표 캐시 (ChartAgent 계산 결과)
CREATE TABLE technical_indicators (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20) NOT NULL COMMENT '종목코드',
    trade_date        DATE NOT NULL COMMENT '계산 기준일',
    
    -- 지표 값
    rsi_14            DECIMAL(6,2) NULL COMMENT 'RSI (14일)',
    macd_line         DECIMAL(10,2) NULL COMMENT 'MACD 라인',
    macd_signal       DECIMAL(10,2) NULL COMMENT 'MACD 시그널',
    macd_histogram    DECIMAL(10,2) NULL COMMENT 'MACD 히스토그램',
    bollinger_upper   BIGINT NULL COMMENT '볼린저 상단',
    bollinger_middle  BIGINT NULL COMMENT '볼린저 중단 (SMA20)',
    bollinger_lower   BIGINT NULL COMMENT '볼린저 하단',
    ma_5              BIGINT NULL COMMENT '5일 이동평균',
    ma_20             BIGINT NULL COMMENT '20일 이동평균',
    ma_60             BIGINT NULL COMMENT '60일 이동평균',
    ma_120            BIGINT NULL COMMENT '120일 이동평균',
    
    -- 종합 판단 (ChartAgent 전처리)
    trend_direction   VARCHAR(10) NULL COMMENT 'UP / DOWN / SIDEWAYS',
    ma_alignment      VARCHAR(20) NULL COMMENT 'GOLDEN / DEATH / MIXED',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    UNIQUE KEY uk_stock_indicator_date (stock_code, trade_date),
    INDEX idx_trade_date (trade_date),
    INDEX idx_stock_code (stock_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.9 `agent_conversations` — 에이전트 대화 로그 (⭐ Phase 8+ 멀티에이전트 비전)

```sql
-- ⭐ Phase 8+ 멀티에이전트 자율 대화 로그
-- 현재는 테이블만 생성해두고, Phase 8+에서 활용
-- 에이전트 간 구조화된 메시지를 저장하여 토론 재현 가능

CREATE TABLE agent_conversations (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id        VARCHAR(36) NOT NULL COMMENT '토론 세션 UUID',
    stock_code        VARCHAR(20) NOT NULL COMMENT '토론 대상 종목',
    
    -- 메시지 정보
    sender_agent      VARCHAR(30) NOT NULL COMMENT 'NEWS_AGENT / CHART_AGENT / PORTFOLIO_AGENT / ORCHESTRATOR',
    receiver_agent    VARCHAR(30) NULL COMMENT '수신 에이전트 (NULL=브로드캐스트)',
    message_type      VARCHAR(20) NOT NULL COMMENT 'ANALYSIS / OPINION / CHALLENGE / AGREEMENT / CONSENSUS',
    
    -- 메시지 내용
    content           TEXT NOT NULL COMMENT '에이전트 발언 내용 (자연어)',
    structured_data   JSON NULL COMMENT '구조화된 데이터 (점수, 지표 등)',
    
    -- 순서
    sequence_num      INT NOT NULL DEFAULT 0 COMMENT '대화 순서',
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_session (session_id, sequence_num),
    INDEX idx_stock_session (stock_code, session_id),
    INDEX idx_sender (sender_agent)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

#### 9.2.10 `notifications` — 알림

```sql
-- 사용자 알림 (시그널 변경, 공시 발생 등)
CREATE TABLE notifications (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id           BIGINT NOT NULL COMMENT 'users FK',
    
    -- 알림 유형
    notification_type VARCHAR(30) NOT NULL COMMENT 'SIGNAL_CHANGE / HIGH_DISCLOSURE / PRICE_ALERT / DAILY_BRIEFING',
    
    -- 알림 내용
    title             VARCHAR(500) NOT NULL,
    content           TEXT NOT NULL,
    
    -- 관련 리소스
    related_stock_code VARCHAR(20) NULL,
    related_signal_id  BIGINT NULL,
    related_article_id BIGINT NULL,
    
    -- 상태
    is_read           BOOLEAN NOT NULL DEFAULT FALSE,
    read_at           DATETIME NULL,
    
    created_at        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_notification_signal FOREIGN KEY (related_signal_id) REFERENCES agent_signals(id) ON DELETE SET NULL,
    CONSTRAINT fk_notification_article FOREIGN KEY (related_article_id) REFERENCES articles(id) ON DELETE SET NULL,
    INDEX idx_user_unread (user_id, is_read, created_at DESC),
    INDEX idx_user_created (user_id, created_at DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 9.3 전체 ER 다이어그램 (에이전트 시스템 관점)

```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                          기존 TeleNews 데이터 레이어                              │
│                                                                                 │
│  articles ──── article_stock_tags ──── stocks ──── stock_prices                 │
│     │                                    │                                      │
│   1:1(opt)                               │                                      │
│  disclosure_details                      │                                      │
│  research_details                        │                                      │
│                                          │                                      │
│  stock_news_daily_summary                │                                      │
└──────────────────────────────────────────┼──────────────────────────────────────┘
                                           │
┌──────────────────────────────────────────┼──────────────────────────────────────┐
│                          에이전트 시그널 레이어                                   │
│                                          │                                      │
│  agent_signals ──── agent_signal_factors  │                                      │
│     │                                    │                                      │
│     ├──── signal_accuracy_checks         │                                      │
│     │                                    │                                      │
│     └──── agent_conversations ⭐         │                                      │
│           (session_id 연결)              │                                      │
│                                          │                                      │
│  technical_indicators ───────────────────┘                                      │
│  (stock_code + trade_date)                                                      │
└─────────────────────────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────────────────────────┐
│                          사용자 개인화 레이어                                     │
│                                                                                 │
│  users ──── user_portfolios  (보유 종목/수량/평단가)                              │
│    │                                                                            │
│    ├──── user_decisions  (매매 의사결정 기록 + 시그널 스냅샷)                     │
│    │                                                                            │
│    ├──── user_watchlists  (관심종목 + 알림 설정)                                 │
│    │                                                                            │
│    ├──── daily_briefings  (AI 일일 브리핑)                                       │
│    │                                                                            │
│    └──── notifications  (알림)                                                   │
│                                                                                 │
└─────────────────────────────────────────────────────────────────────────────────┘
```

### 9.4 DB 설계 시 멀티에이전트 비전 반영 포인트

> 아래 항목은 Phase 8+ (OpenClaw v2) 멀티에이전트 자율 협업을 위해 **지금부터 DB에 반영해야 하는 설계 결정**입니다.

| # | 설계 결정 | 이유 | 대상 테이블 |
|---|----------|------|-----------|
| 1 | `agent_signals.session_id` — 토론 세션 UUID | 같은 토론에서 나온 3개 에이전트 시그널을 묶어야 함 | `agent_signals` |
| 2 | `agent_conversations` — 에이전트 대화 로그 | Phase 8+에서 에이전트 간 구조화된 대화를 저장/재현 | `agent_conversations` |
| 3 | `agent_conversations.message_type` — 메시지 유형 분류 | ANALYSIS → OPINION → CHALLENGE → AGREEMENT → CONSENSUS 단계적 토론 구조 | `agent_conversations` |
| 4 | `agent_conversations.structured_data` — JSON 구조화 데이터 | 에이전트 간 데이터 교환 시 정형화된 포맷 필요 (점수, 지표, 근거) | `agent_conversations` |
| 5 | `agent_signals.agent_type = 'AGGREGATED'` | 개별 에이전트 시그널과 합의 결과를 같은 테이블에 저장, session_id로 연결 | `agent_signals` |
| 6 | `user_decisions.signal_snapshot` — JSON 불변 스냅샷 | 의사결정 시점의 시그널을 원본 그대로 저장 (시그널이 갱신되어도 기록 보존) | `user_decisions` |
| 7 | `technical_indicators` — 지표 캐시 테이블 | 에이전트가 과거 지표를 빠르게 조회해야 함 + 백테스트 시 재계산 방지 | `technical_indicators` |

---

## 10. API 명세

### 10.1 시그널 API

```
# 종목별 최신 종합 시그널 조회
GET /api/v1/stocks/{code}/signals
  → AgentSignalResponse { aggregated, newsAgent, chartAgent, portfolioAgent }

# 종목별 시그널 이력 조회
GET /api/v1/stocks/{code}/signals/history?period=30D&page=0&size=20
  → PaginatedResponse<AgentSignalSummary>

# 종목별 시그널 상세 (에이전트별 근거)
GET /api/v1/stocks/{code}/signals/{signalId}
  → AgentSignalDetailResponse { signal, factors[], conversations[] }

# 시그널 수동 갱신 요청 (사용자 트리거)
POST /api/v1/stocks/{code}/signals/refresh
  → 202 Accepted { jobId }

# 시그널 적중률 통계
GET /api/v1/stocks/{code}/signals/accuracy?period=30D
  → AccuracyStatsResponse { totalSignals, accurateCount, accuracyRate }
```

### 10.2 기술적 지표 API

```
# 종목별 기술적 지표 조회 (차트 오버레이용)
GET /api/v1/stocks/{code}/indicators?period=1M
  → TechnicalIndicatorResponse { rsi[], macd[], bollinger[], ma[] }

# 특정 날짜 기술적 지표 스냅샷
GET /api/v1/stocks/{code}/indicators/{date}
  → IndicatorSnapshotResponse { rsi14, macdLine, bollingerUpper, ... }
```

### 10.3 포트폴리오 API

```
# 포트폴리오 조회
GET /api/v1/users/me/portfolio
  → PortfolioResponse { holdings[], totalValue, totalPnl, sectorDistribution }

# 종목 추가/수정
POST /api/v1/users/me/portfolio
  body: { stockCode, quantity, avgBuyPrice }
  → PortfolioItemResponse

# 종목 삭제
DELETE /api/v1/users/me/portfolio/{stockCode}
  → 204 No Content
```

### 10.4 의사결정 기록 API

```
# 의사결정 기록 목록
GET /api/v1/users/me/decisions?page=0&size=20
  → PaginatedResponse<DecisionResponse>

# 의사결정 기록 추가
POST /api/v1/users/me/decisions
  body: { stockCode, decisionType, quantity, price, signalId, memo }
  → DecisionResponse

# 의사결정 결과 확인
GET /api/v1/users/me/decisions/{id}/result
  → DecisionResultResponse { decisionPrice, currentPrice, pnlPct }
```

### 10.5 관심종목 API (서버 동기화)

```
# 관심종목 목록
GET /api/v1/users/me/watchlists
  → WatchlistResponse[]

# 관심종목 추가
POST /api/v1/users/me/watchlists
  body: { stockCode, alertEnabled }
  → WatchlistResponse

# 관심종목 삭제
DELETE /api/v1/users/me/watchlists/{stockCode}
  → 204 No Content

# localStorage → 서버 동기화
POST /api/v1/users/me/watchlists/sync
  body: { stockCodes: ["005930", "035720", ...] }
  → WatchlistResponse[]
```

### 10.6 일일 브리핑 API

```
# 오늘의 브리핑
GET /api/v1/users/me/briefings/today
  → BriefingResponse { title, content, stockSummaries }

# 브리핑 이력
GET /api/v1/users/me/briefings?page=0&size=10
  → PaginatedResponse<BriefingSummaryResponse>
```

### 10.7 에이전트 토론 API (Phase 6+)

```
# 토론 세션 상세 (에이전트 대화 전체)
GET /api/v1/stocks/{code}/conversations/{sessionId}
  → ConversationResponse { messages[], consensus }
```

---

## 11. 기술 스택 & 인프라

### 11.1 백엔드 확장

| 기술 | 용도 | 비고 |
|------|------|------|
| Spring Boot 3.4.3 (기존) | REST API + UseCase | 기존 인프라 재활용 |
| Kotlin Coroutines | 에이전트 병렬 실행 | 3개 에이전트 동시 분석 |
| `ta4j` 또는 자체 구현 | 기술적 지표 계산 | RSI, MACD, 볼린저 |
| OpenAI GPT-4o-mini (기존) | NewsAgent 감성 분석, 브리핑 생성 | 기존 파이프라인 확장 |
| Spring Scheduler (기존) | 시그널 갱신 + 적중률 추적 | 30분 간격 |

### 11.2 프론트엔드 확장

| 기술 | 용도 | 비고 |
|------|------|------|
| Next.js 15.2 (기존) | 페이지 라우팅 | /analysis 확장, /portfolio 신규 |
| lightweight-charts (기존) | 캔들차트 + RSI/MACD 서브차트 | 기술적 지표 오버레이 |
| Zustand (기존) | 포트폴리오 + 시그널 상태 | stockAnalysisStore 확장 |
| TanStack Query (기존) | 시그널/포트폴리오 데이터 페칭 | |

### 11.3 Phase 7+ 추가 기술

| 기술 | 용도 | 비고 |
|------|------|------|
| ccxt (Python) | 거래소 API 연동 | Upbit, Binance |
| FastAPI (Python) | 트레이딩 마이크로서비스 | openclaw-trade 기반 |
| WebSocket | 실시간 에이전트 모니터링 | 체결/시그널 푸시 |

---

## 12. 마일스톤 및 로드맵

### 12.1 Phase 5: 에이전트 시그널 시스템 (6주)

```
Week 1-2: 인프라 + NewsAgent
  ├── V15 마이그레이션 (users + agent_signals + agent_signal_factors + signal_accuracy_checks)
  ├── V16 마이그레이션 (user_portfolios + user_decisions + user_watchlists)
  ├── V17 마이그레이션 (technical_indicators + daily_briefings + notifications + agent_conversations)
  ├── KRX 주가 수집기 구현 (stock_prices 데이터 확보)
  ├── NewsAgent UseCase 구현
  └── NewsAgent 시그널 점수 계산 로직

Week 3-4: ChartAgent + PortfolioAgent
  ├── TechnicalIndicatorService 구현 (RSI, MACD, 볼린저, MA)
  ├── ChartAgent UseCase 구현
  ├── PortfolioAgent UseCase 구현
  ├── SignalAggregator 합의 도출 로직
  ├── 포트폴리오 CRUD API
  └── 의사결정 기록 API

Week 5-6: 프론트엔드 + 통합
  ├── 종합 시그널 카드 컴포넌트
  ├── 시그널 상세 페이지 (에이전트별 근거)
  ├── 캔들차트 기술적 지표 오버레이 (RSI, MACD, 볼린저)
  ├── 포트폴리오 관리 페이지
  ├── 적중률 추적 스케줄러
  └── 일일 브리핑 생성 (AI)
```

### 12.2 Phase 6: 토론 시각화 + 시뮬레이션 (4주)

```
Week 1-2: 에이전트 토론
  ├── 에이전트 토론 시각화 UI (채팅 형태)
  ├── agent_conversations 활용
  └── 에이전트 간 구조화된 메시지 프로토콜

Week 3-4: 시뮬레이션 + 백테스트
  ├── 페이퍼트레이딩 시뮬레이션 모드
  ├── 과거 데이터 백테스트 엔진
  └── 알림 시스템 (푸시/텔레그램)
```

### 12.3 Phase 7+: 실매매 연동 (장기)

```
  ├── ccxt 기반 거래소 연동 (Python 마이크로서비스)
  ├── 사용자 승인 기반 자동 매매
  ├── 리스크 관리 시스템 (손절/익절 자동)
  └── 실시간 WebSocket 모니터링
```

### 12.4 Phase 8+: 멀티에이전트 자율 협업 — OpenClaw v2 (비전)

```
  ├── 에이전트 간 자율 대화 프로토콜
  ├── Orchestrator 에이전트 (토론 진행/합의 도출)
  ├── 에이전트 성격/전략 커스터마이징
  ├── 사용자별 에이전트 팀 구성
  └── 에이전트 학습/개선 루프
```

---

## 13. 비기능 요구사항

| 항목 | 기준 | 비고 |
|------|------|------|
| 시그널 생성 지연 | < 5초 (3개 에이전트 병렬) | Kotlin Coroutines |
| 기술적 지표 계산 | < 2초 (120일치 데이터) | 메모리 캐시 활용 |
| API 응답 시간 | p95 < 300ms | 시그널 조회 |
| 데이터 신선도 | 시그널 30분 이내 갱신 | 스케줄러 기반 |
| 주가 데이터 | 장 마감 후 1시간 이내 수집 | KRX/Yahoo Finance |
| 적중률 계산 | 매일 장 마감 후 배치 | 비동기 처리 |
| 가용성 | 99.5% uptime | 시그널은 캐시로 보완 |

---

## 14. 리스크 및 대응

| # | 리스크 | 심각도 | 확률 | 대응 |
|---|--------|--------|------|------|
| R1 | 주가 수집기 미구현 시 ChartAgent 작동 불가 | 🔴 | 높음 | Phase 5 Week 1에서 KRX 수집기 최우선 구현 |
| R2 | AI 시그널에 대한 과신 → 투자 손실 책임 | 🔴 | 중간 | 면책 문구 필수, "투자 참고 자료" 명시 |
| R3 | 에이전트 시그널 적중률 30% 미만 | 🟠 | 중간 | 백테스트로 사전 검증, 적중률 투명 공개 |
| R4 | PortfolioAgent를 위한 포트폴리오 입력 UX 허들 | 🟡 | 높음 | 최소 입력(종목/수량만)으로 시작, 점진 확장 |
| R5 | 기술적 지표 계산의 정확성 검증 | 🟠 | 낮음 | ta4j 라이브러리 활용 또는 known-good 데이터로 검증 |
| R6 | 실매매 연동 시 보안 취약점 | 🔴 | 낮음 | Phase 7에서 별도 보안 검토 + API 키 암호화 |

---

## 15. 보안 요구사항

| # | 요구사항 | Phase | 설명 |
|---|----------|-------|------|
| S1 | 포트폴리오 데이터 접근 제어 | 5 | 자기 데이터만 조회/수정 (JWT + userId 검증) |
| S2 | 시그널 면책 문구 | 5 | 모든 시그널에 "투자 참고 자료" 면책 표시 |
| S3 | 의사결정 기록 불변성 | 5 | signal_snapshot JSON 불변 저장, 수정 불가 |
| S4 | 거래소 API 키 암호화 | 7+ | AWS Secrets Manager 저장, 전송 시 TLS 1.3 |
| S5 | 자동매매 실행 전 이중 확인 | 7+ | 사용자 PIN + 실행 확인 팝업 |
| S6 | 일일 거래 한도 강제 | 7+ | DB 레벨 + Application 레벨 이중 검증 |

---

## 16. 멀티에이전트 협업 비전 (OpenClaw v2)

> ⚠️ 이 섹션은 **비전 문서**로, 구현 시기는 Phase 8+ 이후입니다.  
> DB 설계 시 이 비전을 반영하여 확장 가능한 구조를 미리 확보합니다.

### 16.1 에이전트 토론 프로토콜

```
Phase 8+ 토론 흐름:

Round 1: 개별 분석
  📰 NewsAgent    → ANALYSIS 메시지 (뉴스/공시/리서치 분석 결과)
  📊 ChartAgent   → ANALYSIS 메시지 (기술적 지표 분석 결과)
  💰 PortfolioAgent → ANALYSIS 메시지 (포트폴리오 상황 분석 결과)

Round 2: 의견 제시
  📰 NewsAgent    → OPINION 메시지 ("매수 의견, 이유: ...")
  📊 ChartAgent   → OPINION 메시지 ("매수 동의, 이유: ...")
  💰 PortfolioAgent → OPINION 메시지 ("소량 매수 제안, 이유: ...")

Round 3: 반론 및 조율 (의견 불일치 시)
  📊 ChartAgent   → CHALLENGE 메시지 ("NewsAgent의 긍정 판단에 동의하나, 
                                       볼린저 상단 근접으로 단기 과매수 우려")
  💰 PortfolioAgent → CHALLENGE 메시지 ("섹터 비중 과다, 기존 종목 일부 
                                         매도 후 재진입 권장")

Round 4: 합의 도출
  🎯 Orchestrator → CONSENSUS 메시지 ("매수 권장 (82점), 
                                       단 포지션 5% 이하, 
                                       분할 매수 권장")
```

### 16.2 에이전트 메시지 스키마

```json
{
  "sessionId": "uuid-v4",
  "stockCode": "005930",
  "senderAgent": "NEWS_AGENT",
  "receiverAgent": null,
  "messageType": "ANALYSIS",
  "content": "최근 24시간 삼성전자 관련 긍정 뉴스 12건, 부정 3건...",
  "structuredData": {
    "sentimentScore": 78,
    "positiveCount": 12,
    "negativeCount": 3,
    "keyFactors": [
      { "type": "DISCLOSURE", "title": "HBM 투자 결정", "impact": 15 },
      { "type": "NEWS", "title": "美 파운드리 투자", "impact": 12 }
    ]
  },
  "sequenceNum": 1,
  "createdAt": "2026-03-16T14:30:00Z"
}
```

### 16.3 DB 사전 준비 사항 (현재 Phase에서 반영)

| 준비 사항 | 설명 | 현재 반영 |
|----------|------|----------|
| `agent_conversations` 테이블 | 비어있지만 스키마 준비 | ✅ V18 마이그레이션 |
| `agent_signals.session_id` | 토론 세션 연결 컬럼 | ✅ nullable 컬럼 추가 |
| `message_type` ENUM 설계 | ANALYSIS / OPINION / CHALLENGE / AGREEMENT / CONSENSUS | ✅ VARCHAR로 확장성 확보 |
| `structured_data` JSON 컬럼 | 에이전트 간 데이터 교환 포맷 | ✅ JSON 타입 |
| `sender/receiver_agent` | 1:1 / 브로드캐스트 구분 | ✅ receiver nullable |

### 16.4 에이전트 성격 프로필 (Phase 8+ 커스터마이징)

```
향후 사용자별 에이전트 성격 조정 가능:

📰 NewsAgent 성격 옵션:
  - 보수적: 부정 뉴스에 민감, 긍정 뉴스에 신중
  - 공격적: 긍정 뉴스에 빠르게 반응
  - 균형: 기본값

📊 ChartAgent 전략 옵션:
  - 추세 추종: MA 배열 + MACD 중시
  - 역추세: RSI 과매수/과매도 중시
  - 변동성: 볼린저 밴드 + 거래량 중시

💰 PortfolioAgent 리스크 옵션:
  - 보수적: 섹터 비중 20% 한도, 현금 비중 30%+ 유지
  - 보통: 섹터 비중 30% 한도, 현금 비중 15%+ 유지
  - 공격적: 섹터 비중 50% 허용, 현금 비중 5%+ 유지
```

---

## 17. 성공 지표

| 지표 | 목표 | 측정 방법 |
|------|------|----------|
| 시그널 적중률 | 60%+ (7일 기준) | signal_accuracy_checks |
| 일일 시그널 갱신 | 관심종목 전체 30분 이내 | 스케줄러 모니터링 |
| 포트폴리오 등록률 | MAU 중 40%+ | user_portfolios 레코드 수 |
| 의사결정 기록률 | 시그널 확인 사용자 중 25%+ | user_decisions 레코드 수 |
| 일일 브리핑 열람률 | 등록 사용자 중 50%+ | daily_briefings.is_read |
| 사용자 판단 시간 단축 | 70분 → 15분 | 사용자 설문 |
| 에이전트 신뢰도 점수 | 4.0/5.0+ | 사용자 평가 (시그널 피드백) |

---

## 18. 변경 이력

| 버전 | 날짜 | 변경 내용 | 작성자 |
|------|------|----------|--------|
| v1.0.0 | 2026-03-16 | 초안 작성 — openclaw-trade 레퍼런스 기반 에이전트 시스템 PRD | Product Team |
| v1.1.0 | 2026-03-16 | 리뷰 반영 — users 테이블 추가, 전체 FK 제약 보강, stock_code 비정규화 ADR-027, 마이그레이션 순서 수정 | Product Team |

---

## 부록 A: openclaw-trade → TeleNews 코드 재활용 맵

| openclaw-trade 파일 | 재활용 대상 | TeleNews 대응 파일 |
|--------------------|-----------|------------------|
| `agents/market_analyzer.py` | RSI, MACD, 볼린저 계산 로직 | `application/stock/service/TechnicalIndicatorService.kt` |
| `agents/strategy_agent.py` | 전략별 시그널 생성 로직 | `application/stock/usecase/ChartAgentUseCase.kt` |
| `agents/risk_manager.py` | 포지션 크기/리스크 판정 | `application/stock/usecase/PortfolioAgentUseCase.kt` |
| `agents/portfolio_agent.py` | 포트폴리오 추적 로직 | `application/user/usecase/ManagePortfolioUseCase.kt` |
| `agents/execution_agent.py` | 거래소 주문 실행 | Phase 7+ `infrastructure/exchange/ExchangeClient.kt` |
| `exchange/connector.py` | ccxt 거래소 연동 | Phase 7+ Python 마이크로서비스 유지 |
| `strategies/` | RSI 역추세, MACD 크로스오버 | `domain/stock/TradingStrategy.kt` sealed class |
| `schemas/` | Pydantic 모델 | `application/stock/dto/AgentSignalDtos.kt` |
| `routers/` | FastAPI 라우터 | `presentation/rest/stock/StockAnalysisController.kt` 확장 |

## 부록 B: 기존 TeleNews DB 테이블 의존성

| 에이전트 | 읽기 테이블 | 쓰기 테이블 |
|----------|-----------|-----------|
| **NewsAgent** | `articles`, `article_stock_tags`, `disclosure_details`, `research_details` | `agent_signals`, `agent_signal_factors` |
| **ChartAgent** | `stock_prices`, `technical_indicators` | `agent_signals`, `agent_signal_factors`, `technical_indicators` |
| **PortfolioAgent** | `user_portfolios`, `user_decisions`, `agent_signals` (이전 시그널), `stock_prices` | `agent_signals`, `agent_signal_factors` |
| **SignalAggregator** | `agent_signals` (같은 session의 3개 시그널) | `agent_signals` (AGGREGATED) |
| **AccuracyTracker** | `agent_signals`, `stock_prices` | `signal_accuracy_checks` |
| **BriefingGenerator** | `agent_signals`, `articles`, `user_watchlists`, `user_portfolios` | `daily_briefings` |
