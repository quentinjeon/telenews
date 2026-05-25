import { cn } from '@/lib/utils';
import { PatternMicroChip } from './PatternMicroChip';
import type { SilentMoveData } from '../data/silentMoves';

/**
 * F1 Silent Move Alert — "왜 안 움직였지?".
 *
 * "움직임만 본다면, 안 움직임은 안 보입니다."
 *
 * 4 패턴 모두 라벨은 `📡 Silent Move` + `🔍 관찰` 동일. *결과 라벨*은 단일,
 * *본문 구조*만 패턴별로 다르다.
 *
 *  - S1 Peer 비동조: peer N개 vs 내 종목 비교
 *  - S2 부정 뉴스 무반응: 보도 톤 미니 막대 차트
 *  - S3 거래량만 폭증: 분봉 가격선 + 거래량 막대
 *  - S4 섹터 ETF 이격: ETF 1줄 + 내 종목 1줄 비교
 *
 * Sprint 1: 패턴별 시각화는 텍스트 본문(observations 배열)으로 단순 구현.
 * Sprint 2의 `SilentMoveDetail` 페이지에서 본격적 차트 시각화 추가.
 *
 * See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §3.1
 *      preview/wm_F1_silent_s{1..4}_*.html
 */
export type SilentChannel = 'tg' | 'web' | 'plain';

interface Props {
  data: SilentMoveData;
  channel: SilentChannel;
  className?: string;
}

export function SilentMoveMessage({ data, channel, className }: Props) {
  const isCompact = channel === 'tg' || channel === 'plain';
  const time = data.timeISO.slice(-5).replace('+0', ''); // "+09:00" → "9:00" 정도, 단순화

  return (
    <div className={cn('flex flex-col gap-3', className)}>
      {/* 헤더 — 📡 Silent Move + 🔍 관찰 (라벨 고정) */}
      <div className="flex items-center gap-1.5">
        <span
          className={cn(
            'inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-semibold',
            'border-[color:var(--border)] bg-[color:var(--chip-steel-bg)] text-[color:var(--chip-steel)]',
          )}
        >
          <span aria-hidden="true">📡</span> Silent Move
        </span>
        <span
          className={cn(
            'inline-flex items-center gap-1 rounded-full border border-dashed px-2 py-0.5 text-[11px] font-semibold',
            'border-[color:var(--chip-obs)] bg-[color:var(--chip-obs-bg)] text-[color:var(--chip-obs)]',
          )}
          title="원인 미확정 — 추측 없이 관찰만 보고합니다"
        >
          <span aria-hidden="true">🔍</span> 관찰
        </span>
        <span className="ml-auto font-mono text-[10px] text-muted-foreground">
          {time}
        </span>
      </div>

      {/* 헤드라인 + sub */}
      <div>
        <h2
          className={cn(
            'font-bold leading-tight tracking-tight text-foreground',
            isCompact ? 'text-[15px]' : 'text-base sm:text-lg',
          )}
        >
          [{data.ticker.name}] {data.ticker.code} — {data.headline}
        </h2>
        <p className="mt-1 text-[12.5px] leading-snug text-muted-foreground">
          {data.sub}
        </p>
      </div>

      {/* observations — 5줄 이내 */}
      <ul className="m-0 flex list-none flex-col gap-1.5 p-0 text-[12.5px] leading-snug">
        {data.observations.map((line, i) => (
          <li key={i} className="grid grid-cols-[16px_1fr] gap-2">
            <span className="pt-px font-mono text-[11px] text-muted-foreground">
              ▸
            </span>
            <span className="text-foreground">{line}</span>
          </li>
        ))}
      </ul>

      {/* Inline 액션 chips */}
      {data.chips.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          {data.chips.map((label) => (
            <span
              key={label}
              className="inline-flex items-center rounded-full border border-[color:var(--border)] bg-background px-2 py-0.5 text-[10.5px] font-medium text-muted-foreground"
            >
              {label}
            </span>
          ))}
        </div>
      )}

      {/* 메타 라인 — AI 자동 생성 + 패턴 미니 칩 */}
      <div className="flex items-center justify-between gap-2 text-[10.5px] text-muted-foreground">
        <span>🤖 AI 자동 생성 · {time}</span>
        <PatternMicroChip>{data.patternLabel}</PatternMicroChip>
      </div>

      {/* 면책 고지 */}
      <p className="text-[10px] leading-relaxed text-muted-foreground">
        ※ 본 브리핑은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다.
      </p>
    </div>
  );
}
