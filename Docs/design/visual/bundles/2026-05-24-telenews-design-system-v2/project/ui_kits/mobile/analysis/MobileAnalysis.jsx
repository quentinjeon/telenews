/* eslint-disable */
// TeleNews mobile · Analysis (/analysis)
// — watchlist segmented + 종목 검색
// — compact stock header (name · code · price · change)
// — period segmented (1일·5일·1개월·6개월·연초·1년)
// — candlestick chart 320px with news-density dots
// — bottom-sheet peek showing news count (drag-up hint)
// — SignalPanel as 3 stacked AI agent cards

function MobileAnalysis({ tweaks = {} }) {
  const periodStyle = tweaks.periodStyle ?? 'segmented'; // segmented | wrap
  const [watchTab, setWatchTab] = React.useState('STOCK');
  const [period, setPeriod] = React.useState('1M');
  const [sheetExpanded, setSheetExpanded] = React.useState(false);

  return (
    <div className="pb-2">
      {/* Watchlist + search row */}
      <div className="px-4 pt-3 pb-2 flex items-center gap-2">
        <div className="flex-1 min-w-0">
          <MobileSegmentedControl
            value={watchTab}
            onChange={setWatchTab}
            options={[
              { id: 'STOCK',   label: '주식', emoji: '📈' },
              { id: 'CRYPTO',  label: '암호화폐', emoji: '₿' },
              { id: 'FOREX',   label: '외환', emoji: '💱' },
            ]}
            size="sm"
          />
        </div>
        <button className="inline-flex h-7 w-7 items-center justify-center rounded-md border text-muted-foreground active:bg-muted active:translate-y-px">
          <LucideIcon name="Search" size={14} />
        </button>
      </div>

      {/* Stock header */}
      <div className="mx-4 mt-2 rounded-xl bg-card ring-1 ring-foreground/10 p-3">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <div className="flex items-baseline gap-2">
              <h2 className="text-base font-bold tracking-tight truncate">삼성전자</h2>
              <span className="text-[11px] text-muted-foreground tabular-nums">005930</span>
            </div>
            <div className="mt-0.5 flex items-center gap-1 text-[11px] text-muted-foreground">
              <span>코스피</span><span>·</span>
              <span className="inline-flex items-center gap-0.5"><LucideIcon name="Users" size={11} />반도체</span>
            </div>
          </div>
          <div className="text-right">
            <div className="text-lg font-bold tabular-nums text-red-500">81,400원</div>
            <div className="text-[12px] tabular-nums text-red-500 font-semibold">+1,200 (+1.50%)</div>
          </div>
        </div>

        {/* Mini stats row */}
        <div className="mt-3 grid grid-cols-3 gap-2">
          <Stat k="거래량" v="14.2M" />
          <Stat k="시가총액" v="486조" />
          <Stat k="외국인" v="52.3%" />
        </div>
      </div>

      {/* Period selector */}
      <div className="px-4 mt-3">
        {periodStyle === 'segmented' ? (
          <MobileSegmentedControl
            value={period}
            onChange={setPeriod}
            options={[
              { id: '1D',  label: '1일' },
              { id: '5D',  label: '5일' },
              { id: '1M',  label: '1개월' },
              { id: '6M',  label: '6개월' },
              { id: 'YTD', label: '연초' },
              { id: '1Y',  label: '1년' },
            ]}
            size="sm"
          />
        ) : (
          <div className="flex flex-wrap gap-1.5">
            {['1일','5일','1개월','6개월','연초','1년'].map((p, i) => (
              <button key={p} className={`h-7 px-3 rounded-md border text-[11px] font-medium ${i===2 ? 'bg-primary text-primary-foreground border-primary' : 'bg-background border-border text-foreground'}`}>{p}</button>
            ))}
          </div>
        )}
      </div>

      {/* Candle chart mock */}
      <div className="mx-4 mt-3 rounded-xl bg-card ring-1 ring-foreground/10 overflow-hidden">
        <CandleChartMock />
        <div className="flex items-center justify-between px-3 py-2 border-t text-[11px] text-muted-foreground">
          <div className="flex items-center gap-2">
            <span className="inline-flex items-center gap-1">
              <span className="h-2.5 w-2.5 rounded-sm bg-red-500/80" />상승
            </span>
            <span className="inline-flex items-center gap-1">
              <span className="h-2.5 w-2.5 rounded-sm bg-blue-500/80" />하락
            </span>
          </div>
          <span className="inline-flex items-center gap-1">
            <span className="h-2 w-2 rounded-full bg-orange-500/80" />뉴스 발생 시점
          </span>
        </div>
      </div>

      {/* AI Signal — 3 stacked cards */}
      <div className="px-4 mt-3">
        <h3 className="text-[11px] font-semibold uppercase tracking-wider text-muted-foreground mb-2">AI 투자 시그널</h3>
        <div className="flex flex-col gap-2">
          <SignalCard
            icon="Newspaper"
            label="뉴스 에이전트"
            verdict="긍정"
            verdictClass="text-green-600 bg-green-50 dark:bg-green-500/10 dark:text-green-300"
            score={0.78}
            sub="자사주 매입·외국인 순매수 등 우호적 신호 8건"
          />
          <SignalCard
            icon="CandlestickChart"
            label="차트 에이전트"
            verdict="매수"
            verdictClass="text-red-500 bg-red-50 dark:bg-red-500/10 dark:text-red-300"
            score={0.71}
            sub="20일선 돌파 후 거래량 동반 상승 패턴 확인"
          />
          <SignalCard
            icon="BarChart3"
            label="포트폴리오 에이전트"
            verdict="유지"
            verdictClass="text-amber-600 bg-amber-50 dark:bg-amber-500/10 dark:text-amber-300"
            score={0.55}
            sub="섹터 비중 24% — 권장 범위 상단에 근접"
          />
        </div>

        {/* Combined */}
        <div className="mt-3 rounded-xl bg-primary/5 ring-1 ring-primary/15 p-3">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-1.5 text-[13px] font-bold text-primary">
              <span aria-hidden="true">🤖</span> 종합 시그널
            </div>
            <Badge variant="outline" className="text-[11px] bg-red-50 text-red-500 dark:bg-red-500/10 dark:text-red-300">매수 우위</Badge>
          </div>
          <div className="mt-2 text-[12px] text-muted-foreground leading-relaxed">
            3개 에이전트 모두 긍정·매수·유지 의견. 종합 점수 <strong className="text-foreground tabular-nums">0.68</strong> — 권장: 분할 매수 진입.
          </div>
        </div>
        <div className="h-32" />
      </div>

      {/* Bottom sheet — peek showing related news */}
      <MobileBottomSheet
        title="뉴스 (캔들 클릭 시 해당 날짜)"
        peek={sheetExpanded ? 'half' : 'peek'}
        action={
          <button
            onClick={() => setSheetExpanded((v) => !v)}
            className="inline-flex items-center gap-1 text-[11px] text-muted-foreground active:text-foreground"
          >
            {sheetExpanded ? '닫기' : '펼치기'}
            <LucideIcon name="ChevronRight" size={12} className={`transition-transform ${sheetExpanded ? '-rotate-90' : 'rotate-90'}`} />
          </button>
        }
      >
        <div className="text-[11px] text-muted-foreground mb-2">
          <span className="tabular-nums">{ARTICLES.length}</span>건 · 최근 7일
        </div>
        <ul className="flex flex-col gap-2">
          {ARTICLES.slice(0, sheetExpanded ? 5 : 2).map((a) => (
            <li key={a.id} className="flex items-start gap-2.5">
              <div className="mt-1 h-1.5 w-1.5 shrink-0 rounded-full bg-orange-500" />
              <div className="min-w-0">
                <div className="text-[13px] font-medium leading-snug line-clamp-2">{a.title}</div>
                <div className="mt-0.5 text-[11px] text-muted-foreground inline-flex items-center gap-2">
                  <span>{a.publishedAt}</span>
                  <span className={SENTIMENT_MAP[a.sentiment].color}>{SENTIMENT_MAP[a.sentiment].label}</span>
                </div>
              </div>
            </li>
          ))}
        </ul>
      </MobileBottomSheet>
    </div>
  );
}

