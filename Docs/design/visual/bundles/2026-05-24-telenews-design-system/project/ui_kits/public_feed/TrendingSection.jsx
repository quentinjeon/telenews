/* eslint-disable */
// TrendingSection — orange-gradient hero with cluster grid + window selector.
// Source: frontend/src/features/clusters/components/TrendingClustersSection.tsx
//         frontend/src/features/clusters/components/TrendingClusterCard.tsx

function TrendingSection({ clusters, category, onClusterClick }) {
  const [windowHours, setWindowHours] = React.useState(12);
  const [isRefreshing, setIsRefreshing] = React.useState(false);
  const visible = category ? clusters.filter(c => c.category === category) : clusters;

  const refresh = () => {
    setIsRefreshing(true);
    setTimeout(() => setIsRefreshing(false), 900);
  };

  return (
    <section
      aria-labelledby="trending-heading"
      className="mb-6 rounded-xl border bg-gradient-to-br from-orange-50/60 via-amber-50/40 to-rose-50/30 p-4"
    >
      <header className="mb-3 flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <span className="text-orange-500"><LucideIcon name="Flame" size={20} /></span>
          <h2 id="trending-heading" className="text-base font-bold text-foreground">
            지금 뜨는 이슈
            {category && (
              <span className="ml-2 text-sm font-medium text-muted-foreground">
                · {CATEGORY_MAP[category].label}
              </span>
            )}
          </h2>
          {visible.length > 0 && (
            <span className="rounded-full bg-orange-100 px-2 py-0.5 text-[11px] font-semibold text-orange-700">
              {visible.length}
            </span>
          )}
        </div>

        <div className="flex items-center gap-1">
          <div className="flex rounded-md border bg-background p-0.5">
            {[6, 12, 24].map((h) => (
              <button
                key={h}
                onClick={() => setWindowHours(h)}
                className={`px-2 py-0.5 text-xs font-medium transition ${
                  windowHours === h
                    ? "rounded bg-primary text-primary-foreground"
                    : "text-muted-foreground hover:text-foreground"
                }`}
              >
                {h}시간
              </button>
            ))}
          </div>
          <button
            onClick={refresh}
            aria-label="새로고침"
            className="inline-flex h-7 w-7 items-center justify-center rounded-lg text-muted-foreground hover:bg-muted hover:text-foreground transition-colors"
          >
            <LucideIcon name="RefreshCw" size={14} className={isRefreshing ? "animate-spin" : ""} />
          </button>
        </div>
      </header>

      {visible.length === 0 ? (
        <div className="flex h-24 flex-col items-center justify-center gap-1 text-center text-sm text-muted-foreground">
          <LucideIcon name="TrendingUp" size={20} className="opacity-60" />
          최근 {windowHours}시간 내 활성 클러스터가 없습니다.
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {visible.map((c) => (
            <TrendingClusterCard key={c.id} cluster={c} onClick={() => onClusterClick?.(c)} />
          ))}
        </div>
      )}
    </section>
  );
}

function TrendingClusterCard({ cluster, onClick }) {
  const colorClass = CATEGORY_COLOR[cluster.category] ?? "bg-gray-100 text-gray-700 border-gray-200";

  return (
    <div
      role="button"
      tabIndex={0}
      onClick={onClick}
      onKeyDown={(e) => { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); onClick?.(); } }}
      className="group flex cursor-pointer flex-col rounded-xl border bg-card p-4 shadow-sm transition hover:shadow-md hover:border-primary/30 min-h-[180px]"
    >
      <div className="flex items-start justify-between gap-2">
        <Badge variant="outline" className={`text-xs font-medium ${colorClass}`}>
          {cluster.categoryLabel}
        </Badge>
        <div className="flex items-center gap-1 text-xs text-muted-foreground">
          <span className="text-orange-500"><LucideIcon name="Flame" size={14} /></span>
          <span className="font-medium tabular-nums">{cluster.score.toFixed(2)}</span>
        </div>
      </div>

      <h3 className="mt-2 line-clamp-2 text-base font-semibold leading-snug text-card-foreground group-hover:text-primary">
        {cluster.title}
      </h3>

      <p className="mt-1.5 line-clamp-2 text-xs text-muted-foreground">{cluster.summary}</p>

      <div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-muted-foreground">
        <span className="inline-flex items-center gap-1">
          <LucideIcon name="Users" size={14} />
          <strong className="text-foreground">{cluster.memberCount}</strong>건
        </span>
        <span className="inline-flex items-center gap-1">
          <LucideIcon name="Newspaper" size={14} />
          <strong className="text-foreground">{cluster.sourceCount}</strong>개 소스
        </span>
        {cluster.hasTrusted && (
          <span className="inline-flex items-center gap-1 text-blue-600">
            <LucideIcon name="BadgeCheck" size={14} />신뢰 매체
          </span>
        )}
      </div>

      <div className="mt-auto pt-2 flex items-center justify-between text-[11px] text-muted-foreground">
        <span className="truncate">{cluster.topSources.slice(0, 3).join(" · ")}</span>
        <span className="inline-flex items-center gap-0.5 whitespace-nowrap">
          {cluster.updatedAt}
          <span className="opacity-0 transition group-hover:translate-x-0.5 group-hover:opacity-100">
            <LucideIcon name="ChevronRight" size={14} />
          </span>
        </span>
      </div>
    </div>
  );
}

window.TrendingSection = TrendingSection;
window.TrendingClusterCard = TrendingClusterCard;
