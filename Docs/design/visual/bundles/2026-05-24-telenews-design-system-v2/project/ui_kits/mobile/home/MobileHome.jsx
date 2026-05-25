/* eslint-disable */
// TeleNews mobile · Home (/) — page header, AI blog banner, category pills,
// trending carousel, content-type segmented, sort, article feed (1-col compact).

function MobileHome({ tweaks = {}, onArticleOpen, onClusterOpen }) {
  const heroStyle = tweaks.heroStyle ?? 'header';          // header | minimal-trending | bannerless
  const bannerStyle = tweaks.bannerStyle ?? 'inline';      // inline | compact | sticky
  const tabsStyle = tweaks.tabsStyle ?? 'scroll';          // scroll | grid

  const [category, setCategory] = React.useState(null);
  const [ctype, setCtype] = React.useState(null);
  const [stickyHit, setStickyHit] = React.useState(false);
  const scroller = React.useRef(null);

  React.useEffect(() => {
    const el = scroller.current;
    if (!el) return;
    const onScroll = () => setStickyHit(el.scrollTop > 8);
    el.addEventListener('scroll', onScroll, { passive: true });
    return () => el.removeEventListener('scroll', onScroll);
  }, []);

  // Bind ref onto MobileScreen's <main>. We do this by wrapping children and
  // grabbing the scrollable parent via DOM after mount.
  const wrapRef = React.useRef(null);
  React.useEffect(() => {
    if (!wrapRef.current) return;
    const main = wrapRef.current.closest('main');
    scroller.current = main;
  }, []);

  const visibleArticles = ARTICLES.filter((a) => {
    if (category && a.category !== category) return false;
    if (ctype && a.contentType !== ctype) return false;
    return true;
  });

  return (
    <div ref={wrapRef} className="pb-2">
      {/* Page header */}
      {heroStyle === 'header' && (
        <div className="px-4 pt-3 pb-2">
          <h1 className="text-xl font-bold tracking-tight">📡 투자 정보 피드</h1>
          <p className="mt-0.5 text-xs text-muted-foreground">뉴스·공시·리서치를 AI가 통합 분석해드립니다.</p>
        </div>
      )}
      {heroStyle === 'minimal-trending' && (
        <div className="px-4 pt-2 pb-1">
          <div className="text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">투자 정보 피드</div>
        </div>
      )}
      {heroStyle === 'bannerless' && (
        <div className="px-4 pt-4 pb-1">
          <h1 className="text-xl font-bold tracking-tight">📡 투자 정보 피드</h1>
        </div>
      )}

      {/* AI blog banner */}
      {bannerStyle !== 'sticky' && (
        <div className="px-4 pb-3">
          {bannerStyle === 'inline' ? (
            <a className="group flex items-center gap-3 rounded-xl bg-primary/5 ring-1 ring-primary/15 px-3 py-2.5 active:bg-primary/10 active:translate-y-px">
              <span className="grid place-items-center h-8 w-8 rounded-lg bg-primary/10 text-primary text-base">🤖</span>
              <div className="min-w-0 flex-1">
                <div className="text-[13px] font-semibold leading-snug truncate">AI 자율 에이전트 블로그</div>
                <div className="text-[11px] text-muted-foreground truncate">오늘의 클러스터 6건을 자동 분석한 글이 올라왔습니다.</div>
              </div>
              <LucideIcon name="ChevronRight" size={16} className="text-muted-foreground shrink-0" />
            </a>
          ) : (
            <a className="inline-flex items-center gap-1.5 h-7 px-2.5 rounded-full bg-primary/5 ring-1 ring-primary/15 text-[12px] font-medium text-primary">
              <span aria-hidden="true">🤖</span>
              AI 블로그 새 글 6
              <LucideIcon name="ChevronRight" size={12} />
            </a>
          )}
        </div>
      )}

      {/* Category tabs — horizontal pill scroll */}
      <CategoryPillRow current={category} onSelect={setCategory} variant={tabsStyle} />

      {/* Trending carousel */}
      <TrendingMobileCarousel category={category} onOpen={onClusterOpen} />

      {/* Sticky filter bar */}
      <div className={`sticky top-[52px] z-30 bg-background/95 backdrop-blur supports-[backdrop-filter]:bg-background/80 border-b ${stickyHit ? 'shadow-sm' : ''}`}>
        <div className="px-4 py-2 flex items-center gap-2">
          <div className="flex-1 min-w-0">
            <MobileSegmentedControl
              value={ctype}
              onChange={setCtype}
              options={[
                { id: null,         label: '전체' },
                { id: 'NEWS',       label: '뉴스',     emoji: '📰' },
                { id: 'DISCLOSURE', label: '공시',     emoji: '📋' },
                { id: 'RESEARCH',   label: '리서치',   emoji: '📊' },
              ]}
              size="sm"
            />
          </div>
          <button className="inline-flex items-center gap-1 h-7 px-2 rounded-md text-[11px] font-medium text-muted-foreground active:bg-muted active:translate-y-px">
            정렬·최신순
            <LucideIcon name="ChevronRight" size={12} className="rotate-90" />
          </button>
        </div>
      </div>

      {/* Feed list */}
      <ul className="px-4 pt-3 pb-6 flex flex-col gap-3">
        {visibleArticles.map((a) => (
          <li key={a.id}>
            <MobileArticleRow article={a} onClick={() => onArticleOpen?.(a)} />
          </li>
        ))}
        {visibleArticles.length === 0 && (
          <li className="flex flex-col items-center justify-center gap-1.5 py-10 text-xs text-muted-foreground">
            <LucideIcon name="Newspaper" size={20} className="opacity-50" />
            해당 조건에 맞는 콘텐츠가 없습니다
          </li>
        )}
      </ul>
    </div>
  );
}

