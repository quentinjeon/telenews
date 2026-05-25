# TeleNews — 비주얼 디자인 시스템

이 폴더는 TeleNews 의 **비주얼/UI 디자인 시스템** 자료를 담습니다.
(시스템 아키텍처 / 데이터 디자인 문서는 상위 [`Docs/design/`](..) 폴더에 별도로 존재합니다.)

**작업 규칙**: [`design.mdc`](../../../design.mdc)
**연관 PRD**: [`Docs/prd/20260524-mobile-optimization-prd.md`](../../prd/20260524-mobile-optimization-prd.md)
**Claude Code Skill**: [`.claude/skills/telenews-design/SKILL.md`](../../../.claude/skills/telenews-design/SKILL.md)

---

## 1. Brand Canon (시작점)

새 디자인 작업을 시작할 때 **이 두 파일을 먼저** 읽으세요:

1. [`bundles/2026-05-24-telenews-design-system/project/README.md`](bundles/2026-05-24-telenews-design-system/project/README.md) — content fundamentals (톤·보이스·emoji 셋), visual foundations (색·타입·spacing·radius·hover·press·animation·layout), iconography (emoji + lucide 병행 규칙)
2. [`bundles/2026-05-24-telenews-design-system/project/colors_and_type.css`](bundles/2026-05-24-telenews-design-system/project/colors_and_type.css) — CSS 토큰 (oklch 색·radius scale·typography) + semantic class (`.h1`, `.btn`, `.badge`, `.card`)

---

## 2. 폴더 구조

| 경로 | 용도 | 상태 |
|---|---|---|
| `bundles/` | claude.ai/design 에서 export 된 디자인 번들 (불변 보존) | ✅ v1 가득 참 (2026-05-24) |
| `tokens/` | (필요 시) 본 코드에 미반영된 추가 토큰 | ⏳ 미생성 — 현재는 번들의 `colors_and_type.css` 가 곧 토큰 |
| `ui_kits/` | 추가 컴포넌트 시안 (번들에 없는) | ⏳ 미생성 |
| `slides/` | 발표용 슬라이드 템플릿 | ⏳ 미생성 |

---

## 3. 현재 상태 (2026-05-24)

| 항목 | 상태 | 비고 |
|---|---|---|
| Brand canon (README + tokens CSS) | ✅ | 번들 v2 |
| UI Kit (Public Feed) | ✅ Header, Sidebar, ArticleCard, ArticleDetail, FeedPage, LoginPage, AnalysisPanel, TrendingSection JSX | v2 `project/ui_kits/public_feed/` |
| UI Kit (Mobile) — 신규 ★ | ✅ MobileHeader, MobileBottomNav (4탭), MobileSegmentedControl, MobileBottomSheet, MobileHome, MobileArticleDetail, MobileAnalysis, MobileBlog, MobileMe | v2 `project/ui_kits/mobile/` |
| UI Kit (Admin) | ✅ AdminShell, AdminDashboard, CurationQueue, ClusterCuration, ContentsWizard | v2 `project/ui_kits/admin/` |
| Preview 카드 | ✅ 30+ 카드 (Mobile 카테고리 5개 신규 포함) | v2 `project/preview/*.html` |
| 로고 SVG | ✅ frontend 반영 완료 | `frontend/public/brand/logo.svg`, `logo-mark.svg` |
| 디자인 토큰 (production) | ✅ `frontend/src/app/globals.css` 와 번들 `colors_and_type.css` 가 일치 | — |
| 모바일 최적화 PRD | ✅ 작성 완료 | `Docs/prd/20260524-mobile-optimization-prd.md` |
| 모바일 재디자인 brief | ✅ claude.ai/design 에 넘긴 brief — v2 번들 결과물의 원천 | `Docs/prd/20260524-mobile-redesign-brief-for-claude-design.md` |
| 다크모드 시각 점검 | ❌ 미실시 | PRD M8 (QA) 단계 |

---

## 4. 받은 번들 기록

