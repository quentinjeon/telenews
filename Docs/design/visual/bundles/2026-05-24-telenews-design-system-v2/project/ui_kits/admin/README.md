# Admin UI kit

The operator surface of TeleNews — `/dashboard/*` routes.

## What's in here

| File | Purpose | Maps to source |
|---|---|---|
| `index.html` | Tailwind + React shell that picks an admin page by sidebar selection | `app/(admin)/layout.tsx` |
| `AdminShell.jsx` | Same brand header + 224px admin sidebar with 10 nav items + back-to-feed / logout | `app/(admin)/layout.tsx` |
| `AdminDashboard.jsx` | 4 stat cards + recent channels + system status panel | `app/(admin)/dashboard/page.tsx` |
| `CurationQueue.jsx` | Filter chips (workflow status) + tabular article queue with publish/hold/reject actions | `app/(admin)/dashboard/curation/page.tsx` + curation features |
| `ClusterCuration.jsx` | Same trending cluster cards as the reader feed, but with admin actions | `app/(admin)/dashboard/clusters/page.tsx` |
| `ContentsWizard.jsx` | 2-Layer wizard step indicator + refined-context JSON preview + format selector | `features/content/components/*` |

## What works

- Click a sidebar item → routes between the four implemented pages
- Click a status chip in `CurationQueue` → filters
- Click a step in `ContentsWizard` → switches step
- Click a format card → updates selection

## What's faked

- Auth: the shell pretends `admin` is logged in. There is no protected route in the kit.
- Data: same hand-written fixtures from `_shared/data.jsx` as the public feed.
- Actions (publish / 반려 / 보류) don't mutate anything; they're visual.
- Six of the ten admin nav items are placeholders (`Settings` icon + reference to source path).

## Cross-link

`Header` brand and the sidebar `뉴스 피드로 돌아가기` button link to `../public_feed/index.html` for round-tripping between operator and reader.
