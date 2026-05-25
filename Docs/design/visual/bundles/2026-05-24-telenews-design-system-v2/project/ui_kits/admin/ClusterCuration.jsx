/* eslint-disable */
// ClusterCuration — 검토 대기 / 자동 발행 / 발행됨 클러스터 카드 그리드
// Source: frontend/src/app/(admin)/dashboard/clusters/page.tsx (visual approximation)

function ClusterCuration() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">클러스터 큐레이션</h1>
        <p className="mt-1 text-muted-foreground">bge-m3 임베딩 기반 클러스터를 검토하고 발행 워크플로우로 관리합니다.</p>
      </div>

      <div className="flex flex-wrap items-center gap-2">
        {[
          { k: "REVIEW",   label: "검토 대기",  n: 6,  bg: "bg-amber-100 text-amber-700" },
          { k: "AUTO",     label: "자동 발행",  n: 12, bg: "bg-emerald-100 text-emerald-700" },
          { k: "PUBLISHED",label: "발행됨",     n: 84, bg: "bg-green-100 text-green-700" },
          { k: "REJECTED", label: "반려",       n: 3,  bg: "bg-red-100 text-red-700" },
        ].map((t, i) => (
          <button key={t.k} className={`inline-flex items-center gap-2 rounded-lg border px-3 py-1.5 text-sm transition ${i === 0 ? "border-primary/40 bg-primary/5" : "hover:bg-muted"}`}>
            <span className={`inline-flex items-center rounded-full px-2 py-0.5 text-[10.5px] font-medium ${t.bg}`}>{t.label}</span>
            <span className="text-xs font-medium tabular-nums text-muted-foreground">{t.n}</span>
          </button>
        ))}
        <span className="ml-auto text-xs text-muted-foreground">트렌딩 윈도우</span>
        <div className="flex rounded-md border bg-background p-0.5">
          {["6시간", "12시간", "24시간"].map((h, i) => (
            <button key={h} className={`px-2 py-0.5 text-xs font-medium transition ${i === 1 ? "rounded bg-primary text-primary-foreground" : "text-muted-foreground hover:text-foreground"}`}>{h}</button>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        {TRENDING_CLUSTERS.slice(0, 6).map((c) => (
          <ClusterReviewCard key={c.id} cluster={c} />
        ))}
      </div>
    </div>
  );
}

function ClusterReviewCard({ cluster }) {
  const cls = CATEGORY_COLOR[cluster.category] ?? "bg-gray-100 text-gray-700 border-gray-200";
  return (
    <div className="flex flex-col rounded-xl border bg-card p-4 shadow-sm">
      <div className="flex items-start justify-between gap-2">
        <Badge variant="outline" className={`text-xs font-medium ${cls}`}>{cluster.categoryLabel}</Badge>
        <div className="flex items-center gap-1 text-xs text-muted-foreground">
          <span className="text-orange-500"><LucideIcon name="Flame" size={14}/></span>
          <span className="font-medium tabular-nums">{cluster.score.toFixed(2)}</span>
        </div>
      </div>
      <h3 className="mt-2 line-clamp-2 text-base font-semibold leading-snug">{cluster.title}</h3>
      <p className="mt-1.5 line-clamp-2 text-xs text-muted-foreground">{cluster.summary}</p>
      <div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-muted-foreground">
        <span className="inline-flex items-center gap-1"><LucideIcon name="Users" size={14}/><strong className="text-foreground">{cluster.memberCount}</strong>건</span>
        <span className="inline-flex items-center gap-1"><LucideIcon name="Newspaper" size={14}/><strong className="text-foreground">{cluster.sourceCount}</strong>개 소스</span>
        {cluster.hasTrusted && (
          <span className="inline-flex items-center gap-1 text-blue-600">
            <LucideIcon name="BadgeCheck" size={14}/>신뢰 매체
          </span>
        )}
      </div>
      <div className="mt-3 flex items-center gap-2 border-t pt-3">
        <button className="inline-flex items-center justify-center h-7 rounded-md bg-primary px-3 text-[0.8rem] font-medium text-primary-foreground active:translate-y-px">발행</button>
        <button className="inline-flex items-center justify-center h-7 rounded-md border bg-background px-3 text-[0.8rem] font-medium hover:bg-muted active:translate-y-px">멤버 보기</button>
        <button className="ml-auto inline-flex items-center justify-center h-7 rounded-md bg-destructive/10 px-3 text-[0.8rem] font-medium text-destructive hover:bg-destructive/20 active:translate-y-px">반려</button>
      </div>
    </div>
  );
}

window.ClusterCuration = ClusterCuration;