### 4.2 `bundles/2026-05-24-telenews-design-system-v2/` (v2 — Mobile UI kit + Admin UI kit)
- **출처**: `https://api.anthropic.com/v1/design/h/h5letlLtEgUTiigd3GmbOw`
- **다운로드 시각**: 2026-05-24
- **번들 크기**: 198KB gzip / 640KB extracted
- **brief 원본**: 같은 번들의 `project/uploads/20260524-mobile-redesign-brief-for-claude-design.md` (reverse import)
- **포함** (v1 대비 추가/변경):
  - Mobile UI kit 신규 — Home/Article/Analysis/Blog/Me 5개 페이지 + shared chrome
  - `mobile/index.html` — iOS frame + design canvas + tweaks 패널 (다크모드/뷰포트/배너/요약 토글)
  - Admin UI kit 신규 — Dashboard, CurationQueue, ClusterCuration, ContentsWizard
  - Public feed UI kit 확장 — FeedPage, LoginPage, AnalysisPanel 추가
  - Preview cards 5개 신규 — mobile_home/article/analysis/blog/me.html
  - `SKILL.md` 신규 — Claude Code skill 형식
  - `screenshots/` 폴더 — 디자인 캔버스 스크린샷
- **brand canon (README) 변경**: 거의 없음. v1 의 단일 출처 콘텐츠가 그대로 유지되면서 §INDEX 등에 신규 UI kit 항목 추가됨.

### 4.1 `bundles/2026-05-24-telenews-design-system/` (v1 — 완본)
- **출처**: `https://api.anthropic.com/v1/design/h/jzS2qyE8gzpzakhNenetdQ`
- **다운로드 시각**: 2026-05-24 (두 번째 fetch — 첫 URL 은 만료됨)
- **GitHub 레포 연동**: [`quentinjeon/openclaw-news`](https://github.com/quentinjeon/openclaw-news) (chat1.md 기준)
- **번들 크기**: 39KB gzip / 188KB extracted
- **포함**:
  - `README.md` (브랜드 README, 13KB) — 단일 출처
  - `colors_and_type.css` (CSS 토큰 + semantic class)
  - `assets/logo.svg`, `assets/logo-mark.svg`
  - `fonts/README.md` (Geist 로딩 안내)
  - `preview/*.html` × 19 (색·타입·spacing·components·brand 카테고리별)
  - `ui_kits/public_feed/` (5 JSX 컴포넌트)
  - `ui_kits/_shared/` (data.jsx, lucide.jsx)
  - `chats/chat1.md` (세션 로그)
- **CAVEATS** (번들 자체의 한계):
  - Admin UI kit 미포함 — README index 에는 `ui_kits/admin/` 언급되나 파일 없음
  - `ui_kits/public_feed/index.html` 미포함 — 시안을 묶어보는 진입점 없음
  - `slides/` 미포함 (의도된 것 — 슬라이드 템플릿 안 받음)
  - `SKILL.md` 미포함 (브랜드 README 는 언급)

---

## 5. 코드에 반영된 변경

| 파일 | 변경 | 시각 |
|---|---|---|
| `frontend/public/brand/logo.svg` | ➕ 신규 (번들 → 복사) | 2026-05-24 |
| `frontend/public/brand/logo-mark.svg` | ➕ 신규 (번들 → 복사) | 2026-05-24 |
| `design.mdc` | 📝 §0 "Brand Canon" 절 추가, 번들을 단일 출처로 격상 | 2026-05-24 |

→ 추가 변경은 [`Docs/prd/20260524-mobile-optimization-prd.md`](../../prd/20260524-mobile-optimization-prd.md) M1 ~ M8 진행 시 함께 적용. PRD 의 모든 클래스 결정은 §1 의 brand canon 을 따라야 함.

---

## 6. Index (이 폴더의 다른 파일들)

| 파일 | 설명 |
|---|---|
| `bundles/2026-05-24-telenews-design-system/README.md` | Claude Design 자동 생성 안내문 (코딩 에이전트용) |
| `bundles/2026-05-24-telenews-design-system/chats/chat1.md` | 초기 디자인 세션 챗 로그 |
| `bundles/2026-05-24-telenews-design-system/project/README.md` | **★ 브랜드 README (단일 출처)** |
| `bundles/2026-05-24-telenews-design-system/project/colors_and_type.css` | **★ 토큰 정의** |
| `bundles/2026-05-24-telenews-design-system/project/ui_kits/public_feed/` | Public 페이지 컴포넌트 JSX 시안 |
| `bundles/2026-05-24-telenews-design-system/project/preview/` | 디자인 시스템 preview 카드 (HTML, 19개) |
| `bundles/2026-05-24-telenews-design-system/project/assets/` | logo SVG (이미 frontend 반영) |
| `bundles/2026-05-24-telenews-design-system/source.tar.gz` | 원본 번들 (불변, 재현용) |