// ─────────────────────────────────────────────────────────────
// CategoryPillRow — horizontal pill scroll with active centered
// ─────────────────────────────────────────────────────────────
function CategoryPillRow({ current, onSelect, variant = 'scroll' }) {
  const tabs = [
    { id: null, label: '전체' },
    { id: 'STOCK', label: '주식', emoji: '📈' },
    { id: 'ECONOMY', label: '경제', emoji: '💰' },
    { id: 'CRYPTO', label: '암호화폐', emoji: '₿' },
    { id: 'FOREX', label: '외환', emoji: '💱' },
    { id: 'TECH', label: 'IT/기술', emoji: '💻' },
    { id: 'STARTUP', label: '스타트업', emoji: '🚀' },
    { id: 'REAL_ESTATE', label: '부동산', emoji: '🏠' },
    { id: 'GLOBAL', label: '해외', emoji: '🌍' },
  ];
  const ref = React.useRef(null);
  const activeRef = React.useRef(null);
  React.useEffect(() => {
    if (!activeRef.current || !ref.current) return;
    const a = activeRef.current;
    const r = ref.current;
    const target = a.offsetLeft - r.clientWidth / 2 + a.clientWidth / 2;
    r.scrollTo({ left: Math.max(0, target), behavior: 'smooth' });
  }, [current]);

  return (
    <div className="relative">
      <div ref={ref} className="flex gap-1.5 overflow-x-auto px-4 pb-3 -mt-0.5 scrollbar-none" style={{scrollbarWidth: 'none'}}>
        {tabs.map((t) => {
          const on = current === t.id;
          return (
            <button
              key={t.id ?? 'all'}
              ref={on ? activeRef : null}
              onClick={() => onSelect(t.id)}
              className={`shrink-0 whitespace-nowrap inline-flex items-center gap-1 h-8 px-3 rounded-full text-[12px] font-medium border transition active:translate-y-px ${
                on
                  ? 'bg-foreground text-background border-foreground'
                  : 'bg-card text-foreground border-border active:bg-muted'
              }`}
            >
              {t.emoji && <span aria-hidden="true">{t.emoji}</span>}
              {t.label}
            </button>
          );
        })}
      </div>
      {/* fade edges */}
      <div className="pointer-events-none absolute right-0 top-0 h-full w-6 bg-gradient-to-l from-background to-transparent" />
      <div className="pointer-events-none absolute left-0 top-0 h-full w-3 bg-gradient-to-r from-background to-transparent" />
    </div>
  );
}

