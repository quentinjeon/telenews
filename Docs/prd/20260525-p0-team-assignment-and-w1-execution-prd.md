# 📋 PRD: P0 팀 분담 + W1 실행 계획

**버전**: v1.0
**작성일**: 2026-05-25
**작성자**: Product (team agent mode)
**상태**: 실행 중 (W1 D1)
**선행 PRD**:
- [`20260525-mockup-inventory-and-roadmap.md`](./20260525-mockup-inventory-and-roadmap.md) — 우선순위 프레임워크
- [`20260525-why-moved-wedge-v2-prd.md`](./20260525-why-moved-wedge-v2-prd.md) — Trigger T1~T5
- [`20260525-wow-moments-integration-prd.md`](./20260525-wow-moments-integration-prd.md) — F1~F4 + gap analysis
- [`20260526-f1-f2-blog-agent-integration-prd.md`](./20260526-f1-f2-blog-agent-integration-prd.md) — F1+F2 UI + blog agent loop

---

## 한 줄 요약

> **나(team agent)는 P0 백엔드 5종 (Trigger/Attribution/Brief/Telegram/Repo) + 프론트 데이터 연결을 잡고, 병렬 개발자는 F1/F2/F3/F4 UI 확장과 그 백엔드 도메인 (peer groups, theses, diary) 을 잡는다. 충돌은 BriefMessage variant 와 운영자 검수 큐 2곳뿐 — §3 의 규칙으로 막는다.**

---

## 1. 분담 결정

### 1.1 나 (이번 PR 시리즈)

**테마**: "Brief 한 통이 실제로 도착하게 하는 모든 것"

| 영역 | 산출물 |
|---|---|
| **B0.1~B0.4** Flyway V41/V42/V46 마이그레이션 | `db/migration/*.sql` |
| **B0.3** Telegram OutboundAdapter `sendMessage()` | 기존 `TelegramBotAdapter.kt` 확장 |
| **B0.4** `user_telegram_links` 도메인 + deep link API | `domain/user/UserTelegramLink.kt` + `presentation/rest/user/UserTelegramLinkController.kt` |
| **B0.5~B0.10** Trigger T1+T3 + AttributionEngine + 1분 cron | `application/trigger/*` |
| **B0.11~B0.15** Brief Generator (LLM + 안전필터) + BriefRepository | `application/briefing/*` |
| **B0.16~B0.20** Dispatcher + 검수 큐 확장 + `GET /api/v1/briefings` + `GET /api/v1/stats/today` | 위 + admin UI 확장 |
| **F0.1~F0.6** 프론트 데이터 연결 (Brief api, 인박스, /b/[id], 카운터, Telegram deep link, stocksApi) | `features/briefings/*`, 기존 페이지 수정 |

### 1.2 병렬 개발자

**테마**: "Brief 위에 4가지 wow 변형을 얹는 모든 것"

| 영역 | 산출물 (이미 시작됨) |
|---|---|
| **F1 Silent Move UI** (이미 진행 중 — BriefMessage `silentTail` prop 추가됨 ✅) | `BriefMessage.tsx`, `SilentMoveCompareCard.tsx` |
| **F2 Morning Signal UI** | `MorningSignalCard.tsx`, `BriefMessage variant='morning'` |
| **F3 Thesis Tracker UI + 도메인** | `ThesisInputCard`, `ThesisDeltaChip`, `user_theses` 테이블 |
| **F4 Diary UI + 도메인** | `DailyDiaryCard`, `WeeklyRecapCard`, `YearlyWrapped`, `portfolio_daily_snapshots` |
| **Blog + agent loop** (`20260526` PRD) | `/blog` 공개 승격 + agent loop |

### 1.3 함께 (협업 영역)

