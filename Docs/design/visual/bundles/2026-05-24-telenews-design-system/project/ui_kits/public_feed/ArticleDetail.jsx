/* eslint-disable */
// ArticleDetail — full article view: meta badges, hero image, AI summary, keywords, body, source link.
// Source: frontend/src/features/articles/components/ArticleDetail.tsx (simplified)

function ArticleDetail({ article, onBack }) {
  if (!article) return null;
  const cat  = CATEGORY_MAP[article.category];
  const ct   = CONTENT_TYPE_MAP[article.contentType];
  const sent = SENTIMENT_MAP[article.sentiment];

  return (
    <article className="mx-auto max-w-3xl px-4 py-6 sm:px-6 lg:px-8">
      {/* Back */}
      <button
        onClick={onBack}
        className="mb-4 inline-flex items-center gap-2 h-7 rounded-lg px-2.5 text-[0.8rem] font-medium text-muted-foreground hover:bg-muted hover:text-foreground transition-colors active:translate-y-px"
      >
        <LucideIcon name="ArrowLeft" size={14} />
        뉴스 목록
      </button>

      {/* Meta */}
      <div className="mb-4 flex flex-wrap items-center gap-2">
        {article.contentType !== "NEWS" && (
          <Badge variant="outline" className={`${ct.color} ${ct.bg}`}>
            {ct.emoji} {ct.label}
          </Badge>
        )}
        <Badge variant="secondary">{cat.emoji} {cat.label}</Badge>
        <Badge variant="outline" className={sent.color}>{sent.label}</Badge>
        {article.importanceScore >= 0.7 && (
          <Badge variant="destructive">
            <LucideIcon name="TrendingUp" size={12} className="mr-1" />중요
          </Badge>
        )}
      </div>

      <h1 className="mb-4 text-2xl sm:text-3xl font-bold leading-tight tracking-tight">
        {article.title}
      </h1>

      <div className="mb-6 flex items-center gap-4 text-sm text-muted-foreground">
        <span className="inline-flex items-center gap-1">
          <LucideIcon name="Clock" size={16} />{article.publishedAt}
        </span>
        {article.viewCount > 0 && (
          <span className="inline-flex items-center gap-1 tabular-nums">
            <LucideIcon name="Eye" size={16} />
            {article.viewCount.toLocaleString()}회 열람
          </span>
        )}
        <span className="tabular-nums">중요도 {Math.round(article.importanceScore * 100)}%</span>
      </div>

      <hr className="mb-6 border-border" />

      {/* Hero */}
      <div className={`relative mb-6 w-full rounded-xl bg-gradient-to-br ${cat.gradient} flex items-center justify-center`} style={{ minHeight: 280 }}>
        <span className="text-7xl opacity-70">{cat.emoji}</span>
      </div>

      {/* AI summary */}
      <div className="mb-6 rounded-xl border border-primary/20 bg-primary/5 p-5">
        <h2 className="mb-2 flex items-center gap-2 text-sm font-bold text-primary">🤖 AI 요약</h2>
        <p className="leading-relaxed text-foreground">{article.summary}</p>
      </div>

      {/* DART disclosure box */}
      {article.contentType === "DISCLOSURE" && article.disclosureDetail && (
        <div className="mb-6 rounded-xl border border-amber-200 bg-amber-50/50 p-5">
          <h2 className="mb-3 flex items-center gap-2 text-sm font-bold text-amber-700">
            <LucideIcon name="FileText" size={16} />공시 상세 정보
          </h2>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            <MetaItem label="공시 유형" value={article.disclosureDetail.disclosureType} />
            <MetaItem label="제출일자" value={article.disclosureDetail.filingDate} />
            <MetaItem label="대상 종목" value={`${article.disclosureDetail.stockName} (${article.disclosureDetail.stockCode})`} span={2} />
          </div>
        </div>
      )}

      {/* Research box */}
      {article.contentType === "RESEARCH" && article.researchDetail && (
        <div className="mb-6 rounded-xl border border-purple-200 bg-purple-50/50 p-5">
          <h2 className="mb-3 flex items-center gap-2 text-sm font-bold text-purple-700">📊 리서치 상세 정보</h2>
          <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
            <MetaItem label="증권사"   value={article.researchDetail.securitiesFirm} />
            <MetaItem label="애널리스트" value={article.researchDetail.analystName} />
            <MetaItem label="투자 의견" value={article.researchDetail.investmentOpinion} />
            <MetaItem label="목표가"    value={article.researchDetail.targetPrice?.toLocaleString() + "원"} />
            <MetaItem label="대상 종목" value={`${article.researchDetail.stockName} (${article.researchDetail.stockCode})`} span={2} />
          </div>
        </div>
      )}

      {/* Keywords */}
      {article.keywords?.length > 0 && (
        <div className="mb-6">
          <h3 className="mb-2 flex items-center gap-2 text-sm font-semibold text-muted-foreground">
            <LucideIcon name="Tag" size={16} />핵심 키워드
          </h3>
          <div className="flex flex-wrap gap-2">
            {article.keywords.map((kw) => (
              <Badge key={kw} variant="outline">#{kw}</Badge>
            ))}
          </div>
        </div>
      )}

      <hr className="mb-6 border-border" />

      <div className="mb-6">
        <h3 className="mb-3 text-sm font-semibold text-muted-foreground">📝 원본 메시지</h3>
        <div className="rounded-lg border bg-muted/30 p-5 space-y-3 leading-relaxed text-foreground/90 text-sm">
          <p>{article.summary}</p>
          <p>관련 종목의 거래량과 외국인 매매 동향이 함께 확인되고 있으며, 단기적으로는 추가 모멘텀 형성 여부를 지켜볼 필요가 있다는 분석이 나옵니다.</p>
          <p>한편, 동일 섹터 내 다른 종목들로도 영향이 확산되는 모습이 관찰됩니다.</p>
        </div>
      </div>

      <a
        href="#"
        className="mb-8 inline-flex items-center gap-2 rounded-lg border border-primary/30 bg-primary/5 px-4 py-2.5 text-sm font-medium text-primary transition-colors hover:bg-primary/10"
      >
        <LucideIcon name="ExternalLink" size={16} />원문 기사 보기
      </a>
    </article>
  );
}

function MetaItem({ label, value, span = 1 }) {
  return (
    <div className={span === 2 ? "sm:col-span-2" : ""}>
      <span className="text-xs text-muted-foreground">{label}</span>
      <p className="text-sm font-medium">{value}</p>
    </div>
  );
}

window.ArticleDetail = ArticleDetail;
