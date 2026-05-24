# 📋 PRD: Autonomous Agent Wallet — 자율 사고 · 글쓰기 · 수익화 에이전트

**버전**: v2.0.0 (Python 전환 + AI 친화 DB — SQLite + LanceDB 혼합)
**작성일**: 2026-05-23
**최종 수정일**: 2026-05-23
**작성자**: Product / Architecture Team
**상태**: 컨셉 토의 (Concept Discussion)
**제품명**: TeleNews Autonomous Agent Wallet (AAW)
**상위 PRD**:
- [20260517-news-clustering-curation-prd.md](./20260517-news-clustering-curation-prd.md) (v1.0.0)
- [agent-based-trading-system-prd.md](./agent-based-trading-system-prd.md) (v1.0.0)
- [multi-source-investment-insight-prd.md](./multi-source-investment-insight-prd.md) (v1.3.1)

**관련 작업**:
- 영역 1·2·3·4 (공시 클러스터링 + 분봉 임팩트 + 트렌딩 정렬) 완료 — 본 PRD의 "신호 감각기"
- 영역 7 (분봉 시각화 UI) 완료 — 사용자용 / 본 PRD는 이를 에이전트가 데이터 소스로 활용

**검토 예정일**: 2026-06-06 (2주 후)

---

## ⚠️ 본 문서의 상태

**이 PRD는 4라운드 토의를 거쳐 v1.0(구현 청사진) 으로 완성되었습니다.** 코드 작성 시작 가능.
- **확정 (Resolved)**: §1~§14 전체
- **다음 단계**: §13 M1 ~ M8 마일스톤을 순서대로 구현 (~32h 추정)
- **추후 (Deferred)**: 비용/ROI 모델 (1개월 운영 후 H1·H2 가설 검증과 함께), 멀티 포맷·다국어·NFT 등 (§16)

---

## 목차

