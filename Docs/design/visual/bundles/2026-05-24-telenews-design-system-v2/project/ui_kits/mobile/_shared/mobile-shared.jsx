/* eslint-disable */
// TeleNews mobile · shared chrome — MobileHeader, MobileBottomNav, MobileSegmentedControl,
// MobileBottomSheet, MobileScreen scaffold. Lifted from brand canon (README.md / colors_and_type.css).

// ─────────────────────────────────────────────────────────────
// MobileHeader · sticky 52px (-4px vs desktop 56) — left cluster
// (logo + small page-title) + right cluster (search · bell)
// Login is hidden on mobile in favor of BottomNav → /me
// ─────────────────────────────────────────────────────────────
function MobileHeader({ title, onMenu, onSearch, onBell, sub, dense = false }) {
  return (
    <header className={`sticky top-0 z-40 border-b bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/70`}>
      <div className={`flex ${dense ? 'h-12' : 'h-13'} items-center gap-2 px-3`} style={{height: dense ? 48 : 52}}>
        <button
          onClick={onMenu}
          aria-label="메뉴"
          className="inline-flex h-10 w-10 -ml-2 items-center justify-center rounded-lg text-muted-foreground active:bg-muted active:translate-y-px"
        >
          <LucideIcon name="Menu" size={20} />
        </button>
        <div className="flex items-center gap-1.5 min-w-0">
          <span aria-hidden="true">📡</span>
          {title ? (
            <span className="truncate text-[15px] font-bold tracking-tight">{title}</span>
          ) : (
            <span className="text-[15px] font-bold tracking-tight">TeleNews</span>
          )}
          {sub && <span className="ml-1 truncate text-xs text-muted-foreground">{sub}</span>}
        </div>
        <div className="ml-auto flex items-center">
          <button
            onClick={onSearch}
            aria-label="검색"
            className="inline-flex h-10 w-10 items-center justify-center rounded-lg text-muted-foreground active:bg-muted active:translate-y-px"
          >
            <LucideIcon name="Search" size={20} />
          </button>
          <button
            onClick={onBell}
            aria-label="알림"
            className="relative inline-flex h-10 w-10 items-center justify-center rounded-lg text-muted-foreground active:bg-muted active:translate-y-px"
          >
            <LucideIcon name="Bell" size={20} />
            <span className="absolute top-2 right-2 h-1.5 w-1.5 rounded-full bg-orange-500" />
          </button>
        </div>
      </div>
    </header>
  );
}

