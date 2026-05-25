# 📡 TeleNews — 다중 소스 투자 인사이트 플랫폼

> **텔레그램 + RSS 신문사 + DART 공시**에서 콘텐츠를 자동 수집하고,
> Ollama 로컬 LLM으로 요약·분류·클러스터링하여
> 트렌딩 이슈·종목 차트 분석·AI 자율 블로그·사용자 수직선까지 한 번에 제공합니다.

---

## 📌 Executive Summary

| 영역 | 내용 |
|------|------|
| **Problem** | 투자/리서치는 뉴스·공시·블로그·차트가 산재돼 탐색·중복 제거·중요도 판단을 사람이 매번 수행해야 함. 의사결정 로그와 검수 이력이 부족해 학습이 누적되지 않음. |
| **Hypothesis** | LLM을 단순 요약 도구가 아닌 **수집 → 정규화 → 분류 → 클러스터링 → 자동 발행 → 사용자 개인화**로 이어붙이면, 같은 인력으로 더 많은 이슈를 놓치지 않고 처리할 수 있다. |
| **Solution** | ① RSS·텔레그램·DART·Yahoo Finance 통합 수집 → ② Ollama(qwen2.5:3b + bge-m3) 100% 로컬 요약·분류·클러스터링 → ③ 자동 발행 + 어드민 큐레이션 → ④ AI 자율 블로그(agent-wallet) + 사용자 수직선(/me) + 공유 브리핑(/b) |
| **Outcome** | 단일 `articles` 테이블에 NEWS / DISCLOSURE / RESEARCH를 통합. 외부 API 키 없이 macOS Metal GPU만으로 운영. 관심종목 기반 Brief 인박스 + DART/분봉 임팩트 자율 블로그가 실시간으로 누적. |

---

## 🏗️ 데이터 파이프라인 한눈에 보기

**RSS·텔레그램·DART** 수집 → **Ollama 요약+분류** → **bge-m3 임베딩** → **클러스터링 + intraday impact** → **publish_rules 자동 발행** → REST 노출.
모두 `ScrapingScheduler`의 **21개 cron job**으로 돌아가며, 최종 산출물은 `MySQL` (Flyway V1~V48, 40+ 테이블) 에 적재됩니다.

```mermaid
flowchart LR
    I["수집<br/>Telegram / RSS / DART"] --> S["요약 + 분류<br/>OpenAI / Ollama"]
    S --> E["임베딩 bge-m3<br/>1024d"]
    E --> C["클러스터링<br/>+ velocity / intraday / Lane D"]
    C --> P["자동 발행<br/>publish_rules"]
    P --> R["REST /api/v1/..."]
    DB[("MySQL<br/>Flyway V1~V48<br/>40+ tables")] -.-> R
    SCH["ScrapingScheduler<br/>21개 cron job"] --> I
    SCH --> S
    SCH --> E
    SCH --> C
    SCH --> P
    AG["외부 agent (Python)"] -->|"GET /clusters/trending"| R
```

> 시스템 전체 흐름 · ER · 스케줄러 · agent tick 시퀀스 등 **5장 상세 다이어그램**은 별도 `Docs/diagrams/` 문서로 분리.

---

## 📸 주요 화면

전체 35장(사용자 공개 + Stage 4 사용자 수직선 + AI 자율 블로그 + 어드민)으로 전체 기능을 보여드립니다.

---

## 👤 사용자 화면 (공개)

### 🔥 1. 메인 피드 — 트렌딩 클러스터 + 13개 카테고리

비슷한 주제의 기사를 자동으로 묶어 "지금 뜨는 이슈"로 보여주고,
4가지 정렬(최신/추천/인기/중요도)과 13개 카테고리, 4가지 콘텐츠 유형 필터로 빠르게 탐색합니다.

![메인 피드 + 트렌딩 클러스터](Docs/screenshots/14-main-feed-trending.png)

### 📑 2. 메인 피드 (초기 버전, 이미지 썸네일)

썸네일 이미지와 함께 카테고리별 뉴스 카드 그리드 — 기본 피드 레이아웃의 출발점.

