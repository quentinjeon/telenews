---
name: telenews-design
description: Use this skill to generate well-branded UI for TeleNews — either for production frontend code (Next.js 14 + Tailwind v4 + shadcn) or for throwaway prototypes / mockups. Loads the project's visual design conventions (tokens, mobile-first rules, Claude Design bundle workflow) before designing.
user-invocable: true
---

# TeleNews Design Skill

이 Skill 은 TeleNews 프로젝트의 **비주얼 디자인 작업** 진입점입니다.

## 호출되면 항상 먼저 할 것

1. **컨벤션 로드** — 다음 파일을 순서대로 읽습니다:
   - 루트 [`design.mdc`](../../../design.mdc) — 비주얼 디자인 단일 진입점·작업 규칙
   - [`Docs/design/visual/README.md`](../../../Docs/design/visual/README.md) — 디자인 시스템 manifest
   - [`Docs/prd/20260524-mobile-optimization-prd.md`](../../../Docs/prd/20260524-mobile-optimization-prd.md) — 모바일 최적화 PRD
2. **번들 확인** — `Docs/design/visual/bundles/` 안의 최신 번들 README + chats 정독.
3. **코드 베이스 확인** — `frontend/src/app/globals.css` (토큰), `frontend/src/shared/components/layout/`, `frontend/src/components/ui/`.

## 사용자가 의도를 명시하지 않은 채 호출하면

다음을 묻습니다:
- "production 코드를 수정하시나요, 아니면 throwaway 시안(mockup)을 만드시나요?"
- "대상이 어떤 페이지/컴포넌트인가요?"
- "참고할 새 Claude Design 번들이 있나요? 있으면 URL 을 주세요."

## 산출물 위치 가이드

| 의도 | 산출물 위치 |
|---|---|
| 디자인 토큰 변경 | `frontend/src/app/globals.css` (직접 편집) |
| 새 컴포넌트 시안 (탐색용) | `Docs/design/visual/ui_kits/<name>.jsx` |
| 새 컴포넌트 (production 반영) | `frontend/src/components/ui/<name>.tsx` 또는 `frontend/src/features/<area>/components/` |
| 페이지 시안 (탐색용) | `frontend/src/app/design-lab/<page>/page.tsx` |
| Claude Design 번들 import | `Docs/design/visual/bundles/YYYY-MM-DD-<name>/` (원본 `source.tar.gz` 보존) |

## 작업 시 반드시 지킬 것

- **토큰 우선** — hex / 고정 px 하드코딩 금지. `var(--color-*)`, Tailwind 토큰 사용.
- **Mobile-first** — 기본 클래스는 375px 기준, 데스크톱은 `sm:`/`md:`/`lg:` 추가.
- **고정 폭 금지 (모바일)** — `w-[Npx]`, `min-w-[Npx]` 는 `md:` 이상에서만.
- **터치 타겟 ≥ 40×40 px**.
- **본문 폰트 ≥ 14px, 캡션 ≥ 12px**.
- **다크모드 동시 검증** — 토큰 추가/수정 시 `:root` 와 `.dark` 양쪽 업데이트.

## 검증 단계

production 코드 변경 시:
1. `cd frontend && pnpm dev` (또는 `npm run dev`) — 사용자에게 권한 받고 실행.
2. Claude Code 의 `preview_start` + `preview_resize(375, 812)` + `preview_screenshot` 으로 모바일 렌더 확인.
3. `preview_resize(768, 1024)`, `preview_resize(1280, 800)` 도 확인.
4. 다크모드 토글 후 동일 확인.

## 더 알아야 할 것

- 프로젝트 전반 규칙: [`AGENTS.md`](../../../AGENTS.md), [`frontend.mdc`](../../../frontend.mdc).
- shadcn 컴포넌트 커스터마이즈: [`frontend/components.json`](../../../frontend/components.json).