function Stat({ k, v }) {
  return (
    <div>
      <div className="text-[10px] uppercase tracking-wider text-muted-foreground font-semibold">{k}</div>
      <div className="mt-0.5 text-[13px] font-semibold tabular-nums">{v}</div>
    </div>
  );
}

function SignalCard({ icon, label, verdict, verdictClass, score, sub }) {
  return (
    <div className="rounded-xl bg-card ring-1 ring-foreground/10 p-3">
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <span className="grid place-items-center h-7 w-7 rounded-lg bg-muted text-muted-foreground">
            <LucideIcon name={icon} size={14} />
          </span>
          <span className="text-[13px] font-semibold">{label}</span>
        </div>
        <span className={`inline-flex items-center h-5 px-2 rounded-full text-[10px] font-semibold ${verdictClass}`}>
          {verdict}
        </span>
      </div>
      <div className="mt-2 flex items-center gap-2">
        <div className="flex-1 h-1 rounded-full bg-muted overflow-hidden">
          <div className="h-full bg-primary" style={{width: `${Math.round(score * 100)}%`}} />
        </div>
        <span className="text-[11px] font-semibold tabular-nums">{Math.round(score * 100)}%</span>
      </div>
      <p className="mt-1.5 text-[11.5px] text-muted-foreground leading-snug">{sub}</p>
    </div>
  );
}