![메인 피드 (썸네일 카드)](Docs/screenshots/01-news-feed.png)

### 📂 3. 카테고리별 무한스크롤

13개 카테고리 탭을 좌측 사이드바로 빠르게 전환하고, 스크롤로 추가 기사를 자동 로드합니다.

![카테고리 사이드바 + 무한스크롤](Docs/screenshots/07-news-feed-categories.png)

### 📄 4. 기사 상세 — 히어로 이미지 + AI 요약

대형 히어로 이미지와 AI 요약·키워드·중요도·감성, 원문 링크를 함께 제공합니다.

![기사 상세 - 상단](Docs/screenshots/02-article-detail.png)

### 📃 5. 기사 상세 — 원본 콘텐츠 + 공시 메타

본문 단락과 함께 공시(DART)일 때는 공시 유형·접수일자·대상 종목 메타 정보를 함께 표시합니다.

![기사 상세 - 본문](Docs/screenshots/03-article-detail-content.png)

### 📈 6. 종목 차트 × 뉴스 분석

캔들 차트에서 날짜를 클릭하면 해당일 종목 관련 뉴스·공시·리서치가 우측 패널에 표시되고,
3개 AI 에이전트(뉴스/차트/포트폴리오)가 통합 시그널을 생성합니다.

![종목 분석 — 캔들 차트 + AI 시그널](Docs/screenshots/15-stock-analysis.png)

### 🔐 7. 관리자 로그인

JWT 기반 인증으로 어드민 패널에 진입합니다 (로컬 개발용 계정은 `.env.example` 참고).

![관리자 로그인](Docs/screenshots/08-login.png)

---

## 🛠 관리자 화면

### 🧭 8. 어드민 대시보드

채널·기사·큐레이션 현황과 시스템 상태를 한눈에 파악합니다.

![어드민 대시보드](Docs/screenshots/16-admin-dashboard-v2.png)

### ⚙️ 9. 피드 관리 — 자동 발행 규칙 + 인기 기사 통계

소스 신뢰도·중요도·소스 유형·제목 길이 4가지 규칙으로 RSS 뉴스를 자동 발행하고,
인기 기사 Top 10과 카테고리별 열람 통계를 한눈에 확인합니다.

![피드 관리 — 자동 발행 규칙 + 인기 기사 통계](Docs/screenshots/17-admin-feed-rules.png)

### 🧩 10. 클러스터 큐레이션

bge-m3 임베딩 기반 온라인 임계값 클러스터링으로 비슷한 기사를 그룹화하고,
검토 대기 → 자동 발행 → 발행 → 반려/보관 워크플로우로 관리합니다.

![클러스터 큐레이션](Docs/screenshots/18-admin-clusters.png)

### 📰 11. 뉴스 큐레이션 (단건)

AI가 요약한 기사를 검토 → 발행/반려/보류 워크플로우로 관리합니다.
썸네일·소스·카테고리·중요도·감성 정보를 카드 단위로 묶어 보여줍니다.

![뉴스 큐레이션](Docs/screenshots/13-news-curation.png)

### 📡 12. 소스 · 테마 통합 관리

RSS / 텔레그램 / DART / KIND / 증권사 5종 소스를 탭으로 분리해 관리합니다.

![소스 · 테마 통합 관리](Docs/screenshots/05-channel-management.png)

### 🌐 13. 소스 등록 (RSS URL 검증 + 미리보기)

RSS URL을 등록하기 전에 유효성 검증과 피드 미리보기를 제공합니다.

![RSS 소스 관리](Docs/screenshots/10-source-management.png)

### 🏷 14. 테마 관리

투자 도메인 테마(경제·주식·암호화폐·부동산 등)를 CRUD로 관리하고 소스에 매핑합니다.

![테마 관리](Docs/screenshots/11-theme-management.png)

### 🧮 15. 분류 규칙 관리 (키워드 · 소스 · AI 프롬프트)

키워드 / 소스 기반 / AI 프롬프트 3가지 유형의 분류 규칙을 CRUD로 관리하고 일괄 재분류합니다.

