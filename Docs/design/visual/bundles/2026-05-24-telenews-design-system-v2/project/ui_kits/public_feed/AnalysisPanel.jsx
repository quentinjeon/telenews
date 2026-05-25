/* eslint-disable */
// AnalysisPanel — stock detail with candle chart + side news list + signal panel.
// Source: frontend/src/app/analysis/page.tsx (visual only — no real data)

function mulberry32(a) {
  return function () {
    a |= 0; a = (a + 0x6D2B79F5) | 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function FavoritesTabs() {
  const stocks = [
    { code: "005930", name: "삼성전자",   pct: +1.24, active: true },
    { code: "000660", name: "SK하이닉스", pct: +2.11 },
    { code: "005380", name: "현대차",     pct: -0.41 },
    { code: "035420", name: "NAVER",      pct: +0.87 },
    { code: "AAPL",   name: "Apple",      pct: +0.19 },
  ];
  return (
    <div className="mb-4 flex items-center gap-2 overflow-x-auto">
      {stocks.map((s) => (
        <button
          key={s.code}
          className={`flex items-center gap-2 whitespace-nowrap rounded-lg border px-3 py-1.5 text-sm transition ${
            s.active ? "border-primary/30 bg-primary/5" : "bg-card hover:bg-muted"
          }`}
        >
          <span className="font-medium">{s.name}</span>
          <span className="text-xs text-muted-foreground tabular-nums">{s.code}</span>
          <span className={`text-xs font-medium tabular-nums ${s.pct > 0 ? "text-red-500" : s.pct < 0 ? "text-blue-500" : "text-gray-500"}`}>
            {s.pct > 0 ? "+" : ""}{s.pct}%
          </span>
        </button>
      ))}
      <button className="flex items-center gap-1 whitespace-nowrap rounded-lg border border-dashed px-3 py-1.5 text-sm text-muted-foreground hover:bg-muted">
        <LucideIcon name="Plus" size={14} />종목 검색
      </button>
    </div>
  );
}

function CandlestickMock({ onDateClick, selected }) {
  const candles = React.useMemo(() => {
    const rng = mulberry32(7);
    let close = 66000;
    const out = [];
    for (let i = 0; i < 60; i++) {
      const open = close;
      close = Math.max(58000, Math.min(74000, open + (rng() - 0.5) * 1800));
      const high = Math.max(open, close) + rng() * 800;
      const low  = Math.min(open, close) - rng() * 800;
      const date = new Date(2026, 2, 1 + i).toISOString().slice(0, 10);
      out.push({ i, open, close, high, low, date, up: close >= open });
    }
    return out;
  }, []);

  const minPx = 56000, maxPx = 76000;
  const W = 900, H = 380, pad = { l: 8, r: 60, t: 24, b: 28 };
  const innerW = W - pad.l - pad.r;
  const innerH = H - pad.t - pad.b;
  const cw = innerW / candles.length;
  const yScale = (v) => pad.t + innerH - ((v - minPx) / (maxPx - minPx)) * innerH;
  const markers = [8, 16, 22, 31, 40, 48, 55];
  const sentColors = ["#22c55e", "#ef4444", "#6b7280", "#f59e0b"];

  return (
    <svg viewBox={`0 0 ${W} ${H}`} className="w-full h-full" preserveAspectRatio="none">
      {[60000, 64000, 68000, 72000].map((v) => (
        <g key={v}>
          <line x1={pad.l} x2={W - pad.r} y1={yScale(v)} y2={yScale(v)} stroke="rgb(235 235 235)" />
          <text x={W - pad.r + 4} y={yScale(v) + 3} fontSize="10" fill="rgb(141 141 141)" fontFamily="Geist Mono, monospace">
            {v.toLocaleString()}
          </text>
        </g>
      ))}
      {candles.map((c) => {
        const x = pad.l + c.i * cw + cw / 2;
        const bodyTop = yScale(Math.max(c.open, c.close));
        const bodyBot = yScale(Math.min(c.open, c.close));
        const color = c.up ? "#ef4444" : "#3b82f6";
        const isSel = c.date === selected;
        return (
          <g key={c.i} onClick={() => onDateClick?.(c.date)} style={{ cursor: "pointer" }}>
            {isSel && <rect x={x - cw / 2} y={pad.t} width={cw} height={innerH} fill="rgba(0,0,0,0.05)" />}
            <line x1={x} x2={x} y1={yScale(c.high)} y2={yScale(c.low)} stroke={color} strokeWidth="1" />
            <rect
              x={x - Math.max(1.5, cw * 0.32)}
              y={bodyTop}
              width={Math.max(3, cw * 0.64)}
              height={Math.max(1, bodyBot - bodyTop)}
              fill={color}
            />
          </g>
        );
      })}
      {markers.map((idx, k) => {
        const c = candles[idx];
        if (!c) return null;
        const x = pad.l + c.i * cw + cw / 2;
        return <circle key={idx} cx={x} cy={yScale(c.high) - 8} r="3" fill={sentColors[k % sentColors.length]} stroke="white" strokeWidth="1" />;
      })}
    </svg>
  );
}

function SignalPanel() {
  const agents = [
    { name: "NewsAgent",      score: 0.74, label: "강세" },
    { name: "ChartAgent",     score: 0.62, label: "약 강세" },
    { name: "PortfolioAgent", score: 0.41, label: "중립 매수" },
  ];
  return (
    <div className="mt-4 rounded-xl border bg-card p-5">
      <div className="mb-3 flex items-center justify-between">
        <h3 className="text-base font-bold">AI 투자 시그널</h3>
        <Badge variant="secondary">3개 에이전트 통합</Badge>
      </div>
      <div className="grid grid-cols-3 gap-4">
        {agents.map((a) => (
          <div key={a.name} className="rounded-lg border p-3">
            <div className="mb-2 flex items-center justify-between">
              <div className="text-xs text-muted-foreground">{a.name}</div>
              <span className="text-xs font-medium text-red-500">{a.label}</span>
            </div>
            <div className="h-2 w-full overflow-hidden rounded-full bg-muted">
              <div className="h-full bg-red-500/70" style={{ width: `${a.score * 100}%` }}></div>
            </div>
            <div className="mt-1.5 text-right text-xs tabular-nums text-muted-foreground">{(a.score * 100).toFixed(0)}점</div>
          </div>
        ))}
      </div>
      <div className="mt-4 flex items-center justify-between rounded-lg bg-primary/5 border border-primary/20 px-4 py-3">
        <div>
          <div className="text-xs text-muted-foreground">통합 시그널</div>
          <div className="text-base font-bold text-primary">강세 매수 · 신뢰도 68%</div>
        </div>
        <button className="inline-flex items-center gap-1 h-8 rounded-lg px-3 text-sm font-medium bg-primary text-primary-foreground active:translate-y-px">
          상세 보기 <LucideIcon name="ArrowRight" size={14} />
        </button>
      </div>
    </div>
  );
}

function NewsSidebar({ date }) {
  const items = [
    { ct: "RESEARCH",   title: "한국투자증권 — 목표가 8만원 상향, BUY",   time: "10:24" },
    { ct: "NEWS",       title: "메모리 가격 상승세 4분기 지속 전망",       time: "11:02" },
    { ct: "DISCLOSURE", title: "자기주식 취득 결과 보고서 (1.2조원)",      time: "13:45" },
    { ct: "NEWS",       title: "외국인 7거래일 연속 순매수 — 매집 강세",    time: "14:30" },
    { ct: "NEWS",       title: "HBM3E 양산 본격화 — 공급 부족 해소되나",   time: "15:18" },
  ];
  return (
    <aside className="w-[340px] shrink-0 rounded-xl border bg-card overflow-hidden flex flex-col" style={{ height: 380 }}>
      <div className="border-b px-4 py-3">
        <div className="text-xs text-muted-foreground">{date}</div>
        <div className="text-sm font-semibold">관련 뉴스 · 공시 · 리서치</div>
      </div>
      <div className="flex-1 overflow-y-auto divide-y">
        {items.map((item, i) => {
          const c = CONTENT_TYPE_MAP[item.ct];
          return (
            <div key={i} className="p-3 hover:bg-muted/40 transition-colors cursor-pointer">
              <div className="mb-1 flex items-center gap-2">
                <Badge variant="outline" className={`${c.color} ${c.bg}`}>{c.emoji} {c.label}</Badge>
                <span className="text-[11px] text-muted-foreground tabular-nums">{item.time}</span>
              </div>
              <div className="text-[13px] font-medium leading-snug">{item.title}</div>
            </div>
          );
        })}
      </div>
    </aside>
  );
}

function AnalysisPanel() {
  const [period, setPeriod] = React.useState("1M");
  const [selectedDate, setSelectedDate] = React.useState("2026-04-08");

  return (
    <div className="mx-auto max-w-7xl px-4 py-6">
      <div className="mb-6">
        <div className="flex items-center gap-2 mb-1">
          <span className="text-primary"><LucideIcon name="BarChart3" size={24} /></span>
          <h1 className="text-2xl font-bold">종목 분석</h1>
        </div>
        <p className="text-sm text-muted-foreground">
          종목별 차트 위에서 뉴스·공시·리서치를 한눈에 확인하세요
        </p>
      </div>

      <FavoritesTabs />

      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <h2 className="text-xl font-bold">삼성전자</h2>
          <span className="text-sm text-muted-foreground">005930</span>
          <div className="flex items-center gap-2">
            <span className="text-lg font-bold tabular-nums">68,400</span>
            <span className="inline-flex items-center gap-0.5 text-sm font-medium text-red-500 tabular-nums">
              <LucideIcon name="TrendingUp" size={16} />+1.24%
            </span>
          </div>
        </div>
        <div className="flex rounded-md border bg-background p-0.5">
          {["1D", "1W", "1M", "3M", "1Y"].map((p) => (
            <button
              key={p}
              onClick={() => setPeriod(p)}
              className={`px-2.5 py-1 text-xs font-medium transition ${
                period === p ? "rounded bg-primary text-primary-foreground" : "text-muted-foreground hover:text-foreground"
              }`}
            >
              {p}
            </button>
          ))}
        </div>
      </div>

      <div className="flex gap-4">
        <div className="min-w-0 flex-[3] rounded-xl border bg-card overflow-hidden" style={{ height: 380 }}>
          <CandlestickMock onDateClick={setSelectedDate} selected={selectedDate} />
        </div>
        <NewsSidebar date={selectedDate} />
      </div>

      <div className="mt-4 flex items-center gap-4 rounded-lg border bg-card px-4 py-2 text-[11px] text-muted-foreground">
        <span className="font-medium">차트 마커:</span>
        <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-green-500"></span>긍정</span>
        <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-red-500"></span>부정</span>
        <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-gray-500"></span>중립</span>
        <span className="inline-flex items-center gap-1"><span className="h-2.5 w-2.5 rounded-full bg-amber-500"></span>중요 공시</span>
        <span className="ml-2 text-muted-foreground/60">캔들 또는 마커를 클릭하면 해당 날짜의 뉴스를 확인할 수 있습니다</span>
      </div>

      <SignalPanel />
    </div>
  );
}

window.AnalysisPanel = AnalysisPanel;
