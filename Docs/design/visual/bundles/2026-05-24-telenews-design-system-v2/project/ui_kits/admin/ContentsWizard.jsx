/* eslint-disable */
// ContentsWizard — 2-Layer AI content generation wizard summary view
// Source: frontend/src/features/content/components/* (visual approximation)

function ContentsWizard() {
  const [step, setStep] = React.useState(2);
  const [format, setFormat] = React.useState("twitter");

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">콘텐츠 만들기</h1>
        <p className="mt-1 text-muted-foreground">선택한 기사를 2-Layer 파이프라인으로 정제 → 포맷 생성합니다.</p>
      </div>

      {/* Step indicator */}
      <div className="flex items-center gap-4">
        {[
          { n: 1, label: "기사 선택" },
          { n: 2, label: "정제 (Layer 1)" },
          { n: 3, label: "포맷 생성 (Layer 2)" },
        ].map((s, i) => (
          <React.Fragment key={s.n}>
            <button onClick={() => setStep(s.n)} className="flex items-center gap-2">
              <span className={`inline-flex h-7 w-7 items-center justify-center rounded-full text-xs font-bold ${
                step >= s.n ? "bg-primary text-primary-foreground" : "bg-muted text-muted-foreground"
              }`}>{s.n}</span>
              <span className={`text-sm font-medium ${step >= s.n ? "text-foreground" : "text-muted-foreground"}`}>{s.label}</span>
            </button>
            {i < 2 && <div className="h-px flex-1 bg-border" />}
          </React.Fragment>
        ))}
      </div>

      <div className="grid grid-cols-1 gap-4 lg:grid-cols-[1fr_360px]">
        {/* Left — refined context preview */}
        <div className="rounded-xl border bg-card p-5">
          <div className="mb-3 flex items-center gap-2">
            <span className="text-primary"><LucideIcon name="Sparkles" size={16}/></span>
            <h3 className="text-base font-bold">refined_context</h3>
            <Badge variant="outline" className="font-mono text-[10.5px]">qwen2.5:3b · JSON 모드</Badge>
          </div>
          <pre className="rounded-lg border bg-muted/30 p-3 text-[11.5px] leading-relaxed font-mono whitespace-pre-wrap overflow-x-auto">{`{
  "headline": "외국인 7거래일 연속 순매수 — 코스피 2,650 회복",
  "bullets": [
    "반도체·2차전지 업종 강세에 외국인 자금 복귀 지속",
    "환율 안정세가 외국인 자금 유입에 우호적 요인으로 작용",
    "단기 추가 모멘텀 형성 여부 주목"
  ],
  "stock_tickers": ["005930", "000660", "005380"],
  "sentiment": "POSITIVE",
  "importance": 0.87,
  "source_count": 8,
  "trust_score": 0.91
}`}</pre>

          <div className="mt-4 flex items-center gap-2">
            <button className="inline-flex items-center justify-center h-8 rounded-lg bg-primary px-3 text-sm font-medium text-primary-foreground active:translate-y-px">
              승인하고 다음 단계 <LucideIcon name="ArrowRight" size={14} className="ml-1"/>
            </button>
            <button className="inline-flex items-center justify-center h-8 rounded-lg border bg-background px-3 text-sm font-medium hover:bg-muted active:translate-y-px">재실행</button>
            <span className="ml-auto text-xs text-muted-foreground">실행 시간 22.4s</span>
          </div>
        </div>

        {/* Right — format selector */}
        <div className="rounded-xl border bg-card p-5">
          <h3 className="mb-3 text-base font-bold">출력 포맷</h3>
          <div className="grid grid-cols-2 gap-2">
            {[
              { k: "twitter",   l: "트위터 스레드", e: "🐦" },
              { k: "blog",      l: "블로그 포스트", e: "📝" },
              { k: "newsletter",l: "뉴스레터",      e: "✉️" },
              { k: "report",    l: "리포트",        e: "📄" },
            ].map((f) => (
              <button
                key={f.k}
                onClick={() => setFormat(f.k)}
                className={`flex items-center gap-2 rounded-lg border p-3 text-sm text-left transition ${
                  format === f.k ? "border-primary/40 bg-primary/5" : "hover:bg-muted"
                }`}
              >
                <span className="text-xl leading-none">{f.e}</span>
                <span className="font-medium">{f.l}</span>
              </button>
            ))}
          </div>

          <div className="mt-4 border-t pt-4 space-y-3 text-xs">
            <div className="flex items-center justify-between">
              <span className="text-muted-foreground">선택된 기사</span>
              <span className="font-medium tabular-nums">8건</span>
            </div>
            <div className="flex items-center justify-between">
              <span className="text-muted-foreground">활성 프롬프트</span>
              <span className="font-medium font-mono text-[11px]">tw_v3.refiner</span>
            </div>
            <div className="flex items-center justify-between">
              <span className="text-muted-foreground">생성 모드</span>
              <span className="font-medium">최신 N개 자동</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

window.ContentsWizard = ContentsWizard;