| 영역 | 분담 |
|---|---|
| **운영자 검수 큐** | 나: `briefing_type` 필터 + Approve/Reject. 병렬: `wow-type` (silent/morning/diary) 필터 추가 — 같은 페이지에 columns 만 추가 |
| **BriefMessage 확장** | 나: `channel` + `silentTail`(이미 병렬 dev 가 추가) 유지. 병렬: `variant='morning'|'diary-*'` 추가는 별도 prop. **`channel` 과 `variant` 는 직교 (orthogonal)** — 충돌 없음 |
| **Email 인프라** (M2~) | 병렬 dev 의 Postmark 어댑터를 내 BriefDispatcher 가 호출만 함 |

---

## 2. 충돌 회피 규칙

### R1. `BriefMessage` prop 직교성

```ts
interface BriefMessageProps {
  data: BriefData;
  channel?: 'plain' | 'tg' | 'web';        // 나
  variant?: 'why-moved' | 'morning' | 'diary-daily' | 'diary-weekly' | 'wrapped';  // 병렬 (default 'why-moved')
  silentTail?: SilentTailNote;             // 병렬 (이미 추가됨)
  thesisImpact?: ThesisImpactSummary;       // 병렬 (F3)
  compact?: boolean;
  scale?: number;
}
```

- 새 prop 추가는 **항상 optional**. 기존 호출처가 깨지지 않게.
- prop 이름은 **별도 namespace** — `channel` (전송 매체) vs `variant` (콘텐츠 종류). 의미가 다름.

### R2. 운영자 검수 큐 columns

`(admin)/dashboard/curation` 페이지에 `briefing_type` enum 으로 필터링.

```sql
-- V46 (나 작업) — daily_briefings.briefing_type 컬럼 추가
ALTER TABLE daily_briefings ADD COLUMN briefing_type VARCHAR(30) NOT NULL DEFAULT 'WHY_MOVED'
  COMMENT 'WHY_MOVED | SILENT_MOVE | MORNING_SIGNAL | WEEKLY_THESIS | DAILY_DIARY | WEEKLY_RECAP | YEARLY_WRAPPED';
```

병렬 dev 는 신규 enum 값을 추가해도 무방 (코드 변경 없이 동작).

### R3. Telegram chat_id 단일 소스

`user_telegram_links` 테이블 한 곳에서만 관리. F2/F4 dispatch 시 같은 테이블 조회.

### R4. 운영자 검수 SLA

- WHY_MOVED · SILENT_MOVE · MORNING_SIGNAL : 100% 검수 (Stage 1까지)
- WEEKLY_THESIS · DAILY_DIARY · WEEKLY_RECAP · YEARLY_WRAPPED : 검수 생략 (개인 데이터, 안전 필터만 통과)

---

## 3. W1 (내) 일별 계획

### D1 (오늘) — Flyway 마이그레이션 3종 + 패키지 스캐폴드

| Task | 파일 | Acceptance |
|---|---|---|
| **V41** `stock_peer_groups` 테이블 | `db/migration/V41__add_stock_peer_groups.sql` | `flyway migrate` 통과, 인덱스 작성 |
| **V42** `user_telegram_links` 테이블 + `users.telegram_chat_id` 컬럼 인덱스 | `V42__add_user_telegram_links.sql` | 토큰 발급/매칭 가능한 스키마 |
| **V46** `daily_briefings` 확장 (briefing_type, delivery_status, sent_via, sent_at, source_brief, share_token) | `V46__extend_daily_briefings_for_wow.sql` | 기존 row default migrate, 충돌 ❌ |
| 패키지 디렉터리 생성 | `application/trigger/`, `application/briefing/`, `domain/briefing/` | 빈 폴더만 만들기 (다음 D 에서 코드) |

### D2 — TelegramOutboundAdapter

| Task | 파일 |
|---|---|
| `TelegramOutboundPort` 도메인 인터페이스 | `domain/notification/TelegramOutboundPort.kt` |
| `TelegramBotAdapter.sendMessage(chatId, text, parseMode, inlineKeyboard?)` 구현 | `infrastructure/telegram/TelegramBotAdapter.kt` 에 추가 |
| Integration test — `@SpringBootTest` 로 실제 telegram 발송 (`TELEGRAM_TEST_CHAT_ID` env) | `test/.../TelegramOutboundAdapterIT.kt` |