// ─────────────────────────────────────────────────────────────
// TrendingMobileCarousel — orange-gradient hero card containing
// horizontal-snap cluster mini cards. Mobile-first variant of
// the desktop trending grid.
// ─────────────────────────────────────────────────────────────
function TrendingMobileCarousel({ category, onOpen }) {
  const visible = (category ? TRENDING_CLUSTERS.filter(c => c.category === category) : TRENDING_CLUSTERS);
  if (visible.length === 0) return null;

  return (
    <section
      aria-labelledby="trending-heading-mobile"
      className="mx-4 mb-4 rounded-xl border bg-gradient-to-br from-orange-50/70 via-amber-50/40 to-rose-50/30 dark:from-orange-950/20 dark:via-amber-950/10 dark:to-rose-950/10"
    >
      <header className="flex items-center justify-between px-3 pt-3 pb-2">
        <div className="flex items-center gap-1.5">
          <span className="text-orange-500"><LucideIcon name="Flame" size={16} /></span>
          <h2 id="trending-heading-mobile" className="text-sm font-bold tracking-tight">지금 뜨는 이슈</h2>
          <span className="ml-1 rounded-full bg-orange-100 text-orange-700 dark:bg-orange-500/15 dark:text-orange-300 px-1.5 py-0.5 text-[10px] font-semibold tabular-nums">
            {visible.length}
          </span>
        </div>
        <button className="text-[11px] text-muted-foreground font-medium inline-flex items-center gap-0.5">
          전체보기 <LucideIcon name="ChevronRight" size={12} />
        </button>
      </header>
      <div className="flex gap-2.5 overflow-x-auto px-3 pb-3 snap-x snap-mandatory" style={{scrollbarWidth: 'none'}}>
        {visible.map((c) => (
          <button
            key={c.id}
            onClick={() => onOpen?.(c)}
            className="snap-start shrink-0 w-[244px] text-left rounded-xl bg-card ring-1 ring-foreground/10 px-3 py-3 active:translate-y-px"
          >
            <div className="flex items-start justify-between gap-2">
              <Badge variant="outline" className={`text-[10px] ${CATEGORY_COLOR[c.category] ?? ''}`}>
                {c.categoryLabel}
              </Badge>
              <span className="inline-flex items-center gap-0.5 text-[11px] text-muted-foreground tabular-nums">
                <span className="text-orange-500"><LucideIcon name="Flame" size={12} /></span>{c.score.toFixed(2)}
              </span>
            </div>
            <h3 className="mt-2 text-[14px] font-semibold leading-snug line-clamp-2">{c.title}</h3>
            <div className="mt-2 flex items-center gap-2 text-[11px] text-muted-foreground">
              <span className="inline-flex items-center gap-0.5"><LucideIcon name="Users" size={11}/><strong className="text-foreground tabular-nums">{c.memberCount}</strong>건</span>
              <span className="inline-flex items-center gap-0.5"><LucideIcon name="Newspaper" size={11}/><strong className="text-foreground tabular-nums">{c.sourceCount}</strong>개</span>
              {c.hasTrusted && <span className="inline-flex items-center gap-0.5 text-blue-600"><LucideIcon name="BadgeCheck" size={11}/>신뢰</span>}
            </div>
          </button>
        ))}
      </div>
    </section>
  );
}

// ─────────────────────────────────────────────────────────────
// MobileArticleRow — compact horizontal card: 84px thumb + content
// Keeps badge·title·summary·meta from the canonical ArticleCard
// but in the row form used by every Korean news app.
// ─────────────────────────────────────────────────────────────
function MobileArticleRow({ article, onClick }) {
  const cat = CATEGORY_MAP[article.category];
  const ct = CONTENT_TYPE_MAP[article.contentType];
  const sent = SENTIMENT_MAP[article.sentiment];
  return (
    <button
      onClick={onClick}
      className="group w-full text-left flex gap-3 rounded-xl bg-card ring-1 ring-foreground/10 p-2.5 active:translate-y-px active:shadow-sm"
    >
      <div className={`grid place-items-center h-20 w-20 shrink-0 rounded-lg bg-gradient-to-br ${cat.gradient}`}>
        <span className="text-2xl opacity-70">{cat.emoji}</span>
      </div>
      <div className="min-w-0 flex-1">
        <div className="flex items-center gap-1 flex-wrap">
          {article.contentType !== 'NEWS' && (
            <Badge variant="outline" className={`text-[10px] ${ct.color} ${ct.bg}`}>
              {ct.emoji} {ct.label}
            </Badge>
          )}
          <Badge variant="secondary" className="text-[10px]">{cat.emoji} {cat.label}</Badge>
          {article.importanceScore >= 0.85 && (
            <Badge variant="destructive" className="text-[10px]">
              <LucideIcon name="TrendingUp" size={10} className="mr-0.5"/>중요
            </Badge>
          )}
        </div>
        <h3 className="mt-1 text-[14px] font-semibold leading-snug line-clamp-2">{article.title}</h3>
        <div className="mt-1.5 flex items-center gap-2 text-[11px] text-muted-foreground">
          <span className="inline-flex items-center gap-0.5"><LucideIcon name="Clock" size={11}/>{article.publishedAt}</span>
          {article.auto && (
            <span className="inline-flex items-center gap-0.5 text-blue-500">
              <LucideIcon name="Zap" size={11}/>자동
            </span>
          )}
          <span className="ml-auto inline-flex items-center gap-0.5 tabular-nums">
            중요도 {Math.round(article.importanceScore * 100)}%
          </span>
        </div>
      </div>
    </button>
  );
}

window.MobileHome = MobileHome;
window.MobileArticleRow = MobileArticleRow;
