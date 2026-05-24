# TeleNews Design System

A design system for **TeleNews** (operating-name **Openclaw News**) — a Korean‑language, AI‑powered investment intelligence platform that aggregates content from Telegram channels, RSS feeds from 19 newspapers, DART corporate disclosures, and securities-firm research, then summarizes and clusters everything with a local Ollama LLM stack (`qwen2.5:3b` for chat, `bge-m3` for embeddings).

> 📡 **Tagline:** 텔레그램 + RSS 신문사 + DART 공시에서 콘텐츠를 자동 수집하고, Ollama 로컬 LLM으로 요약·분류·클러스터링하여 트렌딩 이슈·종목 차트 분석·AI 콘텐츠 생성까지 한 번에 제공합니다.

## Sources used to build this system

- **GitHub:** [`quentinjeon/openclaw-news`](https://github.com/quentinjeon/openclaw-news) — the canonical reference. The `frontend/` directory (Next.js 16 + React 19 + Tailwind v4 + shadcn/ui) was read in full; specifically `src/app/globals.css`, `src/app/layout.tsx`, `src/shared/components/layout/*`, `src/features/articles/*`, `src/features/clusters/*`, `src/app/(admin)/*`, and `src/entities/article.ts` were studied closely.
- Original screenshots referenced from `Docs/screenshots/` in the source repo.

If you have access, browse the repo for higher fidelity: components live under `frontend/src/components/ui/` (shadcn base-nova primitives) and `frontend/src/features/*/components/` (feature modules).

---

## The product

Two public surfaces share one design language:

| Surface | Path | Audience | What it does |
|---|---|---|---|
| **Public News Feed** | `/`, `/articles/[id]`, `/analysis`, `/stocks`, `/login`, `/me/*` | Investors / readers | Reads the AI-curated, clustered feed. 13 categories × 4 content-type filters × 4 sort modes. Hero-image article detail with AI summary, DART disclosure metadata, securities research metadata. Stock-by-stock candlestick view with news-density markers and three AI agents (News / Chart / Portfolio) producing a combined signal. |
| **Admin Dashboard** | `/dashboard/*` | Operators | Manages 5 source types (RSS / Telegram / DART / KIND / Securities), tunes the 4-stage hybrid classifier, reviews & publishes clusters, edits prompt templates with dry-run, and runs the 2-layer AI content-generation wizard for Twitter/blog output. |

Both surfaces share the same shell — sticky 56px header (📡 logo + search + bell + auth), 240px desktop sidebar, content column max-w-6xl / 7xl, footer with copyright + legal links. The admin layout swaps the sidebar for a 224px admin nav and embeds inside the same header.

The product is **Korean‑first**. All copy, labels, and microcopy in this system are Korean. English is used only for code identifiers and brand wordmarks.

---

## CONTENT FUNDAMENTALS

### Tone
**Information-dense, financially serious, but warm at the seams.** The product covers money — disclosures, stock signals, portfolio decisions — so copy stays factual and never breezy. Where the product talks to the user (empty states, system messages, confirmations), it softens with `~합니다` / `~해주세요` polite-formal verb endings. It never uses casual `~해`, `~야`.

### Voice
- **3rd-person product voice** for headers and labels. Sections are nouns or noun phrases: `지금 뜨는 이슈`, `핵심 키워드`, `원본 메시지`, `AI 요약`, `종목 분석`.
- **Polite-formal instructional voice** for guidance: `종목을 선택하세요`, `로그인이 필요합니다`, `차트에서 캔들을 클릭하면 해당 날짜의 뉴스가 표시됩니다`.
- **First-person plural ("우리") is never used.** The system isn't a personality — it's an inventory.

### I vs. you
- The product addresses the user implicitly (`~하세요` imperative). It never says `당신` (a too-formal "you" that reads cold in Korean UI).
- Self-references use the product name `TeleNews` or noun phrases like `AI`, `시스템`, never "we / 우리".

### Casing
- Korean: no case to manage — just respect that proper nouns (DART, KIND, KOSPI, Yahoo Finance) stay in their canonical Latin form.
- English code names: `TeleNews` (camel-cased product), `Ollama`, `qwen2.5:3b`, `bge-m3` (lower-case identifiers as in the source).
- Section headers use **bold weight + tracking-tight**, not all-caps. The only ALL-CAPS pattern is the tiny uppercase muted-foreground label (`text-xs font-semibold uppercase tracking-wider`) used over dashboard stat-card numbers and sidebar category headers (`카테고리`).

### Emoji
**Emoji is a first-class iconography channel here, not decoration.** Each domain noun has a fixed emoji that travels with it everywhere it's shown:

| Emoji | Use |
|---|---|
| 📡 | Brand / Telegram source / product logo glyph |
| 📰 | Content type `NEWS` |
| 📋 | Content type `DISCLOSURE` (DART) |
| 📊 | Content type `RESEARCH` (securities firm) |
| 📈 | Category `STOCK` / trending-up motion |
| 💰 | Category `ECONOMY` |
| ₿ | Category `CRYPTO` |
| 💱 | Category `FOREX` |
| 🏠 | Category `REAL_ESTATE` |
| 💻 | Category `TECH` |
| 🚀 | Category `STARTUP` |
| 🏛️ | Category `POLITICS` / KIND disclosure source |
| 🌍 | Category `GLOBAL` |
| ⚽ 🎬 🏙️ 📌 | Sports / Entertainment / Society / Others |
| 🔥 | Trending clusters section header |
| 🤖 | AI summary block on article detail |
| ✨ | AI content-creation wizard |
| 🎯 | Hybrid classification AI anchor |
| 🧩 | Cluster curation |
| 👤 | Logged-in admin username row |
| 📝 | Original message section |

Decorative emoji outside this set (✅ ❤️ 👍 etc.) is **never** used in product UI. The lone exception is the README and PRD docs in the source repo, where ✅ 🔧 📋 are used as status icons in tables.

### Copy specimens (lift these verbatim)

- Page header on `/`: `📡 투자 정보 피드` / `뉴스·공시·리서치를 AI가 통합 분석해드립니다.`
- Trending header: `🔥 지금 뜨는 이슈` / `최근 12시간 내 활성 클러스터가 없습니다.`
- AI summary card on article detail: `🤖 AI 요약`
- Original content section: `📝 원본 메시지`
- Original article CTA: `원문 기사 보기`
- Empty state (chart): `종목을 선택하세요` / `위 "종목 검색" 버튼으로 분석할 종목을 선택하거나 관심종목 탭에서 종목을 클릭하세요`
- Login: `관리자 로그인` / `TeleNews 관리 패널에 접근하려면 로그인이 필요합니다.`
- Admin sidebar title: `관리자 패널`
- Loading: `인증 확인 중...`, `트렌딩 분석 중...`, `로그인 중...`
- Footer: `© 2026 TeleNews. 텔레그램 금융 뉴스 AI 큐레이션.`
- Importance badge: `중요` (when score ≥ 0.7); inline label: `중요도 {n}%`
- Auto-publish indicator: ⚡ `자동`
- Time formatting: `formatDistanceToNow` from date-fns with `ko` locale → `3시간 전`, `방금 전`.

---

## VISUAL FOUNDATIONS

### Colors

The base palette is **shadcn `base-nova` with the `neutral` base color** — true gray, no blue tint. Defined in `oklch` so dark mode is a straight lightness inversion of the same hue/chroma.

**Primary (almost-black):** `oklch(0.205 0 0)` — used for primary buttons, sidebar active states, brand text. White foreground `oklch(0.985 0 0)`.

**Surfaces (light mode):**
- `background` → `oklch(1 0 0)` — pure white page
- `card` / `popover` → `oklch(1 0 0)` — also white; cards lift via `ring-1 ring-foreground/10` not by tone shift
- `muted` / `secondary` / `accent` → `oklch(0.97 0 0)` — the only "warm white" tone, used for chips, secondary buttons, sidebar hover, code blocks, admin-sidebar background `bg-muted/30`
- `border` / `input` → `oklch(0.922 0 0)` — a 1px hairline used everywhere there's a divider
- `muted-foreground` → `oklch(0.556 0 0)` — secondary text (timestamps, captions, descriptions)
- `foreground` → `oklch(0.145 0 0)` — body copy
- `ring` (focus) → `oklch(0.708 0 0)`

**Dark mode** flips `background → 0.145`, `card → 0.205`, with hairlines becoming `oklch(1 0 0 / 10%)` (transparent white).

**Semantic / chart colors** (`--chart-1 … --chart-5`) are a five-step blue ramp from sky `oklch(0.809 0.105 251)` down to indigo `oklch(0.424 0.199 265)`. These are reserved for charts and don't bleed into UI chrome.

**Destructive:** `oklch(0.577 0.245 27.325)` (red), shown only as `bg-destructive/10` + `text-destructive` for danger affordances — not on solid fills.

**Functional palette** — applied directly via Tailwind hue classes, not CSS vars, in feature components:

| Use | Class pattern |
|---|---|
| Stock UP / 긍정 | `text-red-500` (Korean convention — red is up, blue is down) |
| Stock DOWN / 부정 | `text-blue-500` |
| Positive sentiment | `text-green-600` |
| Negative sentiment | `text-red-600` |
| Neutral | `text-gray-500` |
| `AUTO_PUBLISHED` | `text-emerald-600` |
| `REVIEW_PENDING` | `text-amber-600` |
| `IN_REVIEW` | `text-purple-600` |
| Trending flame / 🔥 | `text-orange-500` |
| Disclosure detail card | `border-amber-200 bg-amber-50/50`, `text-amber-700` |
| Research detail card | `border-purple-200 bg-purple-50/50`, `text-purple-700` |
| Trending hero section | `bg-gradient-to-br from-orange-50/60 via-amber-50/40 to-rose-50/30` |

**Category color chips** (used on `TrendingClusterCard`) — pastel `-100` bg, `-800` text, `-200` border, one hue per category. These are *additive* on top of the neutral system; the rest of the chrome stays gray.

### Typography

- **Primary sans:** [Geist](https://vercel.com/font/geist) — loaded via `next/font/google` as the `--font-geist-sans` variable. Geist Sans is used for every UI element.
- **Mono:** [Geist Mono](https://vercel.com/font/geist) — `--font-geist-mono`, used for code blocks and tabular numerics (`tabular-nums` on trending scores, prices).
- **Display:** none. Headlines use Geist Sans at higher weights.

Scale (Tailwind-equivalent):

| Token | Size / Line | Weight | Use |
|---|---|---|---|
| `h1` page-title | 24px / leading-tight `tracking-tight` | 700 | Home page header `📡 투자 정보 피드`, admin dashboard `관리자 대시보드` |
| `h1` article-title | 24-30px (`text-2xl sm:text-3xl`) leading-tight tracking-tight | 700 | Article detail page |
| `h2` section | 16px (`text-base`) | 700 / 600 | `🔥 지금 뜨는 이슈`, card subsections |
| `h3` card-title | 16px (`text-base`) leading-snug | 500 | Article-card / cluster-card titles (`line-clamp-2`) |
| `body` | 14px (`text-sm`) leading-relaxed | 400 | Default body, summaries |
| `small` | 12px (`text-xs`) | 400 / 500 | Captions, badges, timestamps |
| `tiny` | 11px (`text-[11px]`) | 400 | Source list under cluster card, metric footers |
| `uppercase-eyebrow` | 12px `tracking-wider uppercase` | 600 | StatCard label (`전체 채널`), sidebar group header (`카테고리`) |

Body text never uses italics. Numerics in financial contexts (cluster scores, importance %, view counts) use `tabular-nums`.

### Spacing

Tailwind 4 default scale. The system clusters around five values:

- `gap-1` / `gap-1.5` (4–6px) — between icon and label inside a button or badge
- `gap-2` / `gap-3` (8–12px) — between badges in a row, between sidebar nav items
- `gap-4` (16px) — between cards in a grid, between major card sections
- `gap-6` / `gap-8` (24–32px) — between page sections
- Page padding: `px-4 sm:px-6 lg:px-8`, `py-6` on content shells

Card internal padding is `p-4` (or `px-4 pb-3 pt-0` for footers). Modals and login cards use `p-5`.

### Radius

`--radius: 0.625rem` (10px) is the base. Tailwind classes resolve as:

| Token | Value | Use |
|---|---|---|
| `rounded-md` | 8px | Inputs, sidebar nav buttons, small chips, segmented controls |
| `rounded-lg` | 10px | Buttons (default), AI-summary card |
| `rounded-xl` | 14px | All product cards (Card primitive), trending-section hero, hero images |
| `rounded-full` | 9999px | Avatars, status dots, keyword tags `#키워드`, Badge (via `rounded-4xl` ≈ 26px which is effectively a pill at 20px height) |

Hero images use `rounded-t-xl` on top, `rounded-b-xl` on bottom; cards clip them automatically because `Card` is `overflow-hidden`.

### Borders & shadows

- **Borders are always 1px**, color `var(--border)` (`oklch(0.922 0 0)`) — the only divider. They appear as: `border`, `border-t`, `border-b`, hairlines around inputs, segmented controls, table rows.
- **Cards do not use borders** — they use `ring-1 ring-foreground/10` (10% black ring). This is a meaningful distinction: borders cut the layout, rings hover on top.
- **Shadows are subtle.** Default card `shadow-sm`, hover `hover:shadow-md hover:-translate-y-0.5`. There are **no deep / colored shadows**.
- **Backdrop blur** is reserved for the sticky header: `bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/60`.

### Backgrounds

- The dominant background is **pure white** (light) or near-black (dark). There are **no full-bleed marketing photographs, no hand-drawn illustrations, no repeating textures, no protective gradients.**
- The **only** gradient in product chrome is the trending-section hero: `from-orange-50/60 via-amber-50/40 to-rose-50/30` (light) / `from-orange-950/20 via-amber-950/10 to-rose-950/10` (dark). It signals "this is the live, hot stuff" without dominating the page.
- Category card placeholders (when an article has no thumbnail) use a 2-stop pastel gradient (`bg-gradient-to-br from-{hue}-100 to-{hue}-50`) with the category emoji centered at `text-4xl opacity-60`. This is the only place we draw our own imagery.
- Imagery sourced from articles (RSS thumbnails, Telegram media) appears as `object-cover` photographs at their natural color temperature. No filters, no grain, no monochrome treatment.

### Hover & press

- **Hover on cards:** `hover:shadow-md hover:-translate-y-0.5`. Title color shifts to `text-primary` (almost-black → no change in light mode but provides dark-mode focus).
- **Hover on buttons:**
  - `default` → `[a]:hover:bg-primary/80` (only when wrapped in an anchor — buttons themselves don't darken; this is a deliberate quirk of the `base-nova` shadcn variant)
  - `outline` → `hover:bg-muted hover:text-foreground`
  - `ghost` → `hover:bg-muted hover:text-foreground`
- **Hover on sidebar nav (inactive):** `hover:bg-accent hover:text-accent-foreground` — pale gray fill.
- **Hover on chevron in cluster card:** `opacity-0 → opacity-100` + `translate-x-0.5`. Subtle reveal.
- **Press:** all buttons get `active:translate-y-px` — a 1px downward shift that fakes a depress without scale or shadow change. This is the brand's only "tactile" cue.
- **Focus-visible:** `focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50` — a 3px halo of `oklch(0.708 0 0 / 50%)`. Same on inputs.
- **Disabled:** `disabled:pointer-events-none disabled:opacity-50`.

### Transparency & blur

- **Sticky header** uses `bg-background/95` with `backdrop-blur`.
- **Hero gradient** uses 30-60% opacity stops.
- **AI summary card** uses `bg-primary/5` + `border-primary/20` — 5% & 20% tints of the primary color.
- **Disclosure / research detail cards** use `bg-amber-50/50` / `bg-purple-50/50` — 50% pastel tints.
- **Dark-mode hairlines** are `oklch(1 0 0 / 10%)`. Opacity, not a different solid color.
- Blur is **never** used for decoration — only on the header and inside modal scrims.

### Animation

- **No spring, no bounce, no big easing curves.** Tailwind's default `transition-all` / `transition-colors` (150ms ease) is what everything uses.
- **Spinners:** `animate-spin` (linear) on `Loader2` from lucide. Used everywhere there's async work: refresh, auth check, mutation.
- **Page transitions:** none — Next.js App Router default.
- **Card lift on hover:** `-translate-y-0.5` over the same default transition. That's it.
- **Refresh button** spins its icon (`animate-spin`) while a fetch is in flight.
- The trending-section flame icon does not animate — it's a static glyph.

### Layout rules

- **Max widths:** content shell `max-w-6xl` (`/`) / `max-w-7xl` (header), article detail `max-w-3xl`, admin content `max-w-5xl`, login card `max-w-md`.
- **Sticky header height:** 56px (`h-14`). Sidebar sits below at `top-14 h-[calc(100vh-3.5rem)]`.
- **Sidebar widths:** public 240px (`w-60`), admin 224px (`w-56`). Mobile collapses both into a `Sheet`.
- **Grid:** article list is `grid gap-4 sm:grid-cols-1 md:grid-cols-2 lg:grid-cols-3`. Trending is the same breakpoints.
- **Fixed elements:** only the header. Everything else scrolls.

---

## ICONOGRAPHY

### Two parallel icon systems

This product **uses emoji and SVG icons in parallel for different jobs**, and never substitutes one for the other:

**1. Emoji** — used for *domain semantics*: category, content type, source type. Emoji ride with the data: when a backend `Article` says `category: 'STOCK'`, the frontend renders `📈 주식` in every position (sidebar, badge, fallback thumbnail). The emoji map is in `frontend/src/entities/article.ts` (`CATEGORY_MAP`, `CONTENT_TYPE_MAP`, `SOURCE_TYPE_MAP`). Emoji is rendered at the system font's native emoji rendering — no custom emoji font is loaded.

**2. Lucide React** (`lucide-react@0.577`) — used for *UI affordances*: search, bell, menu, arrow-left, eye, clock, chevron-right, etc. Stroke icons, 16px (`h-4 w-4`) or 20px (`h-5 w-5`) inside chrome. Always `currentColor`-tinted. The Tailwind preset in `globals.css` sets `[&_svg:not([class*='size-'])]:size-4` on buttons so an unsized SVG defaults to 16px.

Specific lucide icons that recur:

| Icon | Where |
|---|---|
| `Search`, `Menu`, `Bell`, `UserCircle`, `LogIn` | Header |
| `LayoutDashboard`, `Rss`, `FileSearch`, `TrendingUp`, `TrendingDown`, `BarChart3`, `Sparkles`, `Bot` | Sidebars (public + admin) |
| `Radio`, `Network`, `Target`, `Tags`, `FileText` | Admin sidebar |
| `Clock`, `Eye`, `Zap` (auto-publish), `Tag`, `ExternalLink` | Article card / detail |
| `Flame`, `Users`, `Newspaper`, `BadgeCheck`, `ChevronRight` | Trending cluster card |
| `Lock`, `User` | Login form |
| `CandlestickChart`, `Loader2`, `RefreshCw` | Analysis page |
| `ArrowLeft` | Back nav |

Stroke weight is lucide default (2px), corners rounded. No solid-fill icons. No icons are tinted with brand color except `Flame` (`text-orange-500`) and `Zap` for auto-publish (`text-blue-500`).

### Unicode glyphs

`₿` (Bitcoin) is the only Unicode currency glyph used semantically — for the `CRYPTO` category. Otherwise Korean text drives everything.

### CDN strategy in this design system

`lucide-react` is imported as an npm dep in the source. For mocks in this design system we either:

1. **Recreate the SVG path inline** from the lucide source (preferred for fidelity), or
2. **Use the Lucide CDN** via `https://unpkg.com/lucide-static@0.577.0/icons/{name}.svg`.

Both approaches preserve the 2px stroke / 24px viewBox identity. No icon-font solution and no Material/Heroicons substitutes — the lucide visual identity is part of the brand.

### Logo / brand mark

There is **no graphic logo** in the source repo. The brand mark is **the emoji `📡` followed by the wordmark `TeleNews`**, set in Geist Sans Bold at 18px. Variants:

- `📡 TeleNews` — desktop header
- `📡` only — mobile header (the wordmark hides below `sm:`)
- `📡` rendered at `text-4xl` inside a primary-tinted circle — never used in source, but defined here as a possible logomark for slides/sticker placement

Color of the wordmark is `text-primary` (almost-black light / near-white dark). The emoji never recolors.

See `assets/logo.svg` for an SVG recreation suitable for export.

### Iconography & emoji rules (do)

- Always pair the category/content-type emoji with its Korean label (`📈 주식`, not `📈` alone) inside a badge.
- Always use lucide for UI affordances; never reach for emoji to mean "search" or "settings".
- Always wrap a status-color icon in the same color text (`text-orange-500` flame next to muted-foreground text is fine, but a `text-blue-500` `Zap` always sits with `text-blue-500` "자동").

### Iconography & emoji rules (don't)

- Don't use ✅ / ❌ / ⚠️ in product UI — colored badge text does that job.
- Don't recolor emoji with CSS filters.
- Don't use icon-only buttons without an `aria-label`.

---

## Index

| File | Purpose |
|---|---|
| `README.md` | This file — brand context, content fundamentals, visual foundations, iconography |
| `colors_and_type.css` | All CSS variables (color, radius, font) + semantic typography classes |
| `SKILL.md` | Cross-compatible Agent Skill entry point |
| `assets/` | Brand mark SVGs, category swatches |
| `fonts/` | Geist + Geist Mono notice (loaded from Google Fonts) |
| `preview/` | Card files that populate the Design System tab |
| `ui_kits/public_feed/` | UI kit for the public reader product (`/`, article detail, analysis, login) |
| `ui_kits/admin/` | UI kit for the operator dashboard (`/dashboard/*`) |

### UI Kits

- **`ui_kits/public_feed/index.html`** — full click-through of the main feed → trending cluster → article detail → analysis chart. Components: `Header`, `Sidebar`, `ArticleCard`, `TrendingClusterCard`, `TrendingSection`, `CategoryTabs`, `Badge`, `Button`, `Card`.
- **`ui_kits/admin/index.html`** — admin dashboard shell with stat cards, channel list, system status panel, and a curation queue preview. Components: `AdminLayout`, `AdminSidebar`, `StatCard`, `SystemStatusRow`, `CurationRow`.

---

## Substitution notes

- **Fonts.** `Geist` and `Geist Mono` are loaded from Google Fonts (`https://fonts.googleapis.com/css2?family=Geist:wght@400;500;600;700&family=Geist+Mono&display=swap`). The source uses `next/font/google` server-side; the visual result is identical. **No font file substitution was needed.**
- **Icons.** No icon files exist in the source repo. We pull `lucide-static@0.577` from unpkg for the kit HTML, matching the npm version the source uses.
- **Logo.** The source has no graphic logo file. The 📡 + wordmark composition documented above is the recreated brand mark, captured in `assets/logo.svg`.
- **Photography / hero imagery.** The product relies on RSS-feed thumbnail URLs; there is no curated hero photography. Mocks use neutral placeholders.

---

## How to use this system

For a new mock, start from `colors_and_type.css` (link it in your HTML head), copy a `ui_kits/<product>/` `index.html` as scaffolding, and lift the JSX components piece by piece. The classes in those components are 1:1 Tailwind classes from the source; if you're not using Tailwind, the `colors_and_type.css` semantic classes (`.h1`, `.h2`, `.body`, `.muted`, `.badge`, `.card`, `.btn`) reproduce the most-used patterns.

For a slide or PPTX, the brand mark + the trending-section gradient + a single category color chip is enough to feel on-brand. Keep emoji visible — that's the brand's mnemonic.