![분류 규칙 관리](Docs/screenshots/12-classification-rules.png)

### 🎯 16. 하이브리드 카테고리 분류 (AI Anchor)

키워드·임베딩·소스·AI 백업 4단 결정 트리로 기사를 분류하고,
카테고리별 anchor 텍스트와 신뢰도, 분류 분포 통계를 시각화합니다.

![AI 분류 anchor 관리](Docs/screenshots/19-admin-anchors.png)

### 📝 17. 프롬프트 템플릿 관리 (배포 없이 편집)

요약·정제·생성 3개 레이어 × 8종 프롬프트를 관리자 UI에서 직접 편집·버전 관리하고,
드라이런으로 안전하게 검증한 뒤 활성화합니다.

![프롬프트 템플릿 관리](Docs/screenshots/20-admin-prompts.png)

### ✨ 18. AI 콘텐츠 만들기 (트위터·블로그 자동 생성)

수집된 기사를 수동 선택 또는 최신 N개 모드로 선택해
2-Layer AI 파이프라인(정제 → 포맷 생성)으로 트위터 스레드·블로그 포스트를 자동 작성합니다.

![콘텐츠 만들기 위저드](Docs/screenshots/21-admin-contents-wizard.png)

---

## 👤 Stage 4 — 사용자 수직선 (`/me/*`)

> 환경변수 어드민이 아닌 **DB 가입 사용자** 전용 영역. 관심종목 기반 Brief 인박스를 중심으로
> 포트폴리오·의사결정·다이어리·가설 트래커가 한 사이드바에서 연결됩니다.

### 📬 19. `/me` — 내 Brief 인박스

관심종목에서 발생한 트리거(Why Moved? F1~F4)를 24시간 보관하며,
관련 보도·섹터 지수까지 한 카드에 묶어 보여주는 개인화 피드.

![내 Brief 인박스](Docs/screenshots/22-me-inbox.png)

### ⭐ 20. `/me/watchlist` — 관심종목

종목코드·메모·알림 토글을 한 줄로 관리하는 워치리스트 (최대 50개).
온보딩에서 등록한 5종목이 그대로 인박스 트리거 대상이 됩니다.

![관심종목](Docs/screenshots/23-me-watchlist.png)

### 💼 21. `/me/portfolio` — 포트폴리오

보유 종목·평균 매수가·평가 손익을 한눈에 추적하고,
매수 기록을 추가하면 watchlist 시그널과 자동으로 묶어 평가합니다.

![포트폴리오](Docs/screenshots/24-me-portfolio.png)

### 📓 22. `/me/decisions` — 의사결정 이력

매수/매도/보류 결정을 사유와 함께 저장하고, 평일 18:00에 결과 손익을 자동 평가해
"왜 그렇게 결정했는지"를 시간 축으로 학습할 수 있게 합니다.

![의사결정 이력](Docs/screenshots/25-me-decisions.png)

### 🌅 23. `/me/daily-digest` — 일일 다이제스트 (Morning Signal)

매일 08:30 KST에 관심종목 5개의 오늘 catalysts를 5줄로 보내주는 모닝 시그널.
미장 동조 · 오늘 일정 · 어제 잔여 + AI가 고른 주의 1가지를 한 카드에 모읍니다.

![일일 다이제스트](Docs/screenshots/27-me-daily-digest.png)

### 📖 24. `/me/diary` — 투자 다이어리

자유 메모 + AI 회고. Brief에서 클릭한 카드, 의사결정 기록, 가설 진척을
하루 단위로 묶어 회고할 수 있는 페이지(Coming Soon — UI 골격 선공개).

![투자 다이어리](Docs/screenshots/26-me-diary.png)

### 🎯 25. `/me/thesis-report` — 가설 트래커

종목별 thesis(예: "삼성전자, HBM 점유율 회복")를 등록해 두면
관련 기사·공시가 발생할 때마다 가설 점검 리포트로 누적됩니다.

