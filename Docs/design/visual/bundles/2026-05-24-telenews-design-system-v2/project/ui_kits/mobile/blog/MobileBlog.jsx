/* eslint-disable */
// TeleNews mobile · Blog (/blog and /blog/[trace_id])
// — list: 1-column cards with thumb + 2-line title + meta
// — detail: title hero + prose body + related cluster chips

const BLOG_POSTS = [
  {
    id: 'b1',
    title: '외국인 7거래일 연속 순매수 — 코스피 2,650 회복의 이면',
    excerpt: '반도체·2차전지 업종을 중심으로 한 외국인 자금 복귀의 배경과, 단기 추가 모멘텀이 이어질지 여부를 클러스터 23건과 함께 살펴봅니다.',
    category: 'STOCK',
    categoryLabel: '주식',
    publishedAt: '2시간 전',
    readMin: 6,
    auto: true,
    clusters: 23,
  },
  {
    id: 'b2',
    title: '비트코인 ETF 자금, 3주 연속 순유입 — 알트코인 동반 강세',
    excerpt: '현물 ETF 누적 유입이 사상 최고 수준에 근접한 가운데 알트코인까지 강세 흐름이 확산. 기관 매수세의 지속성을 5개 매체 분석으로 점검합니다.',
    category: 'CRYPTO',
    categoryLabel: '암호화폐',
    publishedAt: '5시간 전',
    readMin: 4,
    auto: true,
    clusters: 14,
  },
  {
    id: 'b3',
    title: '오픈AI 한국 데이터센터 1조 투자 — 수혜주는 어디인가',
    excerpt: '서울 리전 신설로 인프라·전력·냉각 종목 동반 강세. 정부 정책 매칭 여부에 따른 추가 모멘텀까지 4개 시나리오로 정리합니다.',
    category: 'TECH',
    categoryLabel: 'IT/기술',
    publishedAt: '1일 전',
    readMin: 7,
    auto: false,
    clusters: 11,
  },
  {
    id: 'b4',
    title: '4월 CPI 2.1% — 한은 인하 시점이 7월·8월로 갈리는 이유',
    excerpt: '물가 둔화 흐름은 확인됐지만 채권시장 기대치는 엇갈리는 모습. 5개 보고서를 비교해 인하 시점 시나리오를 정리했습니다.',
    category: 'ECONOMY',
    categoryLabel: '경제',
    publishedAt: '1일 전',
    readMin: 5,
    auto: true,
    clusters: 9,
  },
];

function MobileBlogList({ onOpen, tweaks = {} }) {
  return (
    <div className="pb-6">
      <div className="px-4 pt-3 pb-2">
        <h1 className="text-xl font-bold tracking-tight">✨ AI 자율 에이전트 블로그</h1>
        <p className="mt-0.5 text-xs text-muted-foreground">매일 발생한 클러스터를 AI가 자동으로 분석해 작성한 글을 모아 보여드립니다.</p>
      </div>

      {/* Mode switch */}
      <div className="px-4 pb-2">
        <MobileSegmentedControl
          value={'all'}
          onChange={() => {}}
          options={[
            { id: 'all',   label: '전체' },
            { id: 'auto',  label: '자동 발행', emoji: '⚡' },
            { id: 'pick',  label: '에디터 픽' },
          ]}
          size="sm"
        />
      </div>

      <ul className="px-4 pt-1 flex flex-col gap-3">
        {BLOG_POSTS.map((p) => {
          const cat = CATEGORY_MAP[p.category];
          return (
            <li key={p.id}>
              <button
                onClick={() => onOpen?.(p)}
                className="group w-full text-left rounded-xl bg-card ring-1 ring-foreground/10 overflow-hidden active:translate-y-px active:shadow-sm"
              >
                <div className={`relative h-32 w-full bg-gradient-to-br ${cat.gradient} grid place-items-center`}>
                  <span className="text-5xl opacity-60">{cat.emoji}</span>
                  <div className="absolute top-2 left-2 flex items-center gap-1">
                    <Badge variant="outline" className={`text-[10px] bg-card/80 backdrop-blur ${CATEGORY_COLOR[p.category] ?? ''}`}>
                      {p.categoryLabel}
                    </Badge>
                    {p.auto && (
                      <Badge variant="outline" className="text-[10px] bg-card/80 backdrop-blur text-blue-600">
                        <LucideIcon name="Zap" size={10} className="mr-0.5" />자동
                      </Badge>
                    )}
                  </div>
                </div>
                <div className="p-3">
                  <h3 className="text-[15px] font-semibold leading-snug line-clamp-2">{p.title}</h3>
                  <p className="mt-1 text-[12px] leading-relaxed text-muted-foreground line-clamp-2">{p.excerpt}</p>
                  <div className="mt-2 flex items-center gap-2 text-[11px] text-muted-foreground">
                    <span className="inline-flex items-center gap-1"><LucideIcon name="Clock" size={11} />{p.publishedAt}</span>
                    <span>·</span>
                    <span className="tabular-nums">{p.readMin}분 분량</span>
                    <span className="ml-auto inline-flex items-center gap-0.5">
                      <LucideIcon name="Network" size={11} />
                      <span className="tabular-nums">{p.clusters}</span>건 클러스터
                    </span>
                  </div>
                </div>
              </button>
            </li>
          );
        })}
      </ul>
    </div>
  );
}

