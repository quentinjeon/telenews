import { cn } from '@/lib/utils';
import type { MorningCatalyst, CatalystTone } from '../data/morning';

/**
 * F2 Morning Signal — 3 catalysts 행 1개.
 *
 * 좌측 2px 컬러 바로 카테고리 식별 (디자인 brief §5.2):
 *  - pos (청록):  미국시장 동조 / 매크로
 *  - warn (황):   실적/공시 예정 (시간 정해진 이벤트)
 *  - cold (청):   어제 trigger 잔여
 *
 * "두 번째 메시지부터는 색만 보고 무엇인지 안다" — 라벨 색이 카테고리.
 */
interface Props {
  catalyst: MorningCatalyst;
  className?: string;
}

const TONE_TO_VAR: Record<CatalystTone, string> = {
  pos: 'var(--catalyst-pos)',
  warn: 'var(--catalyst-warn)',
  cold: 'var(--catalyst-cold)',
};

const ORDER_PREFIX: Record<MorningCatalyst['order'], string> = {
  1: '①',
  2: '②',
  3: '③',
};

export function CatalystRow({ catalyst, className }: Props) {
  const barColor = TONE_TO_VAR[catalyst.tone];
  return (
    <div
      className={cn('pl-2.5', className)}
      style={{ borderLeft: `2px solid ${barColor}` }}
    >
      <div className="text-[12.5px] font-semibold leading-tight text-foreground">
        {ORDER_PREFIX[catalyst.order]} {catalyst.category} · {catalyst.title}
      </div>
      <div className="mt-0.5 text-[12px] leading-snug text-muted-foreground">
        {catalyst.summary}
      </div>
    </div>
  );
}
