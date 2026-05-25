# 📋 PRD: 역할(Roles)과 테넌시(Tenancy) 정리

**버전**: v1.0
**작성일**: 2026-05-25
**작성자**: Product
**상태**: 구현 (Implementation)
**관련 PRD**:
- [`20260525-why-moved-wedge-v2-prd.md`](./20260525-why-moved-wedge-v2-prd.md) — wedge 정의
- [`20260525-wow-moments-integration-prd.md`](./20260525-wow-moments-integration-prd.md) — F1~F4
- [`20260525-disclosure-briefing-wedge-prd.md`](./20260525-disclosure-briefing-wedge-prd.md) — 저작권 safe-by-design
- `CLAUDE.md` — 비공개 데모 정책 (Vercel Authentication)

---

## 한 줄 요약

> **USER가 가입해도 ADMIN 화면을 못 보고, ADMIN은 자기 `/me` 인박스에 들어갈 수 있는 명확한 두 갈래 IA를 만들고, PRO_USER · B2B ORG 확장의 토대를 깐다.**

---

## 1. Why Now — 지금 정리해야 하는 이유

### 1.1 현재 상태의 누출
- `(admin)` 라우트 그룹은 JWT 인증만 검사한다. **role 검사 ❌**
- USER 로 가입한 사람이 `/dashboard` URL을 알면 그대로 들어가진다 (운영 도구 노출)
- USER 에게 "지금 보는 화면이 내 것인지 운영자 것인지" 시각 신호가 없다
- 가입 직후 사용자에게 `/me` 첫 화면이 무엇을 보여줄지 정의 부재

### 1.2 지금이 적절한 시점인 이유
- 회원가입 → 온보딩 → `/me` 흐름이 막 연결됐다 (직전 작업)
- F2~F4 백엔드가 붙기 전에 권한 경계를 정리해야 운영 도구와 사용자 화면이 섞이지 않는다
- 추후 PRO_USER (M6 결제) 와 B2B ORG (Stage 4+) 도입을 위한 토대 필요

### 1.3 비공개 데모 정책 (CLAUDE.md) 과의 관계
- 1차 방어선: Vercel Authentication — 사이트 전체가 인증 walls
- 2차 방어선: 백엔드 JWT — `/api/v1/users/me/*` 가 user_id 강제
- 3차 방어선: 프론트엔드 UI gate — **이 PRD의 범위**
- 프론트 gate 는 보조 방어선일 뿐, 진짜 강제는 백엔드 책임

---

## 2. 결정 사항 한눈에 (PO opinion)

| 결정 | 내용 | 이유 |
|---|---|---|
| Role 종류 | **ADMIN / USER / Anonymous** (3종) | 최소한의 분기. PRO/ORG는 미래 |
| 역할 결정 | JWT claim `role` (백엔드 발급) | 기존 인프라 그대로 |
| 데이터 격리 | 백엔드가 `/api/v1/users/me/*`를 JWT user_id 로 강제 | 이미 동작 중 |
| 프론트 gate 방식 | **친절한 redirect + toast** (403 dead-end ❌) | UX |
| `/preview/wow-moments` | **ADMIN 전용** | 로드맵 + Open Questions 포함, 전략 문서 |
| `/preview` (Brief 4×3) | 누구나 | 마케팅 데모 |
| ADMIN 의 `/me/*` 접근 | **허용** | 운영자도 개인 활동 가능해야 |
| `/login` `/register` 이미 로그인됨 | role 별 home으로 자동 이동 | 이미 일부 구현 |
| 401 처리 | `/login?next=<경로>` 로 redirect + toast | next param은 Phase 2 |

---

## 3. Role 모델

### 3.1 현재 (3종)

| Role | JWT claim | 기본 home | 데이터 범위 | UI 진입점 |
|---|---|---|---|---|
| **ADMIN** | `role=ADMIN` | `/dashboard` | 시스템 전체 (모든 사용자·콘텐츠·운영 도구) | `/dashboard`, `/me/*`, Marketing |
| **USER** | `role=USER` | `/me` | 본인 데이터만 | `/me/*`, `/onboarding`, Marketing |
| **Anonymous** | (토큰 없음) | `/` | 공개 데이터만 | Marketing, `/b/[id]` |

### 3.2 미래 확장 (Stage 4+)