function MobileBlogDetail({ post, onBack }) {
  const p = post ?? BLOG_POSTS[0];
  const cat = CATEGORY_MAP[p.category];
  return (
    <div className="pb-6">
      <div className="sticky top-0 z-30 bg-background/95 backdrop-blur border-b">
        <div className="flex items-center h-12 px-2">
          <button
            onClick={onBack}
            aria-label="뒤로"
            className="inline-flex h-10 w-10 items-center justify-center rounded-lg text-foreground active:translate-y-px"
          >
            <LucideIcon name="ArrowLeft" size={20} />
          </button>
          <div className="text-[12px] font-semibold text-muted-foreground">블로그</div>
        </div>
      </div>

      <div className="px-4 pt-3">
        <div className="flex items-center gap-1.5">
          <Badge variant="outline" className={`text-[10px] ${CATEGORY_COLOR[p.category] ?? ''}`}>{p.categoryLabel}</Badge>
          {p.auto && (
            <Badge variant="outline" className="text-[10px] text-blue-600">
              <LucideIcon name="Zap" size={10} className="mr-0.5" />자동 발행
            </Badge>
          )}
        </div>
        <h1 className="mt-2 text-[20px] font-bold leading-tight tracking-tight">{p.title}</h1>
        <div className="mt-2 flex items-center gap-2 text-[11px] text-muted-foreground">
          <span className="inline-flex items-center gap-1"><LucideIcon name="Clock" size={11} />{p.publishedAt}</span>
          <span>·</span>
          <span className="tabular-nums">{p.readMin}분 분량</span>
          <span>·</span>
          <span className="inline-flex items-center gap-0.5"><LucideIcon name="Eye" size={11}/>1,402회</span>
        </div>

        <div className={`mt-4 h-40 w-full rounded-xl bg-gradient-to-br ${cat.gradient} grid place-items-center`}>
          <span className="text-6xl opacity-70">{cat.emoji}</span>
        </div>

        <div className="mt-5 text-[15px] leading-[1.85] space-y-4">
          <p>{p.excerpt}</p>
          <h2 className="text-base font-bold tracking-tight pt-2">1. 외국인 자금이 돌아온 진짜 이유</h2>
          <p>최근 5거래일 누적 순매수 규모는 약 1조 8천억 원에 달합니다. 환율 안정세와 함께 반도체 업황 회복 시그널이 외국인 복귀에 우호적으로 작용했다는 분석이 다수 매체에서 확인됩니다.</p>
          <h2 className="text-base font-bold tracking-tight pt-2">2. 단기 추가 모멘텀 — 어디까지 보는가</h2>
          <p>증권가는 2,700선 돌파 시점에 대해 의견이 갈리는 모습입니다. 한국투자증권은 2분기 내, 키움증권은 3분기 진입 후를 예상하며, 단기 변동성 구간이 길어질 가능성에 무게를 둡니다.</p>
        </div>

        <div className="mt-6 rounded-xl bg-muted/40 ring-1 ring-foreground/5 p-4">
          <div className="text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">관련 클러스터</div>
          <div className="mt-2 flex flex-wrap gap-1.5">
            {TRENDING_CLUSTERS.slice(0, 4).map((c) => (
              <a key={c.id} className="inline-flex items-center gap-1 h-7 px-2.5 rounded-full bg-background ring-1 ring-foreground/10 text-[11px] font-medium">
                <span className="text-orange-500"><LucideIcon name="Flame" size={11} /></span>
                <span className="tabular-nums">{c.score.toFixed(1)}</span>
                <span className="truncate max-w-[140px]">{c.title}</span>
              </a>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

window.MobileBlogList = MobileBlogList;
window.MobileBlogDetail = MobileBlogDetail;
window.BLOG_POSTS = BLOG_POSTS;