![가설 트래커](Docs/screenshots/28-me-thesis-report.png)

### 🔔 26. `/me/settings` — 알림 설정

채널(Telegram·Email)·발송 시각·카테고리별 ON/OFF·토·일 공휴일 토글까지
F2~F4 모두를 한 페이지에서 통합 설정합니다.

![알림 설정](Docs/screenshots/29-me-settings.png)

---

## 🤖 AI 자율 블로그 + 공유 브리핑

> agent-wallet(Python, `/Users/junyongsub/Snu_gra/agent`)이 10분마다 DART 공시 + 분봉 임팩트를 관찰하고
> 직접 글을 써서 발행합니다. PC가 꺼져있어도 24/7 동작하도록 Supabase에 영구 저장.

### 📰 27. `/blog` — AI 자율 분석 리포트 목록

agent-wallet이 자동 생성한 분석 글의 공개 목록.
사실 → 시장 반응 → 해석 → 정리 4단 구조를 그대로 카드 미리보기에 노출합니다.

![AI 자율 분석 리포트 목록](Docs/screenshots/30-blog-list.png)

### 📑 28. `/blog/[trace_id]` — 블로그 상세

공시·분봉 임팩트 클러스터를 근거로 작성된 4단 분석. 광고 슬롯은 제거하고
"AI 에이전트가 공개 데이터로 자동 생성"한다는 disclosure만 표시합니다.

![블로그 상세](Docs/screenshots/31-blog-detail.png)

### 🔗 29. `/b/[id]` — 공유 받은 브리핑 (Why Moved? 단독 카드)

Brief 인박스 카드를 단독 URL로 공유했을 때 보이는 페이지.
1080×1350 공유 카드 이미지도 함께 다운로드할 수 있도록 노출합니다.

![공유 브리핑](Docs/screenshots/32-b-share-brief.png)

---

## 🛠 어드민 강화 — 클러스터 튜닝 / 자율 에이전트 / DART / 콘텐츠 보관함

### ⚖️ 30. 트렌딩 랭킹 튜닝 (`/dashboard/clusters/ranking`)

`trending_score`의 멤버 수·신규 멤버·조회수·종목 임팩트·신뢰도·시간 감쇠 등
6개 가중치를 슬라이더로 조정하면 오른쪽에서 top-12 클러스터가 실시간으로 재정렬됩니다.

![클러스터 트렌딩 랭킹 튜닝](Docs/screenshots/33-cluster-ranking.png)

### 📊 31. 클러스터링 대시보드 (`/dashboard/clusters/analytics`)

24시간/7일/30일 윈도우로 클러스터 KPI·신규 vs 발행 시계열·상태/멤버 분포를
한 화면에 모은 클러스터 운영 헬스 체크.

![클러스터링 대시보드](Docs/screenshots/34-cluster-analytics.png)

### 📂 32. DART 전자공시 관리 (`/dashboard/dart`)

DART API Key 연결 상태·일일 사용량(/20,000)·자동 발행 임계값을
한 화면에서 모니터링·튜닝합니다. 중요도 80% 이상 공시는 자동 발행 큐로 진입.

![DART 전자공시 관리](Docs/screenshots/36-admin-dart.png)

### 🤖 33. 자율 에이전트 (Agent Wallet, `/dashboard/agent`)

10분마다 공시·분봉 시그널을 관찰해 직접 글을 쓰는 에이전트의 발행 큐·리워드·few-shot 메모리·
Mirror.xyz / X / Telegram 채널 토글까지 한 화면에서 제어합니다 (kill-switch 포함).

![자율 에이전트 Wallet](Docs/screenshots/37-admin-agent.png)

### 🗞 34. 투자 정보 피드 v2 (`/feed`)

"지금 뜨는 이슈" 클러스터 카드 + 카테고리 필터 + 시간 필터(6/12/24h)로 구성된
legacy 사용자 피드. 신규 사용자 수직선(/me)으로 이전 중인 과도기 화면입니다.

![투자 정보 피드 v2](Docs/screenshots/39-admin-feed-public.png)