// ─────────────────────────────────────────────────────────────
// CandleChartMock — pure SVG candlesticks at 320px tall.
// Red = up (KR convention), Blue = down. Orange dots on news days.
// ─────────────────────────────────────────────────────────────
function CandleChartMock() {
  const W = 340;
  const H = 200;
  const candles = React.useMemo(() => {
    // deterministic walk
    const arr = [];
    let p = 78000;
    for (let i = 0; i < 24; i++) {
      const o = p;
      const drift = (Math.sin(i * 0.7) * 1200 + Math.cos(i * 0.4) * 800);
      const c = Math.round(o + drift);
      const hi = Math.max(o, c) + Math.round(Math.abs(Math.cos(i * 1.3)) * 600 + 200);
      const lo = Math.min(o, c) - Math.round(Math.abs(Math.sin(i * 1.1)) * 600 + 200);
      arr.push({ o, c, hi, lo });
      p = c;
    }
    return arr;
  }, []);
  const all = candles.flatMap((d) => [d.hi, d.lo]);
  const min = Math.min(...all);
  const max = Math.max(...all);
  const top = 16, bottom = H - 24;
  const y = (v) => top + (bottom - top) * (1 - (v - min) / (max - min));
  const cw = (W - 24) / candles.length;
  const newsIdx = [4, 9, 14, 18, 22];

  // y-axis gridlines
  const grids = [0, 0.25, 0.5, 0.75, 1].map((t) => min + (max - min) * t);

  return (
    <div className="px-2 pt-2 pb-1">
      <svg viewBox={`0 0 ${W} ${H}`} className="w-full" style={{height: 220}}>
        {/* grid */}
        {grids.map((g, i) => (
          <g key={i}>
            <line x1="12" x2={W - 12} y1={y(g)} y2={y(g)} stroke="currentColor" opacity="0.08" />
            <text x={W - 8} y={y(g) + 3} fontSize="9" textAnchor="end" fill="currentColor" opacity="0.5" style={{fontVariantNumeric: 'tabular-nums'}}>
              {Math.round(g).toLocaleString()}
            </text>
          </g>
        ))}
        {/* candles */}
        {candles.map((d, i) => {
          const x = 14 + i * cw + cw / 2;
          const up = d.c >= d.o;
          const color = up ? 'oklch(0.65 0.22 27)' : 'oklch(0.62 0.19 250)';
          const bodyTop = y(Math.max(d.o, d.c));
          const bodyH = Math.max(2, y(Math.min(d.o, d.c)) - bodyTop);
          return (
            <g key={i}>
              <line x1={x} x2={x} y1={y(d.hi)} y2={y(d.lo)} stroke={color} strokeWidth="1" />
              <rect x={x - cw / 2 + 1.5} y={bodyTop} width={cw - 3} height={bodyH} fill={color} rx="0.5" />
            </g>
          );
        })}
        {/* news dots */}
        {newsIdx.map((i) => {
          const x = 14 + i * cw + cw / 2;
          return (
            <g key={i}>
              <circle cx={x} cy={bottom + 8} r="3" fill="oklch(0.71 0.18 50)" />
            </g>
          );
        })}
      </svg>
    </div>
  );
}

window.MobileAnalysis = MobileAnalysis;