// ─────────────────────────────────────────────────────────────
// MobileBottomNav · fixed 56px nav with safe-area, 4 tabs
// Tabs are nouns (3rd-person product voice): 홈 · 분석 · 블로그 · 마이
// Active uses text-foreground; inactive text-muted-foreground.
// ─────────────────────────────────────────────────────────────
function MobileBottomNav({ active, onSelect }) {
  const items = [
    { id: 'home',     label: '홈',     icon: 'Rss' },
    { id: 'analysis', label: '분석',   icon: 'CandlestickChart' },
    { id: 'blog',     label: '블로그', icon: 'FileText' },
    { id: 'me',       label: '마이',   icon: 'User' },
  ];
  return (
    <nav className="sticky bottom-0 z-30 border-t bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/70" style={{paddingBottom: 'env(safe-area-inset-bottom, 0)'}}>
      <ul className="grid grid-cols-4">
        {items.map((it) => {
          const on = active === it.id;
          return (
            <li key={it.id}>
              <button
                onClick={() => onSelect?.(it.id)}
                className={`flex h-14 w-full flex-col items-center justify-center gap-0.5 active:bg-muted active:translate-y-px ${on ? 'text-foreground' : 'text-muted-foreground'}`}
              >
                <LucideIcon name={it.icon} size={20} strokeWidth={on ? 2.2 : 1.8} />
                <span className={`text-[11px] ${on ? 'font-semibold' : 'font-medium'}`}>{it.label}</span>
              </button>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}

// ─────────────────────────────────────────────────────────────
// MobileSegmentedControl · iOS-style segmented inside rounded-md
// border container, height 32, equal width segments
// Used for content-type filter, period selector, watchlist tabs
// ─────────────────────────────────────────────────────────────
function MobileSegmentedControl({ value, onChange, options, size = 'md' }) {
  const h = size === 'sm' ? 'h-7' : 'h-8';
  const txt = size === 'sm' ? 'text-[11px]' : 'text-xs';
  return (
    <div className={`flex rounded-md border bg-muted/40 p-0.5 ${h}`}>
      {options.map((o) => {
        const on = value === o.id;
        return (
          <button
            key={o.id ?? 'all'}
            onClick={() => onChange(o.id)}
            className={`flex-1 inline-flex items-center justify-center gap-1 rounded-[6px] px-1 ${txt} font-medium whitespace-nowrap transition ${
              on
                ? 'bg-background text-foreground shadow-sm ring-1 ring-foreground/10'
                : 'text-muted-foreground active:text-foreground'
            }`}
          >
            {o.emoji && <span aria-hidden="true">{o.emoji}</span>}
            {o.label}
          </button>
        );
      })}
    </div>
  );
}

// ─────────────────────────────────────────────────────────────
// MobileBottomSheet · static preview component (peek at bottom,
// drag-handle, header, scrollable body). Open prop controls height.
// ─────────────────────────────────────────────────────────────
function MobileBottomSheet({ title, action, children, peek = 'peek' }) {
  // peek: 'peek' (96px tall preview) | 'half' (60% of parent) | 'full' (calc-aware full)
  const h = peek === 'full' ? 'calc(100% - 56px)' : peek === 'half' ? '58%' : 132;
  return (
    <div
      className="absolute left-0 right-0 bottom-0 z-20 rounded-t-[18px] bg-card text-card-foreground ring-1 ring-foreground/10 shadow-[0_-8px_24px_rgba(0,0,0,0.08)]"
      style={{ height: h }}
    >
      <div className="flex flex-col h-full">
        <div className="flex justify-center pt-2 pb-1">
          <div className="h-1 w-9 rounded-full bg-foreground/20" />
        </div>
        <div className="flex items-center justify-between px-4 pb-2">
          <div className="text-sm font-bold tracking-tight">{title}</div>
          {action}
        </div>
        <div className="flex-1 overflow-auto px-4 pb-4">{children}</div>
      </div>
    </div>
  );
}

// ─────────────────────────────────────────────────────────────
// MobileScreen · the inner content area inside an IOSDevice frame.
// Provides app background, header slot, scrollable body, bottom-nav slot.
// ─────────────────────────────────────────────────────────────
function MobileScreen({ header, children, bottom, dark, padTop = 44 }) {
  // padTop accounts for iOS status bar height inside the device frame.
  return (
    <div className={`relative flex h-full flex-col ${dark ? 'dark bg-background' : 'bg-background'} text-foreground`}>
      <div style={{ height: padTop }} aria-hidden="true" />
      {header}
      <main className="flex-1 overflow-auto relative">{children}</main>
      {bottom}
      {/* Home-indicator gutter so content doesn't sit under it */}
      <div style={{ height: 34 }} aria-hidden="true" />
    </div>
  );
}

// ─────────────────────────────────────────────────────────────
// Small reusables: Pill, KpiTile, MiniChip
// ─────────────────────────────────────────────────────────────
function Pill({ children, className = '', onClick, active }) {
  return (
    <button
      onClick={onClick}
      className={`whitespace-nowrap inline-flex items-center gap-1 h-8 px-3 rounded-full text-xs font-medium border transition active:translate-y-px ${
        active
          ? 'bg-primary text-primary-foreground border-primary'
          : 'bg-background text-foreground border-border active:bg-muted'
      } ${className}`}
    >
      {children}
    </button>
  );
}

function KpiTile({ label, value, sub, accent }) {
  return (
    <div className="rounded-xl bg-card ring-1 ring-foreground/10 p-3">
      <div className="text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">{label}</div>
      <div className={`mt-1 text-lg font-bold tabular-nums ${accent ?? ''}`}>{value}</div>
      {sub && <div className="text-[11px] text-muted-foreground mt-0.5">{sub}</div>}
    </div>
  );
}

Object.assign(window, {
  MobileHeader, MobileBottomNav, MobileSegmentedControl, MobileBottomSheet, MobileScreen,
  Pill, KpiTile,
});