| Role | 도입 시점 | 추가 권한 / 제약 |
|---|---|---|
| `PRO_USER` | M6 결제 시작 | 관심종목 20개, F3 thesis, F4 Wrapped, 우선 검수 |
| `OPERATOR` | M3+ | 검수 큐만 처리, 시스템 설정 ❌ (ADMIN 권한 세분화) |
| `ORG_OWNER` | Stage 4+ B2B | 자기 ORG 의 user·콘텐츠·결제 관리 |
| `ORG_MEMBER` | Stage 4+ B2B | 자기 ORG 안 USER 와 동일 |

본 PRD는 **현재 3종만** 다룬다. 확장 hook 만 깔아둔다.

---

## 4. Tenancy 모델

### 4.1 현재 — 단일 테넌트, per-user 격리

- 모든 사용자가 **하나의 OpenClaw 인스턴스**를 공유
- 데이터 격리는 **JWT user_id 기준 백엔드 강제** (`/api/v1/users/me/*` 가 자동 적용)
- 프론트 UI 는 시각적 격리만 — 악의적 사용자 차단은 백엔드 책임
- 백엔드는 `userId NOT IN session` 인 row 를 절대 반환하지 않아야 한다 (검증 필요 — §11 Open Q)

### 4.2 미래 — Multi-tenant (Organization)

증권사·리서치팀이 채택할 때:

- 각 ORG 가 별도 namespace (예: `kiwoom.openclaw.app`, `mirae.openclaw.app` 또는 path `/org/{slug}/...`)
- USER 는 N 개 ORG 에 소속 가능 (membership 테이블)
- 결제·과금은 ORG 단위
- 프론트 라우트: `/org/{slug}/dashboard`, `/org/{slug}/me/*`

본 PRD는 multi-tenant 를 다루지 않는다. 다만 **현재 코드가 미래 분리를 막지 않도록** 한다 (URL slug 미사용, ORG 컬럼 미사용).

---

## 5. 라우트 × 역할 매트릭스

| Route | Anonymous | USER | ADMIN | 비고 |
|---|---|---|---|---|
| `/` Why Moved Landing | ✅ | ✅ | ✅ | 모두 동일 hero |
| `/preview` Brief 4×3 | ✅ | ✅ | ✅ | 마케팅 데모 |
| **`/preview/wow-moments` PO doc** | **→ `/preview` + toast** | **→ `/preview` + toast** | **✅** | 전략 문서 |
| `/onboarding` | → `/register` | ✅ | ✅ | gate 이미 존재 |
| `/b/[id]` 공유 브리프 | ✅ | ✅ | ✅ | 공개 |
| `/login` | ✅ | → `/me` | → `/dashboard` | 로그인됨 |
| `/register` | ✅ | → `/onboarding` | → `/dashboard` | 가입됨 |
| `/me` Brief 인박스 | → `/login` | ✅ | ✅ | 본인 데이터 |
| `/me/watchlist` 관심종목 | → `/login` | ✅ | ✅ | |
| `/me/daily-digest` (F2) | → `/login` | ✅ (Coming soon) | ✅ | |
| `/me/thesis-report` (F3) | → `/login` | ✅ (Coming soon) | ✅ | |
| `/me/diary` (F4) | → `/login` | ✅ (Coming soon) | ✅ | |
| `/me/settings` | → `/login` | ✅ (Coming soon) | ✅ | |
| `/me/portfolio`, `/me/decisions` | → `/login` | ✅ | ✅ | placeholder |
| **`/dashboard`** | → `/login` | **→ `/me` + toast** | ✅ | 운영 도구 |
| **`/dashboard/*`** | → `/login` | **→ `/me` + toast** | ✅ | |
| **`/feed`** (legacy 뉴스 피드) | → `/login` | **→ `/me` + toast** | ✅ | (admin) 그룹 |
| **`/articles/[id]`** (legacy) | → `/login` | **→ `/me` + toast** | ✅ | |
| **`/analysis`** (legacy) | → `/login` | **→ `/me` + toast** | ✅ | |
| **`/stocks`, `/stocks/[code]`** (legacy) | → `/login` | **→ `/me` + toast** | ✅ | |
| **`/blog`, `/blog/[trace_id]`** (legacy) | → `/login` | **→ `/me` + toast** | ✅ | |
| `/api/v1/*` (백엔드 프록시) | 401 | 본인 데이터만 | 전체 | 백엔드 강제 |
| `/api/agent/*` | 401 | (TBD) | ✅ | 추후 정의 |

표기 규칙:
- `✅` = 허용
- `→ X` = X 로 리다이렉트 (gate 통과 후 다시 시도하라는 의도)
- `→ X + toast` = redirect + 안내 토스트
- **굵게** = 본 PRD 에서 신규/변경되는 행