1. [컨셉 요약](#1-컨셉-요약)
2. [핵심 가설](#2-핵심-가설)
3. [확정된 결정 (1~3라운드)](#3-확정된-결정-13라운드)
4. [시스템 컨텍스트 — 기존 인프라와의 관계](#4-시스템-컨텍스트--기존-인프라와의-관계)
5. [Agent Loop 아키텍처](#5-agent-loop-아키텍처)
6. [글 포맷](#6-글-포맷)
7. [트리거 정책](#7-트리거-정책)
8. [통합 아키텍처 — 별도 Node/TS 마이크로서비스](#8-통합-아키텍처--별도-nodets-마이크로서비스)
9. [Observability — 로그·트레이스·메트릭 (★ 1급 시민)](#9-observability--로그트레이스메트릭--1급-시민)
10. [거버넌스 & 가드레일](#10-거버넌스--가드레일)
11. [메모리 & 학습 — SQL + few-shot 라이브러리](#11-메모리--학습--sql--few-shot-라이브러리)
12. [글 프롬프트 템플릿](#12-글-프롬프트-템플릿)
13. [출시 단계 — Local Dummy → Testnet → Mainnet](#13-출시-단계--local-dummy--testnet--mainnet)
14. [데이터베이스 스키마](#14-데이터베이스-스키마)
15. [리스크](#15-리스크)
16. [비범위 (Out of Scope)](#16-비범위-out-of-scope)
17. [다음 토의 라운드 (소수 항목)](#17-다음-토의-라운드-소수-항목)

---

## 1. 컨셉 요약

**한 줄 정의**:
> "공시 클러스터링·분봉 임팩트 시그널을 컨텍스트로 받아, **자율적으로 글을 쓰고 Mirror.xyz에 발행하며, 독자의 팁·후원으로 자기 지갑(Base USDC)을 채우는 24/7 에이전트."

**구체적 모습**:
- 새벽 3시에 새 공시 클러스터 발생 → 5분 뒤 에이전트가 분봉 임팩트와 함께 사고
- 임팩트가 의미 있다고 판단되면 → qwen으로 1,500자 분석 글 생성 → 자기 지갑으로 서명 → Mirror.xyz 발행
- 글 하단에 자기 지갑 주소 + "유익했다면 USDC로 응원해주세요" 노출
- 독자가 보낸 USDC가 입금되면 → reward signal → 어떤 종류의 글이 잘 됐는지 메모리 갱신
- 사람 개입 없음. 단, kill-switch + 일일 지출 한도가 가드레일.

**시각화**:
```
[시간 04:03]  새 클러스터 cid=8821 감지 (유상증자 + 분봉 −3.2% / vol ×4.5)
[시간 04:03]  Agent.observe(): "임팩트 점수 0.72, 글 후보 1순위"
[시간 04:04]  Agent.think(qwen): "유상증자 dilution 우려 + 거래량 급증 →
                                 단기 매도 vs 권리락 기준가 분석 글 적합"
[시간 04:06]  Agent.draft(qwen): 1,520자 글 생성
[시간 04:06]  Agent.self_review(qwen): "수치 인용 정확, 면책 문구 OK"
[시간 04:07]  Agent.publish_mirror(sign with private key): tx 0xabc...
[시간 09:32]  독자 0xdef... → 5 USDC 팁 입금
[시간 09:32]  Agent.learn(): "유상증자 + 분봉 임팩트 글 → +5 USDC"
                            → 메모리에 "유상증자 글 reward=high" 가중치 ↑
```

---

## 2. 핵심 가설

검증하려는 두 가지 가설:

### H1. 신호 가설
**"우리 시스템의 공시 클러스터 + 분봉 임팩트는, 사람이 손대지 않은 자동 글의 품질을 의미 있게 끌어올린다."**
- 비교군: 같은 qwen으로 RSS 헤드라인만 보고 쓴 글
- 검증: 동일 에이전트가 두 컨텍스트로 한 달 운영 → 후원 받은 횟수·총액 비교
- 실패 시그널: 두 군이 비슷한 reward → 신호의 가치 부족, 사람 큐레이션 필요

### H2. Reward 가설
**"코인 입금이라는 단일 reward signal은, 에이전트의 글쓰기 전략을 의미 있게 진화시킨다."**
- 검증: 30일 운영 후 글 종류·길이·시점의 분포가 reward를 따라 이동했는지
- 실패 시그널: 분포 변화 없음 또는 노이즈 수준 → reward가 너무 sparse하거나 모델이 추상화 못함
- 대안: 보조 reward (조회수, share 수)로 dense하게

**가설이 둘 다 맞으면** → 진짜 작동하는 자율 콘텐츠 봇.
**둘 중 하나만** → 봇은 돌지만 진화 안 함 (단순 자동화).
**둘 다 틀리면** → 사람 큐레이션을 부분적으로 다시 끼워야 함.

---

## 3. 확정된 결정 (1~3라운드)

| # | 결정 영역 | 선택 | 함의 |
|---|---|---|---|
| 1 | **수익 모델** | 팁/후원 (Mirror·Paragraph 패턴) | 진입 장벽 낮음, 글 품질 → 즉시 입금. paywall/구독은 v2 |
| 2 | **자율성 수준** | Tier 1 완전자율 | 사람 승인 절차 없음. kill-switch + 일일 한도만 가드레일 |
| 3 | **출력 채널 (MVP)** | **트라이채널**: Mirror.xyz (본진·후원) + X(Twitter) Free Thread (도달) + Telegram Channel (알림) | Mirror가 reward signal 단일 소스, X·Telegram은 무료 도달 채널로 한국 독자 확장 |
| 4 | **체인** | Base (Ethereum L2) | 가스 저렴 USDC, Mirror 지원, AI 행위자 생태계 활발 |
| 5 | **글 포맷** | 단일 분석 글 (1.2k~1.8k자) | 4블록 구조 — 사실/시장반응/해석/정리 + 면책 |
| 6 | **트리거** | 하이브리드 | 이벤트 우선(impactScore≥0.5) + 1h idle tick fallback |
| 7 | **통합 방식** | **별도 Python 마이크로서비스 (`agent/`)** | AI/LLM 생태계 + LanceDB 벡터 검색. web3.py + tweepy + python-telegram-bot. backend는 read-only API만 |
| 8 | **하루 발행 한도** | 3편 | 양산 방지 + reward 시그널 관측 충분 |
| 9 | **메모리·학습** | **SQLite (trace·ledger·state) + LanceDB (few-shot 벡터 메모리)** | reward 상위 글을 LanceDB에 임베딩과 함께 저장 → 카테고리·유형 SQL 필터 + 의미 검색 동시 |
| 10 | **거버넌스 수치 (디폴트)** | 가스 2 USDC/day, 잔액 floor 5 USDC, reward 0×6편 일시정지, review 실패×5회 kill-switch | §10에 상세 |
| 11 | **출시 단계** | Local dummy → Testnet → Mainnet (3주) | 가장 안전한 경사로 |

---

## 4. 시스템 컨텍스트 — 기존 인프라와의 관계

본 에이전트는 **신호 감각기 + 사고 엔진 + 실행 손**의 3-레이어로 구성. 신호 감각기는 **이미 존재**하고 손은 **새로 빌드**.

```
┌─────────────────────────────────────────────────────────────────┐
│  레이어 1: 신호 감각기 (✅ 기존 인프라, 재사용)                       │
│  ─ DART 공시 수집 (CollectDartDisclosuresUseCase)                 │
│  ─ 공시·뉴스 클러스터링 (AssignArticleToClusterUseCase, Area 3)    │
│  ─ 분봉 임팩트 시그널 (RecomputeClusterIntradayImpactUseCase, Area 1)│
│  ─ 트렌딩 점수 (ClusterRankingService, Area 2)                    │
│  ─ 노출 API (GET /api/v1/clusters/trending, /{id}/intraday)       │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼ (HTTP poll or DB read)
┌─────────────────────────────────────────────────────────────────┐
│  레이어 2: 사고 엔진 (🆕 본 PRD 신규)                              │
│  ─ Agent Loop (observe → think → draft → review → act → learn)   │
│  ─ qwen2.5:3b (이미 운영 중인 Ollama) 활용                          │
│  ─ Memory (장기: 글 reward 통계 / 단기: 현재 사고 컨텍스트)         │
│  ─ Policy (어떤 트리거에서 어떤 글 종류를 선택할지)                  │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│  레이어 3: 실행 손 (🆕 본 PRD 신규)                                │
│  ─ Wallet Adapter (Base, USDC, viem.js or ethers-rs)             │
│  ─ Mirror.xyz Publisher (서명 발행)                                │
│  ─ Tip Listener (입금 webhook or onchain poll)                    │
│  ─ Kill-switch + Daily limit Guard                                │
└─────────────────────────────────────────────────────────────────┘
```

**핵심**: 레이어 1은 **건드리지 않는다**. 에이전트는 기존 공개 API (GET /api/v1/clusters/trending, /{id}/intraday)를 호출해 컨텍스트를 받는다. 이렇게 결합도를 낮춰야 에이전트를 별도 서비스로 분리 가능.

---

## 5. Agent Loop 아키텍처

```
┌─────────────────────────────────────────────────────────────────┐
│                       Agent Tick (5분 주기 가정)                  │
└─────────────────────────────────────────────────────────────────┘

[1] OBSERVE
    - GET /api/v1/clusters/trending?windowHours=1&limit=20
    - 새 클러스터 (firstSeenAt > last_tick) 또는
      intradayImpact.impactScore > THRESHOLD 인 클러스터 추출
    - wallet.balance() 조회 → 가스비 충분한지

[2] FILTER + RANK (rule-based, no LLM)
    - 최근 6h 내 같은 클러스터 글 썼으면 스킵 (중복 방지)
    - reward 가중치 (메모리) 곱한 후 top-1 선택
    - 후보 0개 → 아무것도 안 함, 다음 tick

[3] THINK (qwen2.5:3b)
    - 선택된 클러스터 + intraday 데이터 → "이 글을 쓸 가치가 있는가?"
    - 출력: {go: bool, angle: string, est_value: low/med/high}

[4] DRAFT (qwen2.5:3b, 더 큰 컨텍스트)
    - 시스템 프롬프트: "한국 증시 공시 분석가, 1,200~1,800자, 면책 포함"
    - 입력: 클러스터 멤버 공시 본문 + 분봉 임팩트 수치 + reward 메모리에서
            "잘 됐던 유사 글" 3개 인용 (few-shot)
    - 출력: 마크다운 본문

[5] SELF-REVIEW (qwen2.5:3b)
    - 면책 문구 있는가, 종목 수치 인용이 입력과 일치하는가,
      금지어(절대 매수/매도 단정) 없는가, 길이가 범위인가
    - 실패 항목 있으면 1회 retry, 2회 실패면 발행 포기

[6] ACT
    - 글 끝에 wallet address + 후원 안내 자동 삽입
    - Mirror.xyz API: subgraph entry + IPFS 저장 + onchain 서명
    - 발행 tx hash + arweave hash 기록

[7] LEARN (지연 평가, 별도 워커가 24h 후)
    - 발행 24h 뒤: 받은 팁 총액 + 조회수 + share 수 집계
    - 메모리에 (cluster_features → reward) 매핑 저장
    - "다음 tick에서 비슷한 cluster를 우선" 가중치 갱신

[가드레일 — 매 단계마다 체크]
    - kill-switch 켜져있나 (DB flag) → 즉시 abort
    - 24h 발행 횟수 한도 초과 → 다음 tick으로 이월
    - 24h 가스 지출 한도 초과 → ACT 단계 차단
```

---

## 6. 글 포맷 (확정)

**결정**: 단일 포맷 — **공시 분석 글** 한 가지로 MVP. v2에서 reward 데이터 보고 멀티로 확장.

### 6.1 글 구조 (1,200~1,800자)
```
┌─────────────────────────────────────────────┐
│ [헤더]                                       │
│   - 제목 (60자, "삼성전자 유상증자 결정 — 분봉이 │
│            먼저 반응한 −3.2%·거래량 4.5배")      │
│   - 메타: 종목명, 종목코드, 공시 유형, 발행 시각  │
│                                              │
│ [본문 1: 사실 (200~300자)]                    │
│   - 공시 핵심 내용 (멤버 공시 본문 인용)         │
│   - 발행 시각, 공시 유형(DisclosureTypeWeights) │
│                                              │
│ [본문 2: 시장 반응 (300~400자)]                │
│   - 분봉 임팩트 수치 (가격%, 거래량 ×N)         │
│   - 피크 시점 (+N분), 거래량 baseline 비교      │
│   - "공시 직후 즉시 반응" vs "지연 반응" 판정    │
│                                              │
│ [본문 3: 해석 (500~700자)]                    │
│   - 공시 유형별 일반적 시장 해석 (희석/실적 등)  │
│   - 동일 클러스터 내 다른 멤버 공시와의 맥락     │
│   - 과거 유사 케이스 (메모리에 있으면)            │
│                                              │
│ [본문 4: 정리 (100~200자)]                    │
│   - 한 줄 요약                                │
│   - 면책 문구 (자동 삽입, 매 글 동일)            │
│                                              │
│ [푸터]                                       │
│   - 후원 안내: "유익했다면 USDC로 응원해주세요"   │
│   - 지갑 주소 (자동 노출, 클립보드 복사 가능)     │
│   - 다음 글 알림 받기 (Mirror subscribe)         │
└─────────────────────────────────────────────┘
```

### 6.2 금지 사항 (self-review로 차단)
- "매수" / "매도" / "추천" / "확실" / "반드시" 등 단정·권유 어휘
- 입력에 없는 수치 (예: 시가총액, P/E, 목표주가) — 환각 차단
- 특정 인물·기업 비방
- 한국어 외 언어 (MVP는 한국어 전용)

### 6.3 면책 문구 (고정)
```
※ 본 글은 AI 에이전트가 공개 데이터(DART 공시, 분봉)를 기반으로 자동 생성한 정보입니다.
  투자 자문이 아니며, 모든 투자 판단의 책임은 독자에게 있습니다.
```

---

## 7. 트리거 정책 (확정)

**결정**: 하이브리드 — 이벤트 우선 + idle tick fallback.

### 7.1 트리거 종류
| 트리거 | 조건 | 우선순위 |
|---|---|---|
| **EVENT_HIGH_IMPACT** | 신규 클러스터(firstSeenAt < 30분) + `intradayImpact.impactScore ≥ 0.5` | 1순위 — 즉시 처리 |
| **EVENT_NEW_CLUSTER** | 신규 클러스터 + impactScore 0.3~0.5 | 2순위 — 다른 작업 없을 때 |
| **IDLE_TICK** | 위 이벤트 없이 1시간 경과 | 3순위 — 미발행, 단지 health check 로그만 |

### 7.2 tick 인터벌
- 외부 ticker: **5분 주기** (`setInterval` 또는 cron)
- 매 tick: backend `/api/v1/clusters/trending?windowHours=1&limit=20` 호출 → 트리거 조건 평가

### 7.3 글 발행 결정 흐름
```
tick 시작
  ├─ kill-switch ON? → 즉시 종료, 로그
  ├─ 오늘 발행 ≥ 3편? → 다음 tick, "한도 도달" 로그
  ├─ 잔액 < floor? → "잔액 부족" 로그, 알림 (사용자가 충전해야)
  ├─ EVENT_HIGH_IMPACT 후보 있나?
  │   ├─ 있음 → THINK 단계로
  │   └─ 없음 → EVENT_NEW_CLUSTER 후보 검사 → THINK 또는 IDLE
  └─ IDLE → "이번 tick 발행 없음" 로그
```

---

## 8. 통합 아키텍처 — 별도 Node/TS 마이크로서비스

**결정**: 신규 별도 서비스 `agent-wallet/` (TypeScript). 기존 backend와는 HTTP only. **3개 publisher (Mirror·X·Telegram)** 가 publisher/ 디렉토리 하위에 어댑터 패턴으로 들어감.

### 8.1 디렉토리 (확정 — Python)
```
Snu_gra/
├── openclaw-news/             ← 기존 (변경 없음)
│   ├── backend/  (Kotlin)
│   └── frontend/ (Next.js)
└── agent/                     ← 신규 Python (이전 agent-wallet/ TypeScript 폐기)
    ├── pyproject.toml
    ├── .env.example
    ├── src/agent_wallet/
    │   ├── __init__.py
    │   ├── config.py                    # pydantic-settings env 로더
    │   ├── observability/
    │   │   ├── logger.py                # structlog (구조화 JSON)
    │   │   ├── trace.py                 # start_trace → step → finish
    │   │   └── metrics.py               # prometheus_client (v2)
    │   ├── db/
    │   │   ├── schema.sql               # SQLite DDL (4 tables)
    │   │   └── sqlite_client.py         # singleton + state KV
    │   ├── memory/
    │   │   ├── lance_store.py           # LanceDB few_shots (벡터 + SQL)
    │   │   └── embeddings.py            # Ollama bge-m3 호출 (M3)
    │   ├── agent/
    │   │   ├── observe.py               # backend API 호출 (httpx)
    │   │   ├── filter.py                # 후보 선택
    │   │   ├── think.py                 # ollama (qwen) — go/angle 결정
    │   │   ├── draft.py                 # ollama (qwen) — 본문 생성, few-shot 주입
    │   │   ├── self_review.py           # 환각·금지어·면책 검증
    │   │   ├── act.py                   # publisher 오케스트레이션
    │   │   └── learn.py                 # 24h 후 reward 집계
    │   ├── wallet/
    │   │   ├── web3_client.py           # Base 체인 클라이언트 (web3.py)
    │   │   ├── wallet_signer.py         # eth-account
    │   │   └── tip_listener.py          # USDC Transfer 이벤트 풀링
    │   ├── publisher/
    │   │   ├── fanout.py                # asyncio.gather (3개 채널 병렬)
    │   │   ├── mirror_publisher.py      # Mirror GraphQL + IPFS
    │   │   ├── x_publisher.py           # tweepy v4
    │   │   └── telegram_publisher.py    # python-telegram-bot v22
    │   ├── guard/
    │   │   ├── kill_switch.py           # agent_state 폴링
    │   │   ├── publish_limit.py         # 일일 한도 카운터
    │   │   └── balance_floor.py         # 잔액 체크
    │   └── cli/
    │       ├── init_db.py               # `agent-init-db`
    │       ├── trace_show.py            # `agent-trace show <id>` (M5)
    │       └── seed_fewshots.py         # Seed phase
    ├── tests/                           # pytest
    └── data/
        ├── agent.db                     # SQLite
        └── memory.lance/                # LanceDB 디렉토리
```

### 8.2 외부 의존성 (Python)
| 영역 | 라이브러리 |
|---|---|
| **DB (트랜잭션)** | `sqlite3` (표준 라이브러리, WAL 모드) |
| **DB (벡터 메모리)** | `lancedb>=0.15` + `pyarrow>=18.0` |
| 체인 | `web3>=7.6` + `eth-account>=0.13` |
| Mirror | `httpx` (GraphQL 직접 호출) |
| **X(Twitter)** | `tweepy>=4.14` (OAuth 1.0a, Thread reply 체인) |
| **Telegram** | `python-telegram-bot>=22.0` |
| LLM | `ollama>=0.4` (Python 클라이언트) |
| 설정 | `pydantic>=2.9` + `pydantic-settings>=2.6` |
| 로그 | `structlog>=24.4` + `rich` (dev pretty) |
| HTTP | `httpx>=0.27` |
| 메트릭 | `prometheus_client` (v2) |
| 스케줄 | `asyncio` (네이티브) 또는 `apscheduler` |
| 테스트 | `pytest>=8.3` + `pytest-asyncio` |
| 타입체크 | `mypy>=1.13` + `ruff>=0.8` |

### 8.3 운영자 사전 준비 (env 시크릿)
운영자가 직접 발급/생성해서 `.env`에 넣어야 하는 것들:
```bash
# Wallet (Base)
WALLET_PK=0x...                        # 핫월렛 private key
WALLET_COLD_ADDRESS=0x...              # 콜드월렛 (100 USDC 초과 출금처)

# Mirror
MIRROR_API_KEY=...                     # Mirror.xyz API key (계정 페어링)

# X (Twitter)
X_APP_KEY=...
X_APP_SECRET=...
X_ACCESS_TOKEN=...                     # 운영자 X 계정 권한
X_ACCESS_TOKEN_SECRET=...

# Telegram
TELEGRAM_BOT_TOKEN=...                 # @BotFather에서 발급
TELEGRAM_CHANNEL_ID=@my_disclosure_bot # 봇이 admin인 채널

# Backend
BACKEND_BASE_URL=http://localhost:8088

# LLM
OLLAMA_URL=http://localhost:11434
OLLAMA_MODEL=qwen2.5:3b
```

**X·Telegram 사전 작업 순서**:
1. X Developer Portal → 앱 생성 → OAuth 1.0a access token 발급 (운영자 본인 계정으로)
2. X 프로필에 "🤖 Automated by [운영자명]" 명시 (정책 준수)
3. Telegram @BotFather → `/newbot` → BOT_TOKEN 발급
4. Telegram에 채널 생성 → 봇을 admin으로 추가 → 채널 ID 확인 (`@channelname` 또는 numeric)

### 8.4 backend와의 인터페이스 (read-only)
| 호출 | 용도 |
|---|---|
| `GET /api/v1/clusters/trending?windowHours=1` | tick observe — 후보 클러스터 |
| `GET /api/v1/clusters/{id}` | 멤버 기사 본문 가져오기 |
| `GET /api/v1/clusters/{id}/intraday` | 분봉 임팩트 + 캔들 데이터 |

**backend에 추가/변경 없음** — 영역 1·2·7에서 만든 API 그대로 사용.

### 8.5 채널별 역할 분담 (확정)

```
┌─────────────────────────────────────────────────────────────────┐
│  Agent draft 생성 (Mirror용 본문, 1,500자)                       │
│           │                                                      │
│           ├─→ Mirror Publisher (본진 발행 + tip 수령)            │
│           │     mirror_url, tx_hash 획득                         │
│           │                                                      │
│           ├─→ X summarize → X Publisher (Thread 5~7트윗)         │
│           │     마지막 트윗에 Mirror 링크                          │
│           │     x_thread_url 획득                                │
│           │                                                      │
│           └─→ Telegram summarize → Telegram Publisher            │
│                 200자 요약 + Mirror 링크 + X thread 링크          │
│                 telegram_message_id 획득                         │
│                                                                  │
│  publisherFanout이 3개를 병렬 실행, 실패 시 다른 채널은 영향 X     │
└─────────────────────────────────────────────────────────────────┘
```

**중요 원칙**:
- Mirror 발행이 **선행**되어야 X·Telegram이 Mirror 링크를 담을 수 있음 → 순차 또는 Mirror만 await 후 X·Telegram 병렬
- 채널 하나가 실패해도 다른 채널은 발행 진행 (Promise.allSettled)
- 모든 채널 실패해도 trace는 보존 (outcome=PARTIAL_FAIL)

---

## 9. Observability — 로그·트레이스·메트릭 (★ 1급 시민)

> **사용자 요구사항**: "에이전트가 지금 뭐 하는지 확인하는 로그가 가장 중요"
>
> → 이 섹션은 단순한 "운영 편의"가 아니라 **에이전트의 신뢰성을 만드는 핵심 기능**. 코드 작성 시 첫 번째로 깔리는 인프라.

### 9.1 3가지 관측 차원

```
┌──────────────────────────────────────────────────────────┐
│ 1. 로그 (Logs) — "이 순간 무엇을 했나"                       │
│    구조화된 JSON 이벤트, 시간순으로 무엇이든 기록             │
│    저장: 로컬 파일 + 콘솔 + (옵션) Loki/Sentry              │
│                                                          │
│ 2. 트레이스 (Traces) — "한 글이 만들어진 전체 과정"           │
│    tick 시작 ~ 발행/스킵 종료까지 단일 trace_id로 묶음       │
│    저장: SQLite agent_traces 테이블                         │
│    조회: Web UI 또는 CLI로 trace_id 입력 시 전 단계 출력      │
│                                                          │
│ 3. 메트릭 (Metrics) — "추세와 분포"                          │
│    Prometheus 호환 metrics endpoint (/metrics)             │
│    (옵션) Grafana 대시보드 한 페이지                          │
└──────────────────────────────────────────────────────────┘
```

### 9.2 구조화 로그 이벤트 (필수)

모든 로그는 JSON, 다음 필드 공통:
```json
{
  "ts": "2026-05-23T04:03:12.345Z",
  "level": "info|warn|error",
  "tick_id": "tick-20260523-0403",     ← 5분 tick 1회 단위
  "trace_id": "trace-abc123",           ← 한 글이 만들어지는 전체 흐름
  "stage": "observe|filter|think|draft|review|act|learn",
  "event": "이벤트 종류 명사",
  "payload": { ... 단계별 컨텍스트 ... }
}
```

**필수 이벤트 카탈로그**:
| stage | event | payload 핵심 |
|---|---|---|
| observe | `tick_started` | tick_id, balance, daily_count |
| observe | `candidates_fetched` | cluster_ids[], impact_scores[] |
| observe | `kill_switch_active` | reason |
| filter | `candidate_selected` | cluster_id, why (rule + reward) |
| filter | `candidate_skipped` | cluster_id, reason (중복/낮은 점수) |
| think | `llm_call` | model, tokens_in, tokens_out, elapsed_ms |
| think | `decision` | go: bool, angle, est_value |
| draft | `draft_generated` | content_len, prompt_id, elapsed_ms |
| review | `review_passed` | checks: {disclaimer, numbers, banned_words} |
| review | `review_failed` | failed_checks[], retry_count |
| act | `publish_started` | mirror_endpoint, content_hash |
| act | `publish_succeeded` | mirror_url, tx_hash, arweave_hash, gas_cost |
| act | `publish_failed` | error, stage (sign/ipfs/onchain) |
| learn | `reward_observed` | trace_id, tips_usdc, views, shares |

### 9.3 트레이스 (Trace) — 한 글의 일대기

**저장 스키마** (SQLite or MySQL):
```sql
CREATE TABLE agent_traces (
  trace_id        VARCHAR(40) PRIMARY KEY,
  tick_id         VARCHAR(40) NOT NULL,
  started_at      DATETIME NOT NULL,
  ended_at        DATETIME,
  cluster_id      BIGINT,
  outcome         VARCHAR(20),    -- 'PUBLISHED' | 'SKIPPED' | 'FAILED'
  outcome_detail  TEXT,           -- 사유
  mirror_url      VARCHAR(500),
  tx_hash         VARCHAR(80),
  content_excerpt VARCHAR(200),
  est_value       VARCHAR(10),    -- think 단계의 low/med/high
  reward_usdc     DECIMAL(10,4),  -- learn 단계가 24h 후 채움
  reward_views    INT,
  total_gas_usdc  DECIMAL(10,4),
  INDEX (started_at),
  INDEX (cluster_id),
  INDEX (outcome)
);

CREATE TABLE agent_trace_steps (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  trace_id        VARCHAR(40) NOT NULL,
  step_order      INT NOT NULL,
  stage           VARCHAR(20),
  event           VARCHAR(40),
  ts              DATETIME NOT NULL,
  payload_json    TEXT,
  INDEX (trace_id, step_order)
);
```

**조회 UX (CLI 최소, 가능하면 Web)**:
```
$ agent trace last 5
trace_id           outcome      cluster_id  reward_usdc  excerpt
trace-abc123       PUBLISHED    8821        5.00         "삼성전자 유상증자..."
trace-def456       SKIPPED      8822        --           "review_failed: 환각 수치"
trace-ghi789       PUBLISHED    8823        0.00         "두산에너빌리티 계약체결..."
...

$ agent trace show trace-abc123
[04:03:12.345] observe.tick_started    tick=20260523-0403 balance=12.50 daily=0
[04:03:12.500] observe.candidates_fetched  cluster_ids=[8821,8820,8819]
[04:03:12.600] filter.candidate_selected   cluster=8821 why="impactScore=0.72, reward_avg=4.2"
[04:03:13.100] think.llm_call             model=qwen2.5:3b in=850 out=120 ms=487
[04:03:13.100] think.decision             go=true angle="dilution_concern" value=high
[04:03:17.200] draft.draft_generated      len=1524 ms=4100
[04:03:18.800] review.review_passed       checks={disclaimer:ok, numbers:ok, banned:ok}
[04:03:25.100] act.publish_succeeded      url=https://mirror.xyz/0x.../abc tx=0x... gas=0.21
[24h 후]
[04:03:25.000+24h] learn.reward_observed  tips=5.0 views=320 shares=8
```

### 9.4 Prometheus 메트릭 (필수)

```
# tick 단위
agent_tick_total{outcome="published|skipped|idle|failed"} counter
agent_tick_duration_seconds histogram

# LLM
agent_llm_calls_total{stage="think|draft|review"} counter
agent_llm_tokens_total{stage,direction="in|out"} counter
agent_llm_latency_seconds{stage} histogram

# 발행
agent_publish_total{outcome="success|failed"} counter
agent_publish_gas_usdc_total counter
agent_balance_usdc gauge

# 보상
agent_reward_usdc_total counter
agent_reward_per_post_usdc histogram

# 가드레일
agent_kill_switch_triggered_total counter
agent_daily_limit_hit_total counter
agent_balance_floor_hit_total counter
```

### 9.5 알람 (선택, v2)
- 잔액 < floor 알람 → Telegram bot
- kill-switch 자동 발동 (6h reward 0 또는 review 연속 실패) → Telegram
- LLM 호출 실패율 > 10% → 운영자에게

---

## 10. 거버넌스 & 가드레일

### 10.1 확정 정책
| 항목 | 값 | 효과 |
|---|---|---|
| **하루 최대 발행** (Mirror 기준) | 3편 | Mirror 1편 = X thread 1개 + Telegram 1개 자동 동반 |
| **하루 가스 한도** | 2 USDC | Base 가스 0.1~0.3 USDC × 3편 + 여유. X·Telegram은 가스 0 |
| **잔액 floor** | 5 USDC | floor 미만 시 Mirror 발행 중단. X·Telegram은 별도 영향 X (가스 없음) |
| **X Free tier 한도** | 1,500 트윗/월 (X 정책) | 3편/일 × 7트윗 thread = ~630/월 → 여유 충분 |
| **자동 일시정지** | reward 0이 6편 연속 | 좀비 양산 차단 — 사용자가 수동 재개. **reward=Mirror tip만** |
| **kill-switch 자동 발동** | review 연속 실패 5회 | 환각/품질 자동 차단 |
| **kill-switch 수동** | DB flag `AGENT_ENABLED` 토글 | 어드민에서 즉시, 재시작 불필요 |
| **채널별 kill-switch** | `PUBLISH_MIRROR/X/TELEGRAM` 각 toggle | 한 채널만 임시 비활성화 가능 (X 정지 등 대응) |
| **법적 면책** | 모든 글에 자동 삽입 (Mirror·X 마지막 트윗·Telegram 메시지) | §6.3 |
| **금지어 필터** | self-review 통과 필수 (Mirror 본문 + X thread + Telegram 요약) | §6.2 |
| **수치 환각 차단** | self-review 입력 vs 출력 수치 정규식 대조. 요약 단계에서 한 번 더 | §6.2 |

### 10.2 가드레일 우선순위 (매 tick·매 단계)
```
1. kill-switch ON   → 즉시 abort, 모든 단계 차단
2. 잔액 < 5 USDC    → ACT 차단 (THINK/DRAFT는 계속, 학습 데이터로 의미)
3. 일일 가스 ≥ 2    → ACT 차단
4. 일일 발행 ≥ 3    → 다음 tick으로 이월
5. 24h 누적 reward 0 AND 발행 ≥ 6   → 자동 일시정지 (kill-switch ON)
6. review 연속 실패 ≥ 5             → kill-switch 자동 ON
```

### 10.3 키 관리 (보안)
- **핫월렛 잔액 상한**: 100 USDC. 초과분은 콜드월렛 주소로 자동 출금
- **private key 저장**:
  - dev: `.env` (gitignore), `viem.privateKeyToAccount(process.env.WALLET_PK)` 패턴
  - prod: macOS Keychain 또는 1Password CLI. **절대 git/디스크 평문 금지**
  - v2: AWS KMS 또는 GCP KMS 마이그레이션
- **콜드월렛 주소**: 사용자가 직접 보관, 핫월렛은 알지만 콜드월렛 키는 모름

---

## 11. 메모리 & 학습 — SQL + few-shot 라이브러리

**결정**: SQL 테이블에 reward 상위 글을 보관, draft 단계 프롬프트에 few-shot 예시로 주입.

### 11.1 핵심 아이디어
> "에이전트는 모델을 재학습하지 않는다. **컨텍스트(프롬프트)를 진화시켜 행동을 진화시킨다.**"

학습 = 메모리 라이브러리의 갱신.

```
[발행]
trace_id  cluster_id  reward_usdc  views  category  excerpt
abc123    8821        5.0          320    "유상증자"  "...희석 우려..."
def456    8825        0.5          80     "실적공시"  "...영업이익 급증..."
ghi789    8830        0.0          12     "분기보고서"   "..."

  ↓ 24h 후 reward 집계

[메모리 테이블 갱신]
TOP 글 (reward 기준 상위 N개) → agent_memory_few_shots에 저장
  - cluster_category, disclosure_type, impact_direction별로 분리
  - 같은 카테고리 안에서 reward 높은 순으로 N=3개 유지

[다음 글 작성]
새 클러스터 X (유상증자, DOWN) 등장 →
  draft.prompt = SYSTEM + (TOP 3 유사 few-shot) + 새 클러스터 컨텍스트 + USER
  → qwen에 전달
  → 자연스럽게 잘 됐던 글 스타일을 흉내냄
```

### 11.2 학습되는 변수
| 변수 | 어디서 학습 | 어떻게 반영 |
|---|---|---|
| 어떤 카테고리·유형이 reward가 높은가 | `agent_traces` 집계 | filter 단계의 점수 가중치에 반영 — 우선순위 ↑ |
| 어떤 angle(논조)이 reward가 높은가 | think 단계의 `angle` + reward 매핑 | think 프롬프트에 "이전 잘 된 angle: ..." 힌트 |
| 어떤 문체가 reward가 높은가 | 글 본문 + reward | draft 프롬프트에 few-shot 글 본문 인용 |
| 어떤 시간대 발행이 reward가 높은가 | published_at + reward | 트리거 우선순위 조정 (v2) |

### 11.3 메모리 라이브러리 구조

```sql
CREATE TABLE agent_memory_few_shots (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  category          VARCHAR(30),       -- 클러스터 카테고리 (TECH, STOCK 등)
  disclosure_type   VARCHAR(50),       -- 유상증자, 합병/분할 등
  impact_direction  VARCHAR(10),       -- UP | DOWN | NEUTRAL
  trace_id          VARCHAR(40),       -- 원본 글 trace
  content           TEXT,              -- 글 본문 전체
  reward_usdc       DECIMAL(10,4),
  views             INT,
  pinned            BOOLEAN DEFAULT FALSE,  -- 운영자가 수동 핀
  added_at          DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX (category, disclosure_type, reward_usdc DESC)
);
```

### 11.4 갱신 로직 (learn 단계, 24h 후)

```typescript
// 의사 코드
async function learnFromTrace(trace_id: string) {
  const trace = await db.getTrace(trace_id);
  if (!trace || trace.outcome !== 'PUBLISHED') return;

  const reward = await wallet.getTipsReceivedSince(trace.published_at, trace.published_at + 24h);
  const views = await mirror.getViews(trace.mirror_url);
  await db.updateTraceReward(trace_id, reward, views);

  // few-shot 라이브러리 갱신
  if (reward >= REWARD_THRESHOLD_FOR_FEWSHOT) {  // 예: 1 USDC
    await db.insertFewShot({
      category: trace.cluster_category,
      disclosure_type: trace.disclosure_type,
      impact_direction: trace.impact_direction,
      trace_id,
      content: trace.content,
      reward_usdc: reward,
      views,
    });
    // 같은 (category, disclosure_type) 안에서 TOP 3만 유지, 나머지 삭제
    await db.pruneFewShotsToTopN({ groupBy: 'category+type', n: 3 });
  }

  // 메트릭
  metrics.observeReward(reward);
  if (reward === 0) {
    state.zeroRewardStreak++;
    if (state.zeroRewardStreak >= 6) {
      await guard.pause('reward_0_streak_6');
    }
  } else {
    state.zeroRewardStreak = 0;
  }
}
```

### 11.5 cold start 해결 — 기존 클러스터 자동 시드 (확정)

**확정 방식**: 최근 30일 기존 backend `agent_traces`가 비어있으므로, 다음 절차로 5편을 미리 생성.

**스크립트**: `agent-wallet/scripts/seed-fewshots.ts`
```typescript
// 의사 코드
async function seedFewShots() {
  // 1. 기존 backend의 최근 30일 trendingScore 상위 5 클러스터 조회
  const candidates = await axios.get('http://backend:8088/api/v1/clusters/trending', {
    params: { windowHours: 24 * 30, limit: 30 },
  });

  // 2. 카테고리 다양성 우선 — TECH, STOCK, ECONOMY 등에서 1개씩 골고루
  const diversePicks = pickByCategoryDiversity(candidates.data, 5);

  // 3. 각 클러스터에 대해 draft 프롬프트로 글 생성 (학습 모드 — act 단계 skip)
  for (const cluster of diversePicks) {
    const intraday = await axios.get(`/api/v1/clusters/${cluster.id}/intraday`);
    const detail   = await axios.get(`/api/v1/clusters/${cluster.id}`);

    const drafted = await llm.draft({
      system: PROMPT_SEED_SYSTEM,    // 시드용 시스템 프롬프트 (예시 없이 잘 쓰라는 강한 가이드)
      input: { cluster, intraday: intraday.data, members: detail.data.members },
    });

    // 4. 운영자에게 출력 → 수동 검토 → 승인 시 DB에 pinned=true로 저장
    console.log(`\n=== 시드 후보 ${cluster.id} (${cluster.categoryDisplayName}) ===\n`);
    console.log(drafted);
    const approved = await prompt('이 글을 시드로 채택? (y/n)');
    if (approved === 'y') {
      await db.insertFewShot({
        category: cluster.category,
        disclosure_type: detail.disclosureType ?? 'NEWS',
        impact_direction: intraday.impact?.impactDirection ?? 'NEUTRAL',
        trace_id: `seed-${cluster.id}`,
        content: drafted,
        reward_usdc: 0,   // 시드는 reward 없음
        views: 0,
        pinned: true,
      });
    }
  }
}
```

**왜 이 방식인가**:
- ✅ **자동성**: 운영자가 글을 직접 쓸 시간 절약
- ✅ **일관성**: 실제 운영 때 쓸 draft 프롬프트와 동일한 경로 사용 → 학습된 스타일 일관
- ✅ **검증**: 운영자 수동 승인이 한 번 들어가 품질 게이트 역할
- ✅ **카테고리 분포**: pickByCategoryDiversity로 TECH/STOCK/ECONOMY/CRYPTO 등 골고루 → 다양한 컨텍스트에서 few-shot 작동

---

## 12. 글 프롬프트 템플릿

### 12.1 think 프롬프트 (go/no-go 결정)
```
[시스템]
당신은 한국 증시 공시 분석가입니다. 주어진 클러스터를 보고
이 공시 묶음에 대해 1,500자 분석 글을 쓸 가치가 있는지 결정하세요.

[기준]
- 시장 임팩트가 실측 분봉으로 확인되었는가
- 다른 매체에서 이미 충분히 다뤘는가 (sourceCount 고려)
- 단순 정정·임원변경 등 임팩트 낮은 공시인가

[입력]
클러스터: {cluster_label}
공시 유형: {disclosure_type}
멤버 수: {member_count}
소스 수: {source_count}
분봉 임팩트: 가격 {price_change_pct}%, 거래량 ×{volume_amp}, 피크 +{peak_min}분
방향: {impact_direction}

[출력 — JSON만]
{
  "go": true | false,
  "angle": "한 단어 라벨 (dilution_concern | earnings_beat | corporate_action | ...)",
  "est_value": "high | med | low",
  "reasoning": "한 줄 설명 (한국어)"
}
```

### 12.2 draft 프롬프트 (본문 생성)
```
[시스템]
당신은 한국 증시 공시 분석가입니다. 다음 클러스터 정보와 분봉 임팩트를 바탕으로
정확하고 균형 잡힌 1,200~1,800자 분석 글을 한국어로 작성하세요.

[원칙]
- 입력에 없는 수치는 절대 만들지 마세요 (시가총액·P/E·목표주가 등 금지)
- "매수/매도/추천/확실/반드시" 등 단정·권유 어휘 금지
- 4블록 구조: 사실(200-300) / 시장반응(300-400) / 해석(500-700) / 정리(100-200)
- 끝에 반드시 다음 면책 문구 포함 (그대로):
  "※ 본 글은 AI 에이전트가 공개 데이터(DART 공시, 분봉)를 기반으로 자동 생성한 정보입니다.
    투자 자문이 아니며, 모든 투자 판단의 책임은 독자에게 있습니다."

[참고 예시 — 과거 잘 됐던 글 (few-shot, reward 상위 N개)]
{{#each few_shots}}
=== 예시 {{@index}} (카테고리: {{category}}, reward: {{reward_usdc}} USDC) ===
{{content}}
{{/each}}

[새로 쓸 클러스터]
종목: {{stock_name}} ({{stock_code}})
공시 유형: {{disclosure_type}}
발행 시각: {{filing_time}}
공시 본문 (대표 멤버):
{{representative_article_content}}

분봉 임팩트:
- 가격 변화: {{price_change_pct}}%
- 거래량 증폭: ×{{volume_amplification}}
- 피크 분봉: +{{peak_volume_minute}}분
- 방향: {{impact_direction}}

각도 (think 단계 결정): {{angle}}

[출력]
마크다운으로 글만 출력하세요. 설명 없이 글 본문만.
```

### 12.3 self-review 프롬프트 (검증)
```
[시스템]
다음 글이 운영 가이드라인을 만족하는지 점검하세요.

[체크 항목]
1. 면책 문구가 정확히 포함되었는가 (글자 단위 일치)
2. "매수, 매도, 추천, 확실, 반드시" 등 단정·권유 어휘가 없는가
3. 입력 수치(아래 제시)와 글 본문의 수치가 일치하는가
4. 글 길이가 1,200~1,800자인가
5. 4블록 구조(사실/시장반응/해석/정리)가 식별 가능한가

[입력 수치 — 환각 차단용]
- 가격 변화: {{price_change_pct}}%
- 거래량 증폭: ×{{volume_amplification}}
- 멤버 수: {{member_count}}

[글 본문]
{{drafted_content}}

[출력 — JSON만]
{
  "passed": true | false,
  "checks": {
    "disclaimer": "ok | fail",
    "banned_words": "ok | fail",
    "numbers_match": "ok | fail",
    "length": "ok | fail",
    "structure": "ok | fail"
  },
  "issues": ["문제점 1", "문제점 2", ...]
}
```

### 12.4 X Thread 요약 프롬프트
```
[시스템]
당신은 한국 증시 정보를 X(Twitter) Thread로 요약하는 작가입니다.
주어진 분석 글을 5~7개 트윗으로 분해하세요.

[원칙]
- 트윗 1: 핵심 요약 (종목명 + 한 줄 fact + 임팩트 수치). 270자 이내.
- 트윗 2~6: 본문 핵심 포인트 1개씩. 각 270자 이내.
- 트윗 마지막: "👉 자세히 보기: {mirror_url}"
- 모든 트윗에 hashtag 1~2개 (#삼성전자 #공시 등)
- 입력에 없는 수치 만들지 마세요
- "매수/매도/추천" 어휘 금지
- 한국어, 짧고 가독성 좋게

[입력]
원본 글 (Mirror 본문):
{{mirror_content}}

Mirror 링크:
{{mirror_url}}

[출력 — JSON만]
{
  "tweets": [
    "트윗 1...",
    "트윗 2...",
    ...
    "마지막 트윗 (Mirror 링크 포함)"
  ]
}
```

### 12.5 Telegram 요약 프롬프트
```
[시스템]
당신은 한국 증시 알림 채널 작가입니다. 주어진 분석 글을
200자 이내 단일 메시지로 요약하세요.

[원칙]
- 한 줄 요약 (종목명 + 공시 유형 + 임팩트 수치)
- 한 줄 핵심 해석
- 끝에 "📖 분석 전문: {mirror_url}\n🐦 Thread: {x_thread_url}"
- 입력에 없는 수치 만들지 마세요

[입력]
원본 글:
{{mirror_content}}

Mirror 링크: {{mirror_url}}
X Thread 링크: {{x_thread_url}} (없으면 빈 문자열)

[출력]
플레인 텍스트만. 마크다운 없이.
```

### 12.6 채널별 self-review 추가 검증
Mirror 본문 self-review (§12.3) 통과 후, 요약 단계에도 추가 검증:
- X thread: 각 트윗 280자 이하, 합산 reward 인용 수치 ≠ Mirror 본문 수치 → 실패
- Telegram: 200자 이하, 수치 인용 일치

실패 시 해당 채널 발행만 건너뜀 (Mirror는 이미 발행됐으므로 보존).

### 12.7 프롬프트 버전 관리
`agent_prompts` 테이블에 버전·키 단위 저장 — 기존 `prompt_templates` 패턴 차용.
프롬프트 변경 시 새 버전 생성, A/B 비교 가능 (v2).

---

## 13. 출시 단계 — Local Dummy → Testnet → Mainnet

**구조**: 일자 단위 ✗, **마일스톤 단위 ○** (사용자 합의: 1주 연속 작업 시간 활용).
**총 추정**: ~32h 연속 구현 + 24h 운영 관찰 = **약 1주**.

### 13.1 마일스톤 (M1~M8 + Seed)

| # | 마일스톤 | 추정 | 산출물 | 통과 기준 |
|---|---|---|---|---|
| **M1** | 레포 스캐폴드 + 인프라 | 4h | `agent-wallet/` 디렉토리, package.json, tsconfig, pino 로거, `agent_state`/`agent_traces`/`agent_trace_steps` SQLite 스키마, config 로더 | `npm test` 통과, 로거가 JSON 출력, DB 초기화 명령 동작 |
| **M2** | observe + filter | 4h | `observe.ts` (backend HTTP 호출), `filter.ts` (룰 기반 후보 선택), `agent_state` 가드레일 (kill-switch, 일일 한도) | mock 응답으로 tick 1회 실행, trace 1개 생성, 로그에 `tick_started` `candidates_fetched` `candidate_selected/skipped` 이벤트 모두 기록 |
| **M3** | think + draft + 메모리 로딩 | 4h | `think.ts` (Ollama JSON 응답), `draft.ts` (few-shot 주입), `memoryStore.ts` (agent_memory_few_shots CRUD) | go=true 케이스 think 실행 → draft 본문 1편 생성. few-shot 0~3개 자동 로드 확인 |
| **M4** | self-review + 환각 차단 | 3h | `selfReview.ts` (5개 체크), 입력 수치 vs 출력 수치 정규식 대조 로직 | 환각 수치를 일부러 포함한 글 → review 실패. 정상 글 → 통과. 연속 실패 5회 시 kill-switch 자동 ON |
| **M5** | act mock + trace 완성 | 3h | `act.ts` mock 모드 (글을 `data/posts/{trace_id}.md` 저장), CLI `agent trace show <id>`/`agent trace last N` | trace_id로 모든 7단계 재현. CLI 출력 §9.3 예시처럼 보임 |
| **M6** | wallet (viem) | 4h | `viemClient.ts` (Base Sepolia 연결), `walletSigner.ts` (env private key 로드 + 서명 단위 테스트), `agent_wallet_ledger` 테이블, 잔액·가스 가드레일 | 테스트넷 USDC 자기 자신에게 transfer tx 성공, ledger에 기록, 잔액 floor 검사 동작 |
| **M7** | Mirror SDK 통합 (testnet) | 4h | `mirrorPublisher.ts` — Mirror REST/GraphQL API 호출, IPFS 저장, onchain entry 서명. act.ts mock 모드 → live testnet 모드 토글 | 테스트넷에 실제 글 1편 발행 성공, mirror_url + tx_hash 반환, ledger에 가스 기록 |
| **M7.5** | X Thread + Telegram | 3h | `xPublisher.ts` (twitter-api-v2, OAuth 1.0a, thread reply 체인), `telegramPublisher.ts` (Bot API sendMessage), `publisherFanout.ts` (Promise.allSettled 오케스트레이션), §12.4·12.5 요약 프롬프트 | 1편 Mirror 발행 시 X thread 5트윗 + Telegram 메시지 자동 발행. 채널별 self-review 통과, 채널 1개 실패해도 다른 채널 발행 진행, trace에 3개 URL 모두 기록 |
| **M8** | tipListener + learn | 4h | `tipListener.ts` (Base 체인 USDC Transfer 이벤트 풀링), `learn.ts` (24h 지연 평가 worker), few-shot 자동 진입 로직 | 운영자가 수동 testnet USDC 1 → 24h 후 learn 실행 → trace.reward_usdc 갱신 + few-shot 진입 |
| **Seed** | cold start 자동 시드 | 2h | `scripts/seed-fewshots.ts` (§11.5) — backend 트렌딩 상위 → draft → 운영자 승인 → pinned=true 저장 | 시드 5편 DB 진입, 다음 운영 tick에서 few-shot로 로딩되어 draft에 인용 |
| **운영 관찰** | testnet 24h 운영 | (대기) | 실제 24h 자율 운영, trace 검토 | Phase L 통과 기준(§13.2) 충족 |

**연속 작업 권장 순서**: M1 → M2 → M3 → M4 → M5 → Seed → M6 → M7 → **M7.5** → M8 → 운영 관찰.
**총 추정**: ~35h (M1~M8 32h + M7.5 3h)

> M5 직후 Seed를 끼우는 이유: mock 모드에서 시드를 만들면 실제 글 발행 없이 라이브러리만 채울 수 있어 안전. M6 이후는 실제 트랜잭션이 들어가므로 시드 작업이 가스 낭비.
>
> M7 직후 M7.5: Mirror 단일 발행이 안정된 직후 X·Telegram 병렬 발행을 얹어야 디버깅이 깨끗. 한꺼번에 만들면 어느 채널 문제인지 분간 어려움.

### 13.2 Phase별 통과 기준 (운영 관찰)

각 마일스톤이 끝난 후 ~24h 운영 관찰. 통과해야 다음 Phase로.

**Phase L 통과 기준 (mock 모드 24h)**:
- ✅ tick 누락 0건 (5분 × 288회)
- ✅ trace 50개 이상 생성, 모두 trace_id로 재현 가능
- ✅ mock 발행 글 10편 검토 → 면책·금지어·수치 환각 0건
- ✅ kill-switch / 일일 한도 / 잔액 floor 강제 트리거 → 모두 정상 동작

**Phase T 통과 기준 (testnet 24~48h)**:
- ✅ Mirror testnet에 실제 글 3~5편 발행 성공
- ✅ X Thread 3~5개 (운영자 X 계정에 자동 발행, 매번 5~7트윗)
- ✅ Telegram 채널에 3~5개 메시지 발행
- ✅ 1편의 trace에 3개 채널 URL 모두 기록 + content_excerpt 일치
- ✅ 채널 1개 강제 실패 (예: X token 임시 무효화) → 다른 채널은 정상 발행
- ✅ 가스비 회계 ledger vs tx 영수증 일치
- ✅ tipListener가 수동 입금 100% 캡처
- ✅ few-shot 라이브러리에 새 글 1편 이상 자동 진입

**Phase M (mainnet 한정, 잔액 10 USDC, 1주 운영)**:
- ✅ 무사고 (긴급 kill-switch 0건)
- ✅ 발행 7~21편 (하루 1~3편)
- ✅ 최소 1편이 reward > 0
- ✅ 환각·금지어·면책 누락 0건
- ✅ 사용자 신고 0건 또는 자체 해결

**Mainnet 통과 → §2 H1·H2 가설 검증 (1개월 본격 운영) 진입**.

---

## 14. 데이터베이스 스키마

`agent-wallet/data/agent.db` (SQLite) 또는 기존 MySQL 별도 스키마 `agent_*`.

### 14.1 핵심 테이블

```sql
-- 트레이스 (한 글의 일대기) — 트라이채널 확장
CREATE TABLE agent_traces (
  trace_id        VARCHAR(40) PRIMARY KEY,
  tick_id         VARCHAR(40) NOT NULL,
  started_at      DATETIME NOT NULL,
  ended_at        DATETIME,
  cluster_id      BIGINT,
  cluster_category VARCHAR(30),
  disclosure_type VARCHAR(50),
  impact_direction VARCHAR(10),
  outcome         VARCHAR(20),       -- 'PUBLISHED' | 'PARTIAL_FAIL' | 'SKIPPED' | 'FAILED'
  outcome_detail  TEXT,
  angle           VARCHAR(40),
  est_value       VARCHAR(10),
  content_excerpt VARCHAR(200),
  content         TEXT,
  -- 채널별 발행 결과 (NULL = 미발행)
  mirror_url      VARCHAR(500),
  mirror_tx_hash  VARCHAR(80),
  mirror_arweave_hash VARCHAR(80),
  mirror_status   VARCHAR(20),       -- 'SUCCESS' | 'FAILED' | 'SKIPPED'
  x_thread_url    VARCHAR(500),
  x_thread_tweet_ids TEXT,            -- JSON array
  x_status        VARCHAR(20),
  telegram_message_id BIGINT,
  telegram_status VARCHAR(20),
  -- 회계
  total_gas_usdc  DECIMAL(10,4),
  reward_usdc     DECIMAL(10,4),     -- Mirror tip만 (X·Telegram은 reward 없음)
  reward_views    INT,                -- Mirror 조회수
  reward_evaluated_at DATETIME,
  INDEX (started_at),
  INDEX (cluster_id),
  INDEX (outcome, started_at)
);

-- 트레이스 단계별 이벤트
CREATE TABLE agent_trace_steps (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  trace_id        VARCHAR(40) NOT NULL,
  step_order      INT NOT NULL,
  stage           VARCHAR(20),
  event           VARCHAR(40),
  ts              DATETIME NOT NULL,
  payload_json    TEXT,
  INDEX (trace_id, step_order)
);

-- few-shot 메모리 라이브러리
CREATE TABLE agent_memory_few_shots (
  id                BIGINT AUTO_INCREMENT PRIMARY KEY,
  category          VARCHAR(30),
  disclosure_type   VARCHAR(50),
  impact_direction  VARCHAR(10),
  trace_id          VARCHAR(40),
  content           TEXT,
  reward_usdc       DECIMAL(10,4),
  views             INT,
  pinned            BOOLEAN DEFAULT FALSE,
  added_at          DATETIME DEFAULT CURRENT_TIMESTAMP,
  INDEX (category, disclosure_type, reward_usdc DESC),
  INDEX (pinned)
);

-- 발행 회계 (가스/잔액 추적)
CREATE TABLE agent_wallet_ledger (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  ts              DATETIME NOT NULL,
  tx_hash         VARCHAR(80),
  trace_id        VARCHAR(40),
  direction       VARCHAR(10),   -- 'OUT' (gas, withdraw) | 'IN' (tip)
  amount_usdc     DECIMAL(10,4),
  balance_after   DECIMAL(10,4),
  note            VARCHAR(200),
  INDEX (ts),
  INDEX (trace_id)
);

-- 상태 (가드레일 카운터)
CREATE TABLE agent_state (
  key             VARCHAR(50) PRIMARY KEY,
  value           VARCHAR(200),
  updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP
);
-- 예: AGENT_ENABLED=true, ZERO_REWARD_STREAK=2, REVIEW_FAIL_STREAK=0, DAILY_PUBLISH_COUNT_20260523=2
```

### 14.2 운영 쿼리 예시

```sql
-- 오늘 발행한 글 트레이스
SELECT trace_id, cluster_id, outcome, content_excerpt, reward_usdc
FROM agent_traces
WHERE DATE(started_at) = CURDATE()
ORDER BY started_at DESC;

-- 최근 7일 카테고리별 reward 평균
SELECT cluster_category, COUNT(*) AS posts, AVG(reward_usdc) AS avg_reward
FROM agent_traces
WHERE reward_evaluated_at IS NOT NULL
  AND started_at > NOW() - INTERVAL 7 DAY
GROUP BY cluster_category
ORDER BY avg_reward DESC;

-- few-shot 라이브러리 현황
SELECT category, disclosure_type, COUNT(*) AS examples, AVG(reward_usdc) AS avg_reward
FROM agent_memory_few_shots
GROUP BY category, disclosure_type;
```

---

## 15. 리스크

(§11 → §15로 번호 이동. 내용 동일)

| 리스크 | 위험도 | 대응 |
|---|---|---|
| **법적 — 투자 자문 위반** | ★★★ | §6.3 면책 + §6.2 금지어 |
| **수치 환각** | ★★★ | §12.3 self-review 정규식 + 실패 시 발행 포기 |
| **사이버 — 키 탈취** | ★★★ | §10.3 핫월렛 상한 100 USDC + KMS 마이그레이션(v2) |
| **품질 — 잡스러운 글** | ★★ | §10.1 한도 3편 + reward 0×6 자동 일시정지 |
| **명성 — 잘못된 정보** | ★★ | 발행 후 1h 사용자 신고 가능, 누적 시 비공개 (v2) |
| **재정 — gas 양산** | ★★ | §10 floor 5 USDC + 가스 2 USDC/day |
| **관측 사각 — 무슨 일 했는지 모름** | ★★★ | §9 — Observability 1급 시민 |
| **시스템 — 기존 인프라 영향** | ★ | 별도 서비스, read-only API만 호출 |

---

## 16. 비범위 (Out of Scope)

본 PRD MVP에서 **하지 않을 것**:
- ❌ 거래 실행 (단순 정보 콘텐츠만)
- ❌ DEX 스왑·lending·staking
- ❌ NFT 발행
- ❌ 다른 에이전트와의 협업/메시징
- ❌ 사람 사용자 대상 챗봇
- ❌ 한국어 외 다국어
- ❌ Tier 2/3 (승인 워크플로우)
- ❌ 자체 토큰 발행
- ❌ Farcaster·LinkedIn 등 추가 채널 (v2)
- ❌ 여러 글 포맷
- ❌ 모델 fine-tuning (학습은 few-shot 라이브러리로만 — LanceDB 벡터 검색 v2.0 부터 활성화됨)
- ❌ Tistory·Naver블로그 (API 제약으로 사실상 불가)
- ❌ X Premium revenue share 수익화 (reward signal 혼선)

---

## 17. v1.0 마무리 — 즉시 시작 가능

**모든 토의 완료**. 코드 작업 시작 신호.

### 즉시 다음 액션
1. `agent-wallet/` 디렉토리 생성 (M1 착수)
2. Base Sepolia testnet 계정 생성 → faucet으로 testnet ETH·USDC 확보
3. Ollama qwen2.5:3b 가용성 확인 (이미 backend가 사용 중이므로 OK)
4. Mirror.xyz 계정 페어링 (운영자 본인 지갑)
5. **X Developer Portal**: 앱 생성 → OAuth 1.0a access token 발급 → 프로필에 "🤖 Automated" 표기
6. **Telegram**: `@BotFather`로 봇 생성 → BOT_TOKEN 발급 → 채널 만들고 봇을 admin으로

### PRD 진화 트리거
다음 PRD 버전(v1.1)은 다음 중 하나가 발생 시 작성:
- Phase L/T/M 중 하나가 통과 기준 미달 → 회고 + 정책 조정
- 1개월 운영 후 H1·H2 가설 검증 결과
- Tier 2 (사람 승인) 또는 멀티 포맷 도입 요구

### 본 PRD의 작성·합의 이력
- v0.1: 컨셉·가설·4가지 결정 (1라운드)
- v0.2: 글 포맷·트리거·통합·Observability·거버넌스 일부 (2라운드)
- v0.3: 메모리·학습·거버넌스 수치·출시 단계·DB 스키마·프롬프트 (3라운드)
- v1.0: 마일스톤 분해·자동 시드 (4라운드)
- v1.1: 트라이채널 확장 Mirror + X(Free) + Telegram. M7.5 마일스톤, 채널별 가드레일 + 요약 프롬프트 + DB 스키마 채널 컬럼 확장 (5라운드)
- v1.2: §4 기존 시스템 통합 가이드 명세 (6라운드, 미완)
- v2.0: **Python 전환** + **AI 친화 DB (SQLite + LanceDB 혼합)**. 벡터 검색 활성화로 §11 메모리 강화. (7라운드, 본 버전)
  - M1 (Python 스캐폴드) 구현 완료: pyproject.toml, config (pydantic-settings), logger (structlog), SQLite 4테이블, LanceDB few_shots, trace helper, `agent-init-db` CLI, 29개 pytest 통과

---

**PRD 끝.**


---

## 11. 리스크

| 리스크 | 위험도 | 대응 |
|---|---|---|
| **법적 — 투자 자문 위반** | ★★★ | §6.3 면책 + §6.2 금지어 |
| **수치 환각** | ★★★ | §6.2 self-review 정규식 대조 + 실패 시 발행 포기 |
| **사이버 — 키 탈취** | ★★★ | §10.3 핫월렛 상한 + KMS 마이그레이션 |
| **품질 — 잡스러운 글** | ★★ | §10.1 한도 3편 + 자동 일시정지 |
| **명성 — 잘못된 정보** | ★★ | 발행 후 1h 사용자 신고 가능, 누적 시 비공개 |
| **재정 — gas 양산** | ★★ | §10.2 잔액 floor |
| **관측 사각 — 무슨 일 했는지 모름** | ★★★ | §9 — Observability를 1급 시민으로 |
| **시스템 — 기존 인프라 영향** | ★ | 별도 서비스, read-only API만 호출 |

---

## 12. 비범위 (Out of Scope)

본 PRD MVP 단계에서 **하지 않을 것**:
- ❌ 거래 실행 (단순 정보 콘텐츠만)
- ❌ DEX 스왑·lending·staking 등 DeFi 액션
- ❌ NFT 발행
- ❌ 다른 에이전트와의 협업/메시징
- ❌ 사람 사용자 대상 챗봇 (RAG 챗 등)
- ❌ 한국어 외 다국어
- ❌ Tier 2/3 (승인 워크플로우)
- ❌ 자체 토큰 발행
- ❌ X(Twitter), Farcaster 동시 발행 (Mirror 단일)
- ❌ 여러 글 포맷 (단일 분석 글만)

---

## 13. 다음 토의 라운드

PRD v0.3 으로 가기 전 결정할 3가지:

### R3-Q1. 메모리 & 학습 메커니즘
- **A. 단순 SQL 통계**: `agent_traces` 테이블에서 (cluster_features → reward) 집계만 보고 filter 단계에서 가중치 결정. 가장 단순.
- **B. SQL + few-shot 라이브러리**: reward 상위 글 N개를 별도 테이블에 보관, draft 단계에 few-shot 예시로 주입. 글 품질 진화 가시적.
- **C. 벡터 DB + 유사 사례 회상**: 새 클러스터 임베딩으로 과거 유사 글 N개 검색, draft에 인용. 복잡도 ↑, 효과 검증 필요.

### R3-Q2. §10.2 미정 거버넌스 수치
- 가스 한도 / 잔액 floor / 자동 일시정지 / review 연속실패 — 4개 수치 한 번에.

### R3-Q3. 출시 단계
- **A. 테스트넷 1주 → 메인넷 한정 (잔액 20 USDC) 2주 → 정식**
- **B. 처음부터 메인넷, 잔액 10 USDC로 시작, 1주 관찰 후 확장**
- **C. local dummy 모드 1주 (Mirror 발행 mock) → 테스트넷 1주 → 메인넷**

