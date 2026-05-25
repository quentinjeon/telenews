/* eslint-disable */
// TeleNews mobile · Article Detail (/articles/[id])
// — sticky transparent→solid header with title on scroll
// — hero with category gradient
// — meta · AI summary · body · keywords (wrap)
// — floating "원문 기사 보기" FAB at bottom-right

function MobileArticleDetail({ article, onBack, tweaks = {} }) {
  const summaryDefault = tweaks.summaryDefault ?? 'expanded'; // expanded | collapsed
  const ctaStyle = tweaks.ctaStyle ?? 'fab'; // fab | inline

  const a = article ?? ARTICLES[1];
  const cat = CATEGORY_MAP[a.category];
  const ct = CONTENT_TYPE_MAP[a.contentType];
  const sent = SENTIMENT_MAP[a.sentiment];

  const [open, setOpen] = React.useState(summaryDefault === 'expanded');
  const [solid, setSolid] = React.useState(false);
  const wrapRef = React.useRef(null);

  React.useEffect(() => {
    if (!wrapRef.current) return;
    const main = wrapRef.current.closest('main');
    if (!main) return;
    const onScroll = () => setSolid(main.scrollTop > 120);
    main.addEventListener('scroll', onScroll, { passive: true });
    return () => main.removeEventListener('scroll', onScroll);
  }, []);

  return (
    <div ref={wrapRef} className="relative">
      {/* Sticky back header — transparent until scroll, then solid w/ title */}
      <div className={`sticky top-0 z-30 transition-colors ${solid ? 'bg-background/95 backdrop-blur border-b' : 'bg-transparent'}`}>
        <div className="flex items-center gap-1 h-12 px-2">
          <button
            onClick={onBack}
            aria-label="뒤로"
            className={`inline-flex h-10 w-10 items-center justify-center rounded-lg active:translate-y-px ${solid ? 'text-foreground' : 'text-foreground bg-card/70 ring-1 ring-foreground/10 backdrop-blur'}`}
          >
            <LucideIcon name="ArrowLeft" size={20} />
          </button>
          {solid && (
            <div className="min-w-0 flex-1 px-1">
              <div className="truncate text-[13px] font-semibold">{a.title}</div>
            </div>
          )}
          <button
            aria-label="공유"
            className={`ml-auto inline-flex h-10 w-10 items-center justify-center rounded-lg active:translate-y-px ${solid ? 'text-muted-foreground' : 'text-foreground bg-card/70 ring-1 ring-foreground/10 backdrop-blur'}`}
          >
            <LucideIcon name="ExternalLink" size={18} />
          </button>
        </div>
      </div>

      {/* Hero */}
      <div className={`relative -mt-12 w-full bg-gradient-to-br ${cat.gradient} flex items-center justify-center`} style={{ height: 220 }}>
        <span className="text-6xl opacity-70">{cat.emoji}</span>
        {/* fade to background */}
        <div className="absolute inset-x-0 bottom-0 h-12 bg-gradient-to-b from-transparent to-background" />
      </div>

      <div className="px-4 -mt-3">
        {/* Meta badges */}
        <div className="flex flex-wrap items-center gap-1.5">
          {a.contentType !== 'NEWS' && (
            <Badge variant="outline" className={`text-[10px] ${ct.color} ${ct.bg}`}>
              {ct.emoji} {ct.label}
            </Badge>
          )}
          <Badge variant="secondary" className="text-[10px]">{cat.emoji} {cat.label}</Badge>
          <Badge variant="outline" className={`text-[10px] ${sent.color}`}>{sent.label}</Badge>
          {a.importanceScore >= 0.7 && (
            <Badge variant="destructive" className="text-[10px]">
              <LucideIcon name="TrendingUp" size={10} className="mr-0.5"/>중요
            </Badge>
          )}
        </div>

        <h1 className="mt-3 text-[22px] font-bold leading-tight tracking-tight">{a.title}</h1>

        <div className="mt-2 flex items-center gap-3 text-[11px] text-muted-foreground">
          <span className="inline-flex items-center gap-1"><LucideIcon name="Clock" size={12} />{a.publishedAt}</span>
          {a.viewCount > 0 && (
            <span className="inline-flex items-center gap-1 tabular-nums"><LucideIcon name="Eye" size={12} />{a.viewCount.toLocaleString()}회</span>
          )}
          <span className="tabular-nums">중요도 {Math.round(a.importanceScore * 100)}%</span>
        </div>

        <hr className="my-4 border-border" />

        {/* AI summary card (collapsible) */}
        <div className="rounded-xl border border-primary/20 bg-primary/5 p-4">
          <button onClick={() => setOpen((v) => !v)} className="flex w-full items-center justify-between gap-2 text-left">
            <h2 className="flex items-center gap-1.5 text-[13px] font-bold text-primary">
              <span aria-hidden="true">🤖</span> AI 요약
            </h2>
            <LucideIcon name="ChevronRight" size={16} className={`text-primary transition-transform ${open ? 'rotate-90' : ''}`} />
          </button>
          {open && (
            <p className="mt-2 text-[14px] leading-relaxed text-foreground">{a.summary}</p>
          )}
        </div>

        {/* DART disclosure box */}
        {a.contentType === 'DISCLOSURE' && a.disclosureDetail && (
          <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50/60 dark:border-amber-900/40 dark:bg-amber-900/10 p-4">
            <h2 className="flex items-center gap-1.5 text-[13px] font-bold text-amber-700 dark:text-amber-300">
              <LucideIcon name="FileText" size={14} />공시 상세 정보
            </h2>
            <dl className="mt-2 grid grid-cols-1 gap-1.5 text-[12px]">
              <Row k="공시 유형" v={a.disclosureDetail.disclosureType} />
              <Row k="제출일자" v={a.disclosureDetail.filingDate} />
              <Row k="대상 종목" v={`${a.disclosureDetail.stockName} (${a.disclosureDetail.stockCode})`} />
            </dl>
          </div>
        )}

        {/* Body prose */}
        <div className="mt-5 text-[14px] leading-[1.75] text-foreground space-y-3">
          <p>{a.summary}</p>
          <p>관련 종목의 거래량과 외국인 매매 동향이 함께 확인되고 있으며, 단기적으로는 추가 모멘텀 형성 여부를 지켜볼 필요가 있다는 분석이 나옵니다.</p>
          <p>한편, 동일 섹터 내 다른 종목들로도 영향이 확산되는 모습이 관찰됩니다. 외국인 자금의 누적 순매수 규모는 최근 5거래일 기준 약 1조 8천억 원에 달합니다.</p>
        </div>

        {/* Keywords wrap */}
        {a.keywords?.length > 0 && (
          <div className="mt-5">
            <h3 className="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
              <LucideIcon name="Tag" size={12} />핵심 키워드
            </h3>
            <div className="mt-2 flex flex-wrap gap-1.5">
              {a.keywords.map((kw) => (
                <span key={kw} className="rounded-full bg-muted px-2.5 py-1 text-[12px] text-muted-foreground">#{kw}</span>
              ))}
            </div>
          </div>
        )}

        {/* Impact section preview */}
        <div className="mt-6 rounded-xl bg-card ring-1 ring-foreground/10 p-4">
          <h3 className="flex items-center gap-1.5 text-[13px] font-bold">
            <span aria-hidden="true">📈</span>종목 임팩트 분석
          </h3>
          <div className="mt-3 flex items-baseline justify-between">
            <div>
              <div className="text-[11px] text-muted-foreground">코스피</div>
              <div className="text-lg font-bold tabular-nums">2,651.34</div>
            </div>
            <div className="text-red-500 text-sm font-semibold tabular-nums">+0.84%</div>
          </div>
          <MiniSparkline className="mt-2 h-12 w-full" up />
          <div className="mt-2 text-[11px] text-muted-foreground">최근 6일 · 뉴스 발행 시점이 차트에 표시됩니다</div>
        </div>

        {ctaStyle === 'inline' && (
          <a className="mt-6 inline-flex w-full items-center justify-center gap-1.5 rounded-lg border border-primary/30 bg-primary/5 px-4 py-3 text-[14px] font-medium text-primary active:translate-y-px">
            <LucideIcon name="ExternalLink" size={14} />원문 기사 보기
          </a>
        )}

        <div className="h-24" />
      </div>

      {/* Floating CTA */}
      {ctaStyle === 'fab' && (
        <div className="sticky bottom-3 z-30 flex justify-center px-4 pointer-events-none">
          <a className="pointer-events-auto inline-flex items-center gap-1.5 rounded-full bg-primary text-primary-foreground px-4 py-2.5 text-[13px] font-semibold shadow-lg active:translate-y-px">
            <LucideIcon name="ExternalLink" size={14} />원문 기사 보기
          </a>
        </div>
      )}
    </div>
  );
}