### 🗂 35. 콘텐츠 리스토리 (`/dashboard/contents/list`)

AI가 만든 트위터 스레드·블로그 포스트·뉴스레터의 상태별(초안/승인됨/반려됨/발행됨) 보관함.
좌측 목록에서 선택하면 우측 패널에서 본문·메타데이터·발행 이력을 볼 수 있습니다.

![콘텐츠 리스토리](Docs/screenshots/40-admin-contents-list.png)

---

## ✨ 주요 기능

### 📥 수집 — 통합 콘텐츠 파이프라인

| 소스 | 주기 | 비고 |
|------|------|------|
| **RSS 뉴스** | 10분 | 19개 신문사 (한국 12 + 해외 7) |
| **텔레그램** | 5분 | Bot API 기반 채널 메시지 |
| **DART 공시** | 10분 | FSS 인증키 기반, 일 20,000건 제한 |
| **Yahoo Finance 주가** | 평일 18:30 | KOSPI(.KS) / KOSDAQ(.KQ) / 미국 종목 |

→ 모든 콘텐츠는 단일 `articles` 테이블에 `content_type`(NEWS/DISCLOSURE/RESEARCH)으로 통합 저장.

### 🤖 AI — 100% 로컬 Ollama (무료, 외부 API 키 불필요)

| 레이어 | 모델 | 용도 |
|--------|------|------|
| **Chat** | `qwen2.5:3b` | 기사 요약·분류·콘텐츠 생성, JSON 모드 |
| **Embedding** | `bge-m3` | 1024차원, 클러스터링·하이브리드 분류 |

- macOS 네이티브 Ollama + Metal GPU 가속 (단건 8~36s)
- 부팅 시 워밍업 + `keep_alive=30m`
- 120s timeout + Fallback (Ollama 다운 시에도 서비스 무중단)

### 🎯 분류 — 하이브리드 카테고리 분류

> 단순 키워드 매칭 → 4단 결정 트리로 정확도 향상.

```
1. 키워드 매칭 (KW)     기존 category_rules 점수
2. 임베딩 코사인 (EMB)   bge-m3 vs 카테고리 anchor
3. 소스 가중치 (SRC)     소스별 카테고리 분포
4. AI 백업 (AI)         낮은 신뢰도일 때만 LLM 호출
```

- 13개 카테고리 (경제·주식·암호화폐·외환·부동산·IT/기술·스타트업·정치·해외·스포츠·연예·사회·기타)
- 카테고리별 anchor 텍스트로 임베딩 유사도 계산
- `category_anchors` + `article_category_scores` 캐시 테이블

### 🧩 클러스터링 — 비슷한 기사 자동 그룹화

- bge-m3 임베딩 기반 **온라인 임계값 클러스터링** (배치 처리 없이 신규 기사를 즉시 클러스터에 흡수)
- 트렌딩 스코어 계산 (시간 감쇠 + 멤버 수 + 평균 중요도)
- 클러스터 단위 자동 발행 규칙 적용

### 📊 종목 차트 × 뉴스 분석 (byul.ai 레퍼런스)

- 캔들 차트 + 거래량 + 뉴스 마커 (lightweight-charts v4)
- 캔들 클릭 → 해당일 종목 관련 뉴스·공시·리서치 표시
- 3개 AI 에이전트(NewsAgent / ChartAgent / PortfolioAgent) 가중 합산 시그널

### 📰 큐레이션 — 자동 + 수동 워크플로우

```
DRAFT → SUMMARIZED → REVIEW_PENDING → IN_REVIEW
              ↓                            ↓
        AUTO_PUBLISHED         PUBLISHED / REJECTED / ON_HOLD → ARCHIVED
```

- **자동 발행**: 소스 신뢰도/중요도/소스 유형/제목 길이 4가지 규칙 (5분 주기)
- **수동 발행**: 어드민 큐레이션 UI에서 검토 후 발행
- 열람 히스토리(`article_view_history`) 추적 + 4가지 정렬 옵션

### ✨ AI 콘텐츠 생성 (트위터·블로그·뉴스레터·리포트)

