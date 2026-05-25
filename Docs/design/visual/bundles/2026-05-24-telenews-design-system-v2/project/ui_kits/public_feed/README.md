# Public Feed UI kit

A click-through, fully-static recreation of TeleNews's reader-facing surface: the news feed, trending clusters, article detail, candle-chart analysis page, and login.

## What's in here

| File | Purpose | Maps to source |
|---|---|---|
| `index.html` | Tailwind + React shell that wires every component together with route state | `frontend/src/app/layout.tsx`, `frontend/src/app/page.tsx` |
| `Header.jsx` | Sticky 56px brand + search + bell + auth | `shared/components/layout/Header.tsx` |
| `Sidebar.jsx` | 240px left rail with category buttons and admin links | `shared/components/layout/Sidebar.tsx` |
| `FeedPage.jsx` | `/` page with category tabs, trending hero, content-type filter, sort, article grid | `app/page.tsx` + `ArticleList` + `ContentTypeFilter` + `SortSelector` |
| `ArticleCard.jsx` | Feed-grid card and the shared `Badge` primitive | `features/articles/components/ArticleCard.tsx`, `components/ui/badge.tsx` |
| `TrendingSection.jsx` | Orange-gradient hero with `TrendingClusterCard` grid + window selector + refresh | `features/clusters/components/Trending*` |
| `ArticleDetail.jsx` | Article hero, AI summary card, DART/research detail boxes, keywords, body, source link | `features/articles/components/ArticleDetail.tsx` |
| `AnalysisPanel.jsx` | Stock chart + news sidebar + AI agent signal panel | `app/analysis/page.tsx` + `features/stocks/*` |
| `LoginPage.jsx` | Centered card with lucide icons in input prefixes | `app/login/page.tsx` |

## What works

- Click any feed card → article detail with full meta
- Click a trending cluster → modal dialog with member count, source count, score
- Click sidebar categories → filter the feed and trending section
- Click `종목 분석` → full candle chart with clickable candles (no live data; SVG-rendered fake series)
- Click `🔍` in the header → search input expands
- Click `로그인` → centered login card

## What's faked

- All data is hand-written sample fixtures in `../_shared/data.jsx`. The source pulls live data via TanStack Query.
- The candle chart is a static SVG render, not the real `lightweight-charts` integration.
- No real auth: the login form just delays 800ms and returns to the feed.
- The trending refresh button shows the spinning state but doesn't fetch.

## How to extend

Lift a JSX component out, edit the data fixtures, swap the placeholder views. Every Tailwind class here is a 1:1 transcription from the source — if you want pixel-fidelity in production, the components in `frontend/src/features/articles/components/` and `frontend/src/features/clusters/components/` are the canonical implementation.