---

## 6. UI per Role

### 6.1 Anonymous (비로그인)

- Header: **PublicHeader 미렌더** (Marketing 경로는 LandingHero 가 자체 헤더 보유)
- CTA: "관심종목 5개 등록하고 시작하기" → `/onboarding` (→ `/register`)
- 부가: "먼저 샘플 메시지 보기" → `/preview`

### 6.2 USER (로그인됨, role=USER)

- **PublicHeader**: 로고 + `내 Brief` + `관심종목` + `시작하기` (현재 그대로)
- `/me/*` 사이드바: Live (내 Brief, 관심종목) + Soon (다이제스트, 가설, 다이어리, 설정) + 기타 (포트폴리오, 의사결정) — 이미 구현
- **"관리자 패널" 링크 ❌**
- 잘못된 진입 시: 정중한 toast + `/me` 로 redirect

### 6.3 ADMIN (로그인됨, role=ADMIN)

- **PublicHeader (Marketing/me 진입 시)**: 로고 + `내 Brief` + `관심종목` + **`🛠 관리자 패널`** + `시작하기` ← **신규**
- `/dashboard/*` 진입 시: AdminLayout (admin sidebar) — 이미 구현
- AdminLayout 하단의 "사용자 사이트로 이동" 버튼은 그대로
- ADMIN 도 본인 `/me/*` 정상 사용 가능

---

## 7. 가입 후 첫 화면 (USER)

### 7.1 정상 흐름

```
/  Landing
   │ "관심종목 5개 등록하고 시작하기" 클릭
   ▼
/onboarding
   │ gate: not authenticated → /register
   ▼
/register
   │ POST /api/v1/auth/register → setAuth → toast → /onboarding
   ▼
/onboarding  (이제 로그인 상태)
   │ Step 1: 채널, Step 2: 관심종목 ≥1, Step 3: 임계값
   │ "시작하기" → watchlistApi.add × N → /me
   ▼
/me  ★ first-time landing
```

### 7.2 `/me` 첫 진입 — Empty state

watchlist 가 비어 있을 때 (= 가입은 했지만 onboarding step 2 를 스킵):

```
┌──────────────────────────────────────────────┐
│ Inbox  내 Brief                              │
│                                              │
│ ┌──────────────────────────────────────┐    │
│ │  📡 관심종목이 아직 0개입니다.        │    │
│ │  관심종목을 등록하면 트리거 발생 시   │    │
│ │  Brief 가 자동으로 도착합니다.        │    │
│ │                                       │    │
│ │  [관심종목 5개 등록하기 →]            │    │
│ └──────────────────────────────────────┘    │
│                                              │
│ ─ 이런 메시지가 옵니다 (샘플) ─               │
│ [Brief 샘플 카드 × 4]                        │
└──────────────────────────────────────────────┘
```

watchlist 가 있으면 (정상 상태):

```
┌──────────────────────────────────────────────┐
│ Inbox  내 Brief                              │
│ 관심종목 3개 · [관심종목 관리]                 │
│                                              │
│ [Brief 샘플 카드 × 4 — 실제 발송 후 교체]      │
└──────────────────────────────────────────────┘
```

---

## 8. Error / Gate 정책

### 8.1 패턴 — 3종

| 시나리오 | 동작 |
|---|---|
| **401**: Anonymous → 인증 필요 route | `router.replace('/login')` + toast "로그인이 필요합니다" |
| **403**: USER → ADMIN-only route | `router.replace('/me')` + toast "관리자 전용 화면입니다" |
| **이미 로그인**: 로그인 시도 | role 별 home 으로 자동 이동 (현재 일부 구현) |

### 8.2 Toast 카피 (sonner 사용)

- 정중한 polite-formal 톤 (`~합니다`, 비난 ❌)
- 카피 예시:
  - "로그인이 필요합니다"
  - "관리자 전용 화면입니다"
  - "회원가입 후 다시 시도해주세요"
  - "이미 로그인 되어 있습니다"

### 8.3 `?next=` 파라미터 (Phase 2)

이번 PRD 범위 ❌. 토큰 만료 후 깊은 링크로 돌아가는 흐름은 나중에. 지금은 단순히 home 으로 보낸다.

---

## 9. 구현 작업

