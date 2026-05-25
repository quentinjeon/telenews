/* eslint-disable */
// CurationQueue — admin review queue with article rows + actions
// Source: frontend/src/app/(admin)/dashboard/curation/page.tsx (visual approximation)

function CurationQueue() {
  const [filter, setFilter] = React.useState("REVIEW_PENDING");
  const counts = {
    REVIEW_PENDING: 18,
    IN_REVIEW: 4,
    PUBLISHED: 412,
    AUTO_PUBLISHED: 286,
    REJECTED: 12,
    ON_HOLD: 3,
  };
  const labels = {
    REVIEW_PENDING:  { label: "검토 대기",  color: "text-amber-600",   bg: "bg-amber-100" },
    IN_REVIEW:       { label: "검토 중",    color: "text-purple-600",  bg: "bg-purple-100" },
    PUBLISHED:       { label: "발행됨",     color: "text-green-700",   bg: "bg-green-100" },
    AUTO_PUBLISHED:  { label: "자동 발행",  color: "text-emerald-600", bg: "bg-emerald-100" },
    REJECTED:        { label: "반려됨",     color: "text-red-600",     bg: "bg-red-100" },
    ON_HOLD:         { label: "보류",       color: "text-orange-600",  bg: "bg-orange-100" },
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">콘텐츠 큐레이션</h1>
        <p className="mt-1 text-muted-foreground">AI 요약된 기사를 검토하고 발행 워크플로우를 관리합니다.</p>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        {Object.entries(labels).map(([key, info]) => (
          <button
            key={key}
            onClick={() => setFilter(key)}
            className={`inline-flex items-center gap-2 rounded-lg border px-3 py-1.5 text-sm transition ${
              filter === key ? "border-primary/40 bg-primary/5" : "hover:bg-muted"
            }`}
          >
            <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10.5px] font-medium ${info.bg} ${info.color}`}>
              {info.label}
            </span>
            <span className="text-xs font-medium tabular-nums text-muted-foreground">{counts[key]}</span>
          </button>
        ))}
      </div>

      <div className="overflow-hidden rounded-xl bg-card ring-1 ring-foreground/10">
        <div className="grid grid-cols-[2fr_120px_110px_100px_180px] items-center border-b bg-muted/30 px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          <div>기사</div><div>카테고리</div><div>감성</div><div>중요도</div><div className="text-right">액션</div>
        </div>
        {[
          { t: "코스피 2,650 회복 — 외국인 7거래일 연속 순매수",       c: "STOCK",   s: "POSITIVE", i: 0.87 },
          { t: "삼성전자, 1.2조 자사주 매입 결정",                      c: "STOCK",   s: "POSITIVE", i: 0.92, ct: "DISCLOSURE" },
          { t: "환율 1,420원선 등락 — 미국 관세 발표 앞두고 변동성 확대", c: "FOREX",   s: "NEGATIVE", i: 0.68 },
          { t: "비트코인 7만 5천 달러 돌파 — ETF 자금 유입 지속",       c: "CRYPTO",  s: "POSITIVE", i: 0.74 },
          { t: "오픈AI, 한국 데이터센터 1조 투자 발표",                 c: "TECH",    s: "POSITIVE", i: 0.81 },
          { t: "현대차 — 목표가 32만원 상향, BUY 유지",                c: "STOCK",   s: "POSITIVE", i: 0.71, ct: "RESEARCH" },
          { t: "엔비디아 실적 컨센서스 상회 — 시간외 +6%",              c: "GLOBAL",  s: "POSITIVE", i: 0.79 },
          { t: "4월 소비자물가 2.1% — 기준금리 인하 시점 논쟁",         c: "ECONOMY", s: "NEUTRAL",  i: 0.66 },
        ].map((row, i) => {
          const cat = CATEGORY_MAP[row.c];
          const sent = SENTIMENT_MAP[row.s];
          const ct = row.ct ? CONTENT_TYPE_MAP[row.ct] : null;
          return (
            <div key={i} className="grid grid-cols-[2fr_120px_110px_100px_180px] items-center border-b px-4 py-3 last:border-0 hover:bg-muted/30 transition-colors">
              <div className="pr-4">
                <div className="flex items-center gap-2">
                  {ct && <Badge variant="outline" className={`${ct.color} ${ct.bg}`}>{ct.emoji} {ct.label}</Badge>}
                  <span className="text-sm font-medium leading-snug line-clamp-1">{row.t}</span>
                </div>
                <div className="mt-1 text-[11px] text-muted-foreground">한국경제 · 3시간 전</div>
              </div>
              <Badge variant="secondary">{cat.emoji} {cat.label}</Badge>
              <span className={`text-sm font-medium ${sent.color}`}>{sent.label}</span>
              <span className="text-sm font-medium tabular-nums">{Math.round(row.i * 100)}%</span>
              <div className="flex items-center justify-end gap-2">
                <button className="inline-flex items-center justify-center h-7 rounded-md bg-primary px-2.5 text-[0.8rem] font-medium text-primary-foreground active:translate-y-px">발행</button>
                <button className="inline-flex items-center justify-center h-7 rounded-md border bg-background px-2.5 text-[0.8rem] font-medium hover:bg-muted active:translate-y-px">보류</button>
                <button className="inline-flex items-center justify-center h-7 rounded-md bg-destructive/10 px-2.5 text-[0.8rem] font-medium text-destructive hover:bg-destructive/20 active:translate-y-px">반려</button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

window.CurationQueue = CurationQueue;