### D3 — user_telegram_links 도메인 + REST API

| Task | 파일 |
|---|---|
| `UserTelegramLink` 도메인 | `domain/user/UserTelegramLink.kt` |
| `UserTelegramLinkEntity` + `JpaRepository` | `infrastructure/persistence/user/UserTelegramLinkEntity.kt` |
| `LinkTelegramUseCase` (token 발급) + `ResolveTelegramTokenUseCase` (bot /start 매칭) | `application/user/usecase/telegram/*.kt` |
| `POST /api/v1/users/me/telegram/link` → `{ deepLink, token }` | `presentation/rest/user/UserTelegramLinkController.kt` |
| Bot `/start {token}` 핸들러 — 매칭 후 환영 메시지 발송 | `application/telegram/HandleBotStartCommandUseCase.kt` + scheduler 에 inbound poll 추가 (또는 기존 scrape 흐름 reuse) |

### D4 — Trigger T1+T3 Detector

| Task | 파일 |
|---|---|
| `Trigger`, `TriggerType`, `TriggerEvaluationResult` 도메인 | `domain/trigger/*.kt` |
| `PriceMoveDetector` (T1 — 15분 윈도우, σ 기반) | `application/trigger/PriceMoveDetector.kt` |
| `DartDisclosureDetector` (T3 — P0 화이트리스트 15종) | `application/trigger/DartDisclosureDetector.kt` |
| Scheduler: `0 */1 * * * 9-15` 장중 1분 cron `EvaluateTriggersUseCase` | `infrastructure/scheduler/TriggerScheduler.kt` |

### D5 — AttributionEngine + BriefDraft

| Task | 파일 |
|---|---|
| `AttributionEngine.attribute(trigger, now)` (DART/RSS/sector 가중치 ranking) | `application/trigger/attribution/AttributionEngine.kt` |
| `BriefDraft` (intermediate before LLM) | `domain/briefing/BriefDraft.kt` |
| End-to-end test: T1 발동 → 후보 3종 수집 → BriefDraft 반환 | `test/.../TriggerAttributionE2ETest.kt` |

### D6 — 실제 사용자 1명에게 Brief 도착 (수동 검수 우회)

| Task | 파일 |
|---|---|
| `GenerateBriefUseCase` MVP — Ollama qwen2.5:3b 호출, 안전 필터, 검수 큐 저장 | `application/briefing/GenerateBriefUseCase.kt` |
| `BriefService.save() + findRecent()` | `application/briefing/BriefService.kt` |
| `DispatchBriefUseCase` — Telegram 발송 + 상태 업데이트 | `application/briefing/DispatchBriefUseCase.kt` |
| 수동 trigger → 운영자 (PO) 검수 → 발송 → Telegram 인박스 도착 검증 | end-to-end manual |

### D7 — 프론트 데이터 연결 + 회고

| Task | 파일 |
|---|---|
| **F0.1** `briefingApi.ts` + `useBriefings()` 훅 | `features/briefings/api/briefingApi.ts` + `hooks/useBriefings.ts` |
| **F0.2** `/me` 인박스 SAMPLE_BRIEFS → 실제 brief | `app/me/page.tsx` |
| **F0.3** `/b/[id]` DB lookup | `app/b/[id]/page.tsx` |
| **F0.4** Onboarding Step 2 stocksApi 연결 (기존 backend) | `OnboardingFlow.tsx` |
| **F0.5** Telegram bot deep link UI | `OnboardingFlow.tsx` Step 1 |
| W1 회고 + 다음 주 D8~ 계획 | 이 PRD 업데이트 |

---

## 4. D1 마이그레이션 명세 (이번 PR 의 첫 commit)