- **Layer 1 정제**: 선택된 기사 N건 → `refined_context` JSON
- **Layer 2 생성**: refined_context → 포맷별 최종 콘텐츠
- 수동 선택 / 최신 N개 / 클러스터 기반 3가지 소스 모드
- 승인/반려/편집 워크플로우 + Soft Delete

### 📝 프롬프트 템플릿 관리 (배포 없이 편집)

- Redis(30s) → DB → 코드 Fallback 3단계 로딩
- 버전 불변 이력 보존 + 롤백 지원
- 드라이런 (일 20회 제한) + 활성화 시 캐시 자동 무효화

---

## 🏗️ 기술 스택

| 영역 | 기술 |
|------|------|
| **Backend** | Spring Boot 3.4.3 · Kotlin 2.1.20 · Java 21 LTS · Gradle 8.13 |
| **Frontend** | Next.js 16 (App Router) · React 19 · TypeScript 5.8 |
| **Database** | MySQL 8.4 LTS · Redis 7.4 (캐시) · Kafka 3.9 (미래) |
| **AI** | **Ollama** (qwen2.5:3b + bge-m3) — 외부 API 키 불필요 |
| **Charts** | TradingView Lightweight Charts v4 |
| **상태관리** | Zustand 5.0 (클라이언트) · TanStack Query 5.70 (서버) |
| **UI** | Tailwind CSS 4.0 · shadcn/ui · Radix UI |
| **인증** | JWT (Spring Security 6.4) |
| **마이그레이션** | Flyway 10.x (V1 ~ V24) |
| **인프라** | Docker Compose · macOS 네이티브 Ollama (Metal GPU) |

---

## 🏛️ 아키텍처

```
┌──────────────┬──────────────┬──────────────┬──────────────┐
│ 텔레그램 채널 │ RSS 19개      │ DART 공시     │ Yahoo Finance │
└──────┬───────┴──────┬───────┴──────┬───────┴──────┬───────┘
       │              │              │              │
       ▼              ▼              ▼              ▼
┌─────────────────────────────────────────────────────────────┐
│  수집 스케줄러 + 정규화 레이어 (5분/10분/평일18:30)            │
│  - 중복 방지: URL + content_hash (SHA-256) + dart_rcept_no   │
│  - 단일 articles 테이블 (content_type: NEWS/DISCLOSURE/RESEARCH) │
└─────────────────────────┬───────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────────┐
│  AI 파이프라인 (100% 로컬 Ollama)                            │
│  ① 요약       qwen2.5:3b  (콘텐츠 유형별 프롬프트 분기)        │
│  ② 임베딩     bge-m3      (1024d, 클러스터링용)              │
│  ③ 하이브리드 분류 KW + EMB + SRC + AI 백업 4단 결정 트리      │
│  ④ 클러스터링 온라인 임계값 (신규 기사 즉시 흡수)              │
└─────────────────────────┬───────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────────┐
│  자동 발행 + 큐레이션 워크플로우                              │
│  ① 자동 발행 규칙 4종 (소스 신뢰도/중요도/소스/제목)            │
│  ② 클러스터 단위 자동 발행                                    │
│  ③ 수동 큐레이션 UI (검토/발행/반려/보류)                     │
└────────────┬────────────────────────────┬───────────────────┘
             │                            │
             ▼                            ▼
┌────────────────────────┐   ┌────────────────────────────────┐
│ 사용자 피드            │   │ AI 콘텐츠 생성 (Phase 4.5)      │
│ - 트렌딩 클러스터       │   │ Layer 1 정제 → Layer 2 생성     │
│ - 13 카테고리 × 4 유형  │   │ 트위터/블로그/뉴스레터/리포트     │
│ - 4 정렬 옵션          │   │                                │
│ - 종목 차트 분석        │   │                                │
└────────────────────────┘   └────────────────────────────────┘
```

### Clean Architecture 레이어

