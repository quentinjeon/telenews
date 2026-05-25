import { cn } from '@/lib/utils';
import { CatalystRow } from './CatalystRow';
import { DautionBox } from './DautionBox';
import type { MorningData } from '../data/morning';

/**
 * F2 Morning Signal — 매일 08:30 daily ritual brief.
 *
 * "장이 시작되기 전, 5줄로 정리합니다."
 *
 * 정보 위계 (디자인 brief §5.1):
 *  1. 헤더: 🌅 Morning Signal · {월일} · {요일}
 *  2. 메인 헤드라인: "오늘 09:00 전 봐야 할 3가지"
 *  3. 3 catalysts 리스트 (좌측 컬러 바로 카테고리 식별)
 *  4. 🎯 오늘의 주의 1가지 (DautionBox)
 *  5. 메타: 🤖 AI 자동 생성 · 08:30 | watchlist N종목
 *
 * 채널 모드:
 *  - tg: Telegram 말풍선 안 컴팩트
 *  - web: /me/daily-digest 페이지 본문
 *  - plain: Email HTML 임베드 (서버 사이드 렌더)
 *
 * See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §3.1
 *      preview/wm_F2_morning_*.html
 */
export type MorningChannel = 'tg' | 'web' | 'plain';

interface Props {
  data: MorningData;
  channel: MorningChannel;
  className?: string;
}

export function MorningSignalMessage({ data, channel, className }: Props) {
  const isCompact = channel === 'tg' || channel === 'plain';

  return (
    <div className={cn('flex flex-col gap-3', className)}>
      {/* 헤더 — 🌅 Morning Signal + 날짜 */}
      <div className="flex items-baseline gap-2">
        <span
          className={cn(
            'inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-semibold',
            'border-[color:var(--border)] bg-[color:var(--chip-steel-bg)] text-[color:var(--chip-steel)]',
          )}
        >
          <span aria-hidden="true">🌅</span> Morning Signal
        </span>
        <span className="font-mono text-[10px] uppercase tracking-wider text-muted-foreground">
          {data.display}
        </span>
      </div>

      {/* 메인 헤드라인 */}
      <h2
        className={cn(
          'font-bold leading-tight tracking-tight text-foreground',
          isCompact ? 'text-[15px]' : 'text-base sm:text-lg',
        )}
      >
        오늘 09:00 전 봐야 할 3가지
      </h2>

      {/* 3 catalysts — 좌측 컬러 바 */}
      <div className="flex flex-col gap-2.5">
        {data.topCatalysts.map((c) => (
          <CatalystRow key={c.order} catalyst={c} />
        ))}
      </div>

      {/* 🎯 오늘의 주의 1가지 */}
      <DautionBox>{data.dautionOfTheDay}</DautionBox>

      {/* 메타 라인 — AI 자동 생성 + watchlist 정보 */}
      <div className="flex items-center justify-between gap-2 text-[10.5px] text-muted-foreground">
        <span>🤖 AI 자동 생성 · {data.sentAt}</span>
        <span className="font-mono">watchlist {data.watchlistSize}종목 분석</span>
      </div>

      {/* 면책 고지 */}
      <p className="text-[10px] leading-relaxed text-muted-foreground">
        ※ 본 브리핑은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다.
      </p>
    </div>
  );
}