### 4.1 V41 — `stock_peer_groups`

```sql
-- V41: Stock peer groups for F1 Silent Move detection.
-- peer_type: 'SECTOR' (KRX 업종) | 'ETF' (섹터 ETF) | 'US_PEER' (미장) | 'MANUAL'
-- weight: 1.0 (강한 peer) / 0.5 (ETF) / 0.3 (미장)
CREATE TABLE stock_peer_groups (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    stock_code        VARCHAR(20)  NOT NULL,
    peer_stock_code   VARCHAR(20)  NOT NULL,
    peer_type         VARCHAR(20)  NOT NULL,
    weight            DOUBLE       NOT NULL DEFAULT 1.0,
    created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_peer_pair (stock_code, peer_stock_code),
    INDEX idx_peer_stock (stock_code),
    INDEX idx_peer_type  (peer_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 4.2 V42 — `user_telegram_links`

```sql
-- V42: Per-user Telegram bot link. Generated on demand (token), claimed when
-- the user clicks the deep link and Telegram bot receives /start {token}.
CREATE TABLE user_telegram_links (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id             BIGINT       NOT NULL,
    link_token          VARCHAR(64)  NOT NULL UNIQUE COMMENT 'Random URL-safe token (32 bytes b64)',
    telegram_chat_id    BIGINT       NULL          COMMENT 'NULL until user starts the bot',
    telegram_username   VARCHAR(64)  NULL          COMMENT 'From bot update',
    linked_at           DATETIME     NULL          COMMENT 'NULL until /start received',
    expires_at          DATETIME     NOT NULL      COMMENT '15 min unless linked',
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_tg_link_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_user_active (user_id, linked_at),
    INDEX idx_chat_id (telegram_chat_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 4.3 V46 — `daily_briefings` 확장 (wow-types + delivery state)

```sql
-- V46: Extend daily_briefings to carry every wow-type (WHY_MOVED, SILENT_MOVE,
-- MORNING_SIGNAL, WEEKLY_THESIS, DAILY_DIARY, WEEKLY_RECAP, YEARLY_WRAPPED)
-- and to track Telegram / Email delivery state for the operator review queue.
ALTER TABLE daily_briefings
  ADD COLUMN briefing_type     VARCHAR(30)  NOT NULL DEFAULT 'WHY_MOVED'
        COMMENT 'WHY_MOVED | SILENT_MOVE | MORNING_SIGNAL | WEEKLY_THESIS | DAILY_DIARY | WEEKLY_RECAP | YEARLY_WRAPPED',
  ADD COLUMN delivery_status   VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
        COMMENT 'DRAFT | REVIEW_PENDING | APPROVED | REJECTED | SENT | FAILED',
  ADD COLUMN sent_via          JSON         NULL
        COMMENT 'array of channels actually delivered: ["telegram","email"]',
  ADD COLUMN sent_at           DATETIME     NULL,
  ADD COLUMN source_trigger    JSON         NULL
        COMMENT 'detected trigger payload {type:T1, ticker, window, etc.}',
  ADD COLUMN share_token       VARCHAR(40)  NULL  UNIQUE
        COMMENT 'opaque token for /b/{token} public landing',
  ADD COLUMN updated_at        DATETIME     NULL ON UPDATE CURRENT_TIMESTAMP,
  ADD INDEX idx_briefing_type_status (briefing_type, delivery_status, created_at DESC),
  ADD INDEX idx_share_token (share_token);
```

기존 V17 의 `briefing_date` UNIQUE 제약(`uk_user_briefing_date`) 은 다중 brief 발송을 허용해야 하므로 **유지하되 `briefing_type` 까지 포함하도록 교체**:

```sql
ALTER TABLE daily_briefings
  DROP INDEX uk_user_briefing_date,
  ADD UNIQUE KEY uk_user_date_type (user_id, briefing_date, briefing_type, IFNULL(source_trigger->>'$.id', ''));
```

(MySQL 8 functional UNIQUE — `briefing_date` 가 같아도 다른 type/trigger 면 OK)

---

## 5. 의존성 그래프

```
┌────────────────────────┐
│  V41/V42/V46 Flyway    │  (D1)
└──────────┬─────────────┘
           │
   ┌───────┼───────┬──────────────┐
   ▼       ▼       ▼              ▼
┌──────┐ ┌──────┐ ┌──────────┐  ┌────────────┐
│ Tel- │ │ Trig │ │  Brief   │  │ user_telegram│
│ adap │ │ T1+T3│ │  domain  │  │  _links    │
│ (D2) │ │ (D4) │ │  (D5~6)  │  │  (D3)      │
└──┬───┘ └──┬───┘ └────┬─────┘  └────┬────────┘
   │        │          │              │
   └────────┴──────────┴──────────────┘
                 │
                 ▼
        ┌─────────────────────┐
        │ Dispatch (D6) +     │
        │ /me 인박스 연결(D7) │
        └─────────────────────┘
```

---

## 6. 병렬 개발자가 막힐 가능성 / 미리 풀어두는 것

| 잠재 막힘 | 내가 미리 깔아두는 것 | 언제 |
|---|---|---|
| `BriefMessage variant='morning'` 추가 시 prop 충돌 | `silentTail` 호환성 확보 + variant 자리 documented | 이미 OK (`silentTail` 추가됨) |
| F1/F2/F3/F4 발송 시 Telegram chat_id 어디서? | `user_telegram_links` 테이블 (V42) | D1 |
| Brief 저장 시 type 컬럼 어디서? | `daily_briefings.briefing_type` (V46) | D1 |
| Peer group lookup 필요 | `stock_peer_groups` 테이블 (V41) | D1 |
| 운영자 검수 큐에서 자기 wow-type 필터링 | 같은 페이지에 `briefing_type` enum 필터 | D6 |

---

## 7. 의도적으로 안 하는 것 (이번 W1)

- Email 인프라 (M2 병렬 dev 영역)
- Peer group 시드 데이터 (M3)
- ThesisScorer LLM 프롬프트 (M5)
- Diary cards / `/api/og/*` (M6)
- T2/T4 trigger (M3)
- T5 Decoupling (M3 — Silent Move 기반)
- `?next=` deep-link 복귀

---

## 8. Open Questions (W1 진행 중 해결)

| Q | When |
|---|---|
| Q1 | `share_token` 생성 알고리즘 — `nanoid` vs `secrets.token_urlsafe(20)`? | D3 |
| Q2 | Bot polling vs Webhook? — 현재 polling. webhook 으로 옮길지는 prod 시점. | D2 |
| Q3 | LLM 호출 timeout — Ollama 로컬 평균 2~5s. 사용자 요청 흐름 안에 동기 호출 ❌, 배치만 | D5 |
| Q4 | Yahoo Finance rate limit 측정 — 200종목 × 1분 cron 가능한가? | D4 |
| Q5 | bot 환영 메시지 카피 | D3 |

---

## 9. W1 종료 시 검증

- [ ] V41/V42/V46 마이그레이션 적용, 기존 코드 회귀 ❌
- [ ] PO 본인 Telegram 으로 bot 환영 메시지 도착
- [ ] 임의 (ticker, trigger) 입력 → AttributionEngine 결과 로그
- [ ] LLM 5줄 brief 생성, 안전 필터 통과
- [ ] 운영자 검수 후 PO Telegram 으로 brief 도착
- [ ] `/me` 인박스에 같은 brief 표시
- [ ] 프론트 빌드 clean, lint clean

---

## 10. 변경 이력

| 버전 | 일자 | 내용 |
|---|---|---|
| v1.0 | 2026-05-25 | 최초 작성 — P0 분담 결정, W1 D1~D7 일별 계획, V41/V42/V46 마이그레이션 명세, 병렬 dev 충돌 회피 4 규칙 |