```
┌─ Presentation ─────  Controllers · Security · CORS · DTO 변환
│
├─ Application ──────  UseCase · Port 인터페이스 · 트랜잭션 경계
│
├─ Domain ───────────  Entity · Repository Port · Domain Service
│                       (외부 의존성 없음: JPA/Spring 미사용)
│
└─ Infrastructure ───  JPA · Ollama · DART · Telegram · Yahoo Finance · JWT
```

---

## 📂 프로젝트 구조

```
snu_eng_study_grade1/
├── backend/                              # Spring Boot 3.4.3 + Kotlin
│   └── src/main/kotlin/com/telenews/
│       ├── domain/                       # 순수 도메인
│       │   ├── article/                  # Article · Category · PublishRule · ViewHistory
│       │   ├── cluster/                  # ArticleCluster · ClusterMember
│       │   ├── classification/           # CategoryAnchor · CategoryScore
│       │   ├── embedding/                # ArticleEmbedding · VectorMath
│       │   ├── agent/                    # AgentSignal · SignalFactor
│       │   └── content/                  # ContentGenerationJob · GeneratedContent
│       ├── application/                  # UseCase + Port
│       │   ├── scraper/                  # RSS · 텔레그램 수집
│       │   ├── feed/                     # 자동 발행 · 열람 기록
│       │   ├── cluster/                  # 클러스터링 · 트렌딩
│       │   ├── classification/           # 하이브리드 분류
│       │   ├── embedding/                # 임베딩 생성
│       │   └── content/                  # 콘텐츠 생성 + 프롬프트 관리
│       ├── infrastructure/               # 어댑터
│       │   ├── ai/ollama/                # Ollama Chat / Refiner / Generator
│       │   ├── ai/embedding/             # Ollama bge-m3
│       │   ├── dart/                     # DART OpenAPI
│       │   ├── stock/                    # Yahoo Finance
│       │   └── scheduler/                # 통합 스케줄러
│       └── presentation/rest/            # REST API
│           ├── admin/                    # 관리자 API (Feed · Cluster · Anchor · Prompts)
│           ├── article/                  # 공개 기사 API
│           ├── cluster/                  # 공개 트렌딩 클러스터 API
│           └── stock/                    # 종목 차트 분석 API
│
├── frontend/                             # Next.js 16 + React 19
│   └── src/
│       ├── app/                          # App Router
│       │   ├── (public)/                 # 메인 피드 · Why Moved? 랜딩
│       │   ├── me/                       # Stage 4 사용자 수직선 (Brief·Watchlist·Portfolio·Decisions·Diary·Digest·Thesis·Settings)
│       │   ├── blog/                     # AI 자율 분석 리포트 (agent-wallet 발행)
│       │   ├── b/[id]/                   # 공유 받은 브리핑 (Why Moved 단독 카드)
│       │   ├── onboarding/               # 관심종목 5종목 등록 위저드
│       │   └── (admin)/                  # 어드민 (dashboard·analysis·feed·articles·stocks)
│       ├── features/                     # Feature-Sliced
│       │   ├── articles/                 # 카드 · 상세 · 정렬
│       │   ├── clusters/                 # 트렌딩 + 큐레이션 + analytics
│       │   ├── classification/           # 카테고리 anchor
│       │   ├── content/                  # 콘텐츠 만들기 위저드 + 보관함
│       │   ├── stocks/                   # 차트 분석 + 분봉 임팩트
│       │   ├── watchlist/                # /me/watchlist
│       │   ├── why-moved/                # Brief 인박스 + 공유 카드
│       │   └── blog/                     # AI 자율 블로그 카드 + 상세
│       └── entities/                     # 도메인 타입
│
├── agent/                                # agent-wallet (Python, FastAPI :8089)
│   └── src/                              # 10분 tick — DART/분봉 임팩트 관측 → Mirror.xyz/X/Telegram 발행
│
├── Docs/
│   ├── prd/                              # PRD 문서 (15개+)
│   ├── screenshots/                      # README 캡처 (35장)
│   └── ppt/                              # IR · 사업계획 자료
│
├── eval/                                 # 회귀 검증 케이스
└── docker-compose.yml                    # 로컬 인프라 (MySQL · Redis · Kafka · Ollama)
```

