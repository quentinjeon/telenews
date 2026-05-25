/* eslint-disable */
// ArticleCard — feed grid card with thumbnail, badges, title, summary, keywords, footer.
// Source: frontend/src/features/articles/components/ArticleCard.tsx

function ArticleCard({ article, onClick }) {
  const cat = CATEGORY_MAP[article.category];
  const ct  = CONTENT_TYPE_MAP[article.contentType];
  const sent = SENTIMENT_MAP[article.sentiment];

  return (
    <button
      type="button"
      onClick={onClick}
      className="group text-left flex flex-col gap-4 overflow-hidden rounded-xl bg-card py-0 text-sm text-card-foreground ring-1 ring-foreground/10 transition-all hover:shadow-md hover:-translate-y-0.5 cursor-pointer"
    >
      {/* Thumb placeholder — gradient + emoji */}
      <div className={`flex h-44 w-full items-center justify-center bg-gradient-to-br ${cat.gradient}`}>
        <span className="text-4xl opacity-60">{cat.emoji}</span>
      </div>

      <div className="px-4">
        <div className="mb-2 flex items-center gap-2 flex-wrap">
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

        <h3 className="mb-1.5 line-clamp-2 text-base font-bold leading-snug text-card-foreground group-hover:text-primary transition-colors">
          {article.title}
        </h3>
        <p className="line-clamp-2 text-sm leading-relaxed text-muted-foreground">
          {article.summary}
        </p>

        {article.keywords?.length > 0 && (
          <div className="mt-2 flex flex-wrap gap-1">
            {article.keywords.slice(0, 4).map((kw) => (
              <span key={kw} className="rounded-full bg-muted px-2 py-0.5 text-xs text-muted-foreground">
                #{kw}
              </span>
            ))}
          </div>
        )}
      </div>

      <div className="flex items-center justify-between px-4 pb-3 pt-0 text-xs text-muted-foreground">
        <div className="flex items-center gap-2">
          <span className="inline-flex items-center gap-1">
            <LucideIcon name="Clock" size={12} />
            {article.publishedAt}
          </span>
          {article.auto && (
            <span className="inline-flex items-center gap-0.5 text-blue-500">
              <LucideIcon name="Zap" size={12} />자동
            </span>
          )}
        </div>
        <div className="flex items-center gap-2">
          {article.viewCount > 0 && (
            <span className="inline-flex items-center gap-0.5 tabular-nums">
              <LucideIcon name="Eye" size={12} />
              {article.viewCount.toLocaleString()}
            </span>
          )}
          <span className="font-medium tabular-nums">
            중요도 {Math.round(article.importanceScore * 100)}%
          </span>
        </div>
      </div>
    </button>
  );
}

function Badge({ children, variant = "default", className = "" }) {
  const variants = {
    default:     "bg-primary text-primary-foreground",
    secondary:   "bg-secondary text-secondary-foreground",
    outline:     "border border-border text-foreground",
    destructive: "bg-destructive/10 text-destructive",
  };
  return (
    <span
      className={`inline-flex h-5 items-center justify-center gap-1 overflow-hidden rounded-full px-2 py-0.5 text-xs font-medium whitespace-nowrap ${variants[variant]} ${className}`}
    >
      {children}
    </span>
  );
}

window.ArticleCard = ArticleCard;
window.Badge = Badge;