function Row({ k, v }) {
  return (
    <div className="flex items-baseline gap-2">
      <dt className="w-20 shrink-0 text-[11px] text-muted-foreground">{k}</dt>
      <dd className="text-[12px] font-medium">{v}</dd>
    </div>
  );
}

function MiniSparkline({ className = '', up = true }) {
  // Hand-drawn polyline placeholder. No real data, but visually on-brand:
  // single 1.5px stroke in stock-up red / down blue.
  const stroke = up ? 'oklch(0.65 0.22 27)' : 'oklch(0.62 0.19 250)';
  const pts = up
    ? '0,38 18,32 36,34 54,28 72,22 90,26 108,18 126,14 144,8 162,12'
    : '0,8 18,12 36,10 54,16 72,18 90,22 108,28 126,30 144,32 162,38';
  return (
    <svg viewBox="0 0 162 44" preserveAspectRatio="none" className={className}>
      <polyline points={pts} fill="none" stroke={stroke} strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" />
      {/* news dots */}
      <circle cx="36" cy={up ? 34 : 10} r="2.5" fill={stroke} opacity="0.5" />
      <circle cx="90" cy={up ? 26 : 22} r="2.5" fill={stroke} opacity="0.5" />
      <circle cx="144" cy={up ? 8 : 32} r="2.5" fill={stroke} opacity="0.5" />
    </svg>
  );
}

window.MobileArticleDetail = MobileArticleDetail;
window.MiniSparkline = MiniSparkline;