---

## 🚀 시작하기

### 사전 요구사항

- Java 21 LTS
- Node.js 20+
- Docker Desktop
- **macOS 네이티브 Ollama** (Metal GPU 가속)

### 1. Ollama 설치 (Free AI)

```bash
brew install ollama
brew services start ollama
ollama pull qwen2.5:3b bge-m3
```

### 2. 인프라 실행 (MySQL · Redis · Kafka)

```bash
docker-compose up -d
```

### 3. 백엔드 실행

```bash
cd backend
./gradlew bootRun --args='--spring.profiles.active=local'
```

→ 백엔드: `http://localhost:8080` · Swagger UI: `/swagger-ui/index.html`

### 4. 프론트엔드 실행

```bash
cd frontend
npm install
npm run dev
```

→ 프론트엔드: `http://localhost:3000`

### 5. 어드민 로그인

- 로컬 개발용 계정은 `.env.example`의 `ADMIN_USERNAME` / `ADMIN_PASSWORD` 변수를 참고해 `.env`에 직접 설정하세요.

---

## 📋 Phase 진행 현황

| Phase | 상태 | 핵심 기능 |
|-------|:----:|----------|
| 1 ~ 2.5 | ✅ | 텔레그램·RSS 수집, AI 요약, 큐레이션 워크플로우 |
| 2.6 ~ 2.9 | ✅ | 비동기 RSS, 분류 규칙, 통합 콘텐츠 모델 설계 |
| 3 | ✅ | DART 공시 수집 + content_type 통합 |
| 3.5 | ✅ | 종목 차트 × 뉴스 분석 (Yahoo Finance + lightweight-charts) |
| 4 | 🔧 | 에이전트 시그널 (NewsAgent + ChartAgent + PortfolioAgent) |
| 4.5 | ✅ | AI 콘텐츠 생성 (트위터·블로그) — 2-Layer 파이프라인 |
| 4.6 | ✅ | 프롬프트 템플릿 관리 (배포 없이 편집) |
| **4.7** | ✅ | **뉴스피드 자동 발행 + 열람 히스토리** |
| **4.8** | ✅ | **뉴스 클러스터링 + 트렌딩 큐레이션** |
| **4.9** | ✅ | **하이브리드 카테고리 분류 (AI Anchor)** |
| **4.10** | ✅ | **Ollama 단독 전환 (qwen2.5:3b + bge-m3)** |
| **4.11** | ✅ | **클러스터 트렌딩 랭킹 튜닝 + 클러스터링 대시보드** |
| **4.12** | ✅ | **agent-wallet 자율 블로그 + Supabase 영구 저장 (PC off 24/7)** |
| **4.13** | ✅ | **공유 브리핑 `/b/[id]` + Why Moved 카드** |
| **4.14** | 🔧 | **사용자 수직선 `/me/*` — Brief 인박스 · Watchlist · Portfolio · Decisions** |
| 5 | 📋 | 증권사 리서치 + 시장 수급 + 의사결정 기록 |
| 6 | 📋 | Kafka · Redis 캐시 + CI/CD + AWS 배포 |

---

## 🧪 회귀 검증

- [`eval/free-ai-ollama-cases.md`](eval/free-ai-ollama-cases.md) — Ollama 전환 회귀 케이스 40개
- [`eval/article-classification-rules-cases.md`](eval/article-classification-rules-cases.md) — 분류 규칙 케이스 50개
- [`eval/async-rss-collection-cases.md`](eval/async-rss-collection-cases.md) — 비동기 RSS 수집 케이스

---

## 📄 문서

- [PRD 인덱스](Docs/prd/) — 15개 PRD 문서
- [`agents.md`](agents.md) — AI 행동 규칙 + 폴더별 상세 인덱스
- [`.cursor/rules/`](.cursor/rules/) — 기술 규칙(backend·frontend·db·ai-output·workflow)

---

## 📄 라이선스

이 프로젝트는 학습 목적으로 제작되었습니다.