| # | Task | 위치 | 의존성 |
|---|---|---|---|
| 1 | `useRequireRole` 훅 + `Forbidden` 컴포넌트 | `frontend/src/shared/hooks/useRequireRole.ts` | — |
| 2 | `(admin)/layout.tsx` ADMIN 가드 | frontend | #1 |
| 3 | `/preview/wow-moments` ADMIN 가드 | frontend | #1 |
| 4 | `PublicHeader` ADMIN 시 "관리자 패널" 링크 | frontend | — |
| 5 | `/me` empty state (watchlist 0건) | frontend | — |
| 6 | 백엔드 watchlist API 가 다른 user 데이터 누출 안 함 검증 | backend | smoke |

---

## 10. Future (Stage 4+)

### 10.1 PRO_USER (M6 결제 도입)

- 결제 성공 시 백엔드가 user.tier 를 PRO 로 업그레이드
- JWT 에 `tier=PRO` claim 추가
- 프론트: `useTier()` 훅으로 분기 — Pro 전용 기능 unlock
- 신규 라우트: `/me/billing`, `/me/subscription`

### 10.2 OPERATOR (부분 admin)

- ADMIN 권한 세분화: 검수만 가능, 시스템 설정 ❌
- 백엔드 RBAC (Spring Security 의 GrantedAuthority 활용)
- 프론트 admin sidebar 는 권한별 항목 필터링

### 10.3 B2B ORG (Multi-tenant)

- `organizations` 테이블, `organization_memberships` 테이블
- URL 패턴 결정 필요: `/org/{slug}/...` vs subdomain
- 결제·과금은 ORG 단위
- JWT 에 `orgId` claim 추가

### 10.4 API Key (B2B 통합)

- `/me/api-keys` 페이지
- key scope: read-only watchlist, read-only briefs, write watchlist 등 세분화
- rate limit 별도 관리

---

## 11. Open Questions

| Q | 내용 | Owner |
|---|---|---|
| Q1 | USER 가 ADMIN URL 알고 시도하는 빈도? 데이터 부족 → 일단 막고 측정 | PO + Data |
| Q2 | `/preview/wow-moments` 가 ADMIN-only 가 맞나? 사외 PO/투자자 demo 시 USER 로 보여주고 싶을 수도 | PO |
| Q3 | 토큰 만료 시 silent refresh vs `/login` 으로 보내기? 현재 useRefreshToken 훅 있음 — 자동 발동 timing 정의 필요 | Eng |
| Q4 | 비공개 데모 단계 (CLAUDE.md) 에서 register 를 열어둘지 vs 초대 코드만? | PO |
| Q5 | ADMIN 의 `/me/*` 활동 데이터를 USER 통계 (D1 retention, WMBR 등) 에 포함시킬지? 노이즈 가능성 | Data |
| Q6 | `next` 쿼리 파라미터로 deep-link 복귀 패턴은 언제 도입? | Eng |
| Q7 | 백엔드 `/api/v1/users/me/*` 가 정말 user_id 강제하는지 자동 테스트로 검증되어 있는가? 없으면 추가 필요 | Eng |

---

## 12. 검증 체크리스트

구현 완료 시 PO 가 확인:

- [ ] USER 로 가입한 직후 `/dashboard` URL 입력 → `/me` 로 redirect + toast "관리자 전용"
- [ ] USER 로 `/feed`, `/articles/1`, `/analysis`, `/stocks`, `/blog` 진입 → 모두 동일 패턴
- [ ] ADMIN 으로 `/me` 진입 → 정상 동작 (자기 watchlist · brief)
- [ ] ADMIN 의 PublicHeader 에 "🛠 관리자 패널" 링크 노출
- [ ] USER 의 PublicHeader 에는 "관리자 패널" 링크 ❌
- [ ] Anonymous 가 `/me` 진입 → `/login` 으로 redirect
- [ ] watchlist 비어있는 USER 의 `/me` 첫 진입 → empty state + CTA "관심종목 5개 등록하기"
- [ ] watchlist 있는 USER → 정상 인박스
- [ ] `/preview/wow-moments` 를 USER 로 진입 → `/preview` redirect + toast
- [ ] `/preview/wow-moments` 를 ADMIN 으로 진입 → 정상
- [ ] 로그인 페이지에서 USER 로그인 → `/me` 로
- [ ] 로그인 페이지에서 ADMIN 로그인 → `/dashboard` 로

---

## 13. 변경 이력

| 버전 | 일자 | 내용 |
|---|---|---|
| v1.0 | 2026-05-25 | 최초 작성 — Role 3종 정의, route 매트릭스, gate 정책, /me empty state 정의, 미래 확장(PRO/OPERATOR/ORG) hook 설계 |
