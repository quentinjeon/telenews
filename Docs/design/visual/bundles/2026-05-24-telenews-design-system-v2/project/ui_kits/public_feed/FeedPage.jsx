/* eslint-disable */
// FeedPage — main `/` route: category tabs, trending hero, content-type filter, sort, article grid.
// Source: frontend/src/app/page.tsx + ArticleList + ContentTypeFilter + SortSelector

function FeedPage({ category, onCategorySelect, onArticleClick, onClusterClick }) {
  const [contentType, setContentType] = React.useState(null);
  const [sort, setSort] = React.useState("latest");

  const visibleArticles = React.useMemo(() => {
    return ARTICLES.filter((a) => {
      if (category && a.category !== category) return false;
      if (contentType && a.contentType !== contentType) return false;
      return true;
    });
  }, [category, contentType]);

  return (
    <div className="mx-auto max-w-6xl px-4 py-6 sm:px-6 lg:px-8">
      <div className="mb-6">
        <h1 className="text-2xl font-bold tracking-tight text-foreground">📡 투자 정보 피드</h1>
        <p className="mt-1 text-sm text-muted-foreground">
          뉴스·공시·리서치를 AI가 통합 분석해드립니다.
        </p>
      </div>

      <CategoryTabs current={category} onSelect={onCategorySelect} />

      <div className="mt-4">
        <TrendingSection clusters={TRENDING_CLUSTERS} category={category} onClusterClick={onClusterClick} />
      </div>

      <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
        <ContentTypeFilter value={contentType} onChange={setContentType} />
        <SortSelector value={sort} onChange={setSort} />
      </div>

      <hr className="my-4 border-border" />

      <div className="grid gap-4 sm:grid-cols-1 md:grid-cols-2 lg:grid-cols-3">
        {visibleArticles.map((a) => (
          <ArticleCard key={a.id} article={a} onClick={() => onArticleClick(a)} />
        ))}
      </div>
      {visibleArticles.length === 0 && (
        <div className="flex flex-col items-center justify-center gap-2 py-16 text-sm text-muted-foreground">
          해당 조건에 맞는 콘텐츠가 없습니다
          <span className="text-xs">다른 카테고리나 콘텐츠 유형을 선택해보세요.</span>
        </div>
      )}
    </div>
  );
}

function CategoryTabs({ current, onSelect }) {
  const tabs = [
    { id: null,         label: "전체" },
    { id: "STOCK",      label: "📈 주식" },
    { id: "ECONOMY",    label: "💰 경제" },
    { id: "CRYPTO",     label: "₿ 암호화폐" },
    { id: "FOREX",      label: "💱 외환" },
    { id: "REAL_ESTATE",label: "🏠 부동산" },
    { id: "TECH",       label: "💻 IT/기술" },
    { id: "STARTUP",    label: "🚀 스타트업" },
    { id: "GLOBAL",     label: "🌍 해외" },
  ];
  return (
    <div className="flex items-center gap-1 overflow-x-auto border-b">
      {tabs.map((t) => (
        <button
          key={t.id ?? "all"}
          onClick={() => onSelect(t.id)}
          className={`whitespace-nowrap px-3 py-2 text-sm font-medium border-b-2 transition-colors ${
            current === t.id
              ? "border-primary text-foreground"
              : "border-transparent text-muted-foreground hover:text-foreground"
          }`}
        >
          {t.label}
        </button>
      ))}
    </div>
  );
}

function ContentTypeFilter({ value, onChange }) {
  const opts = [
    { id: null,         label: "전체" },
    { id: "NEWS",       label: "📰 뉴스" },
    { id: "DISCLOSURE", label: "📋 공시" },
    { id: "RESEARCH",   label: "📊 리서치" },
  ];
  return (
    <div className="flex rounded-md border bg-background p-0.5">
      {opts.map((o) => (
        <button
          key={o.id ?? "all"}
          onClick={() => onChange(o.id)}
          className={`px-2.5 py-1 text-xs font-medium transition ${
            value === o.id
              ? "rounded bg-primary text-primary-foreground"
              : "text-muted-foreground hover:text-foreground"
          }`}
        >
          {o.label}
        </button>
      ))}
    </div>
  );
}

function SortSelector({ value, onChange }) {
  const opts = [
    { value: "latest",    label: "최신순" },
    { value: "ranked",    label: "추천순" },
    { value: "popular",   label: "인기순" },
    { value: "important", label: "중요도순" },
  ];
  return (
    <div className="flex items-center gap-2">
      <span className="text-xs text-muted-foreground">정렬</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="h-8 rounded-md border bg-background px-2 text-xs font-medium text-foreground outline-none focus-visible:border-ring"
      >
        {opts.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
      </select>
    </div>
  );
}

window.FeedPage = FeedPage;
window.CategoryTabs = CategoryTabs;
