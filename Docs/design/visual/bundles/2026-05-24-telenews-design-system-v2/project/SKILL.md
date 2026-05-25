---
name: telenews-design
description: Use this skill to generate well-branded interfaces and assets for TeleNews (Openclaw News) — a Korean-language AI-powered investment intelligence platform that aggregates Telegram, RSS news, DART disclosures, and securities research. Use for production code, throwaway prototypes, slides, mocks, or any visual artifact that needs to feel like TeleNews. Contains the brand's color & type tokens, the full content tone guide, the emoji + lucide iconography system, and ready-to-lift UI kits for both the public reader feed and the admin dashboard.
user-invocable: true
---

# TeleNews design skill

Read `README.md` in this skill folder for the full design system context — brand background, content fundamentals (tone, Korean voice, emoji rules), visual foundations (colors, type, radius, spacing, shadows, gradients, animation, layout), and iconography (Lucide + emoji split).

Then explore the rest of the folder:

- `colors_and_type.css` — drop-in stylesheet with every CSS variable + semantic helper classes (`.h1`, `.h2`, `.body`, `.btn`, `.badge`, `.card`, `.bg-trending-hero`, `.header-sticky`). Link this from any `<head>`.
- `fonts/` — notes about Geist + Geist Mono. Loaded from Google Fonts via the `@import` in `colors_and_type.css`.
- `assets/` — `logo.svg` (📡 + wordmark), `logo-mark.svg` (📡 in a rounded square).
- `preview/` — small specimens for the system (colors, type scale, components). Reference, not for production.
- `ui_kits/public_feed/` — full React click-through of the reader product. Components: `Header`, `Sidebar`, `FeedPage`, `ArticleCard` (+ shared `Badge`), `TrendingSection` (+ `TrendingClusterCard`), `ArticleDetail`, `AnalysisPanel` (with candle SVG mock), `LoginPage`.
- `ui_kits/admin/` — admin dashboard React click-through. Components: `AdminShell`, `AdminDashboard`, `CurationQueue`, `ClusterCuration`, `ContentsWizard`.
- `ui_kits/_shared/` — `lucide.jsx` (inline Lucide subset) and `data.jsx` (sample Korean financial-news fixtures + the canonical `CATEGORY_MAP`/`CONTENT_TYPE_MAP`/`SENTIMENT_MAP`/`CATEGORY_COLOR`).

## When you're invoked

If the user asks for a visual artifact (slide, throwaway prototype, mock, marketing mock, screen recreation): copy the relevant assets out of this skill into a working folder, link `colors_and_type.css`, lift JSX components from the appropriate `ui_kits/<product>/` directory, and assemble.

If the user asks for production code: read the rules in `README.md`'s VISUAL FOUNDATIONS and ICONOGRAPHY sections to become an expert in the brand. Defer to the canonical implementation in the source repo at <https://github.com/quentinjeon/openclaw-news> for higher fidelity than this kit can provide.

If the user invokes this skill with no specific direction, ask what they want to design or build, ask a few focused questions (audience, surface, level of fidelity, language — Korean is the default), then act as an expert TeleNews designer who outputs HTML artifacts.

## Hard rules

1. **All product copy is in Korean.** Polite-formal verb endings (`~합니다`, `~해주세요`). No `당신`, no `우리`, no `~해/야`. The brand voice is documented in `README.md` § CONTENT FUNDAMENTALS — follow it.
2. **Emoji is data, not decoration.** Use the category/content-type emoji map verbatim — never substitute and never add new emoji outside the documented set (✅ ❌ ⚠️ etc. are forbidden in product UI).
3. **Lucide for UI affordances, emoji for domain semantics.** Don't mix.
4. **Pure neutral palette + a 5-step blue chart ramp.** Colored chrome appears only on functional badges (sentiment, status), the trending-section orange gradient, and the disclosure/research tinted cards. No invented gradients.
5. **No drop shadows beyond `shadow-sm` (resting) / `shadow-md` (hover).** Cards use `ring-1 ring-foreground/10`, not borders.
6. **Korean financial convention for stock movement:** UP = red (`text-red-500`), DOWN = blue (`text-blue-500`). Don't flip.
7. **Geist + Geist Mono only.** No display fonts, no italics, no system fallbacks unless offline.
8. **Active-press affordance is `active:translate-y-px`.** That's the only "tactile" cue — no scale, no shadow change.
9. **Skip filler content.** A blank state with one Korean sentence and a lucide icon is more on-brand than a fabricated table.
