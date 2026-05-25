/* eslint-disable */
// TeleNews mobile · Me (/me)
// — account state header (avatar · 로그인 안내)
// — 2x2 dashboard tile grid
// — 관심종목 → watchlist cards (table converted to card list)
// — 결정 기록 entries · 포트폴리오 진입 row

const WATCHLIST = [
  { code: '005930', name: '삼성전자', price: 81400, chg: 1.50, news: 12, signal: '매수' },
  { code: '000660', name: 'SK하이닉스', price: 224500, chg: 2.84, news: 9,  signal: '매수' },
  { code: '005380', name: '현대차', price: 296500, chg: -0.61, news: 7, signal: '유지' },
  { code: '035420', name: 'NAVER', price: 188900, chg: 0.74, news: 5, signal: '유지' },
];

const DECISIONS = [
  { id: 'd1', code: '005930', name: '삼성전자', action: '매수', qty: 12, at: '2026-05-22', verdict: '진행 중' },
  { id: 'd2', code: '373220', name: 'LG에너지솔루션', action: '관망', qty: 0,  at: '2026-05-19', verdict: '종료' },
];

function MobileMe({ tweaks = {} }) {
  return (
    <div className="pb-8">
      {/* Account row */}
      <div className="px-4 pt-4 pb-3 flex items-center gap-3">
        <div className="grid place-items-center h-12 w-12 rounded-full bg-primary text-primary-foreground text-base font-semibold">
          JE
        </div>
        <div className="min-w-0 flex-1">
          <div className="text-[15px] font-semibold">투자자 · jeon</div>
          <div className="text-[11px] text-muted-foreground">jeon@telenews.kr · TeleNews 가입 14일째</div>
        </div>
        <button aria-label="설정" className="inline-flex h-10 w-10 items-center justify-center rounded-lg text-muted-foreground active:bg-muted active:translate-y-px">
          <LucideIcon name="Settings" size={18} />
        </button>
      </div>

      {/* Dashboard tiles */}
      <div className="px-4">
        <div className="grid grid-cols-2 gap-2">
          <KpiTile label="관심 종목" value="8" sub="신규 시그널 3건" />
          <KpiTile label="이번 주 결정" value="5" sub="진행 중 2 · 종료 3" />
          <KpiTile label="포트폴리오" value="₩1,284만" sub="평가손익 +2.4%" accent="text-red-500" />
          <KpiTile label="안 읽은 알림" value="12" sub="중요 4 · 일반 8" />
        </div>
      </div>

      {/* Watchlist */}
      <section className="mt-5">
        <header className="px-4 mb-2 flex items-center justify-between">
          <h2 className="text-sm font-bold tracking-tight">관심 종목</h2>
          <button className="text-[11px] text-muted-foreground inline-flex items-center gap-0.5">
            관리 <LucideIcon name="ChevronRight" size={12} />
          </button>
        </header>
        <ul className="px-4 flex flex-col gap-2">
          {WATCHLIST.map((s) => {
            const up = s.chg >= 0;
            return (
              <li key={s.code}>
                <button className="group w-full text-left flex items-center gap-3 rounded-xl bg-card ring-1 ring-foreground/10 px-3 py-2.5 active:translate-y-px">
                  <div className="grid place-items-center h-10 w-10 rounded-lg bg-muted text-foreground text-[13px] font-bold tracking-tight">
                    {s.name.slice(0, 1)}
                  </div>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-baseline gap-1.5">
                      <span className="text-[14px] font-semibold truncate">{s.name}</span>
                      <span className="text-[10px] text-muted-foreground tabular-nums">{s.code}</span>
                    </div>
                    <div className="mt-0.5 flex items-center gap-2 text-[11px] text-muted-foreground">
                      <span className="inline-flex items-center gap-0.5">
                        <LucideIcon name="Newspaper" size={11}/>
                        <span className="tabular-nums">{s.news}</span>건 뉴스
                      </span>
                      <Badge variant="outline" className={`text-[10px] ${s.signal === '매수' ? 'text-red-500 border-red-200' : 'text-amber-600 border-amber-200'}`}>
                        AI · {s.signal}
                      </Badge>
                    </div>
                  </div>
                  <div className="text-right shrink-0">
                    <div className={`text-[13px] font-bold tabular-nums ${up ? 'text-red-500' : 'text-blue-500'}`}>
                      {s.price.toLocaleString()}원
                    </div>
                    <div className={`text-[11px] font-semibold tabular-nums ${up ? 'text-red-500' : 'text-blue-500'}`}>
                      {up ? '+' : ''}{s.chg.toFixed(2)}%
                    </div>
                  </div>
                </button>
              </li>
            );
          })}
        </ul>
      </section>

      {/* Decisions */}
      <section className="mt-5">
        <header className="px-4 mb-2 flex items-center justify-between">
          <h2 className="text-sm font-bold tracking-tight">결정 기록</h2>
          <button className="text-[11px] text-muted-foreground inline-flex items-center gap-0.5">
            전체보기 <LucideIcon name="ChevronRight" size={12} />
          </button>
        </header>
        <ul className="px-4 flex flex-col gap-2">
          {DECISIONS.map((d) => (
            <li key={d.id} className="rounded-xl bg-card ring-1 ring-foreground/10 px-3 py-2.5">
              <div className="flex items-start justify-between gap-2">
                <div className="min-w-0">
                  <div className="flex items-baseline gap-1.5">
                    <span className="text-[14px] font-semibold truncate">{d.name}</span>
                    <span className="text-[10px] text-muted-foreground tabular-nums">{d.code}</span>
                  </div>
                  <div className="mt-0.5 text-[11px] text-muted-foreground">
                    {d.at} · <span className="tabular-nums">{d.qty}</span>주
                  </div>
                </div>
                <div className="text-right">
                  <Badge variant="outline" className={`text-[10px] ${d.action === '매수' ? 'text-red-500 border-red-200' : 'text-muted-foreground'}`}>
                    {d.action}
                  </Badge>
                  <div className="mt-1 text-[11px] text-muted-foreground">{d.verdict}</div>
                </div>
              </div>
            </li>
          ))}
        </ul>
      </section>

      {/* Portfolio entry */}
      <section className="mt-5 px-4">
        <a className="flex items-center gap-3 rounded-xl bg-card ring-1 ring-foreground/10 px-3 py-3 active:translate-y-px">
          <span className="grid place-items-center h-9 w-9 rounded-lg bg-muted text-foreground">
            <LucideIcon name="BarChart3" size={16} />
          </span>
          <div className="min-w-0 flex-1">
            <div className="text-[14px] font-semibold">포트폴리오 진입</div>
            <div className="text-[11px] text-muted-foreground">잔액·종목별 평가·실현 손익을 확인해주세요.</div>
          </div>
          <LucideIcon name="ChevronRight" size={16} className="text-muted-foreground" />
        </a>
      </section>

      {/* Footer (mobile only on /me, per brief) */}
      <footer className="mt-8 px-4 pt-4 border-t text-[11px] text-muted-foreground">
        <div>© 2026 TeleNews. 텔레그램 금융 뉴스 AI 큐레이션.</div>
        <div className="mt-1 flex gap-3">
          <a>이용약관</a><a>개인정보처리방침</a><a>로그아웃</a>
        </div>
      </footer>
    </div>
  );
}

window.MobileMe = MobileMe;
