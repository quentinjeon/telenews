import { cn } from '@/lib/utils';

/**
 * Silent Move S1~S4 패턴 미니 칩.
 *
 * 일반 사용자에겐 부차 정보. 본문 메타 라인에 작게(`tiny` size) 노출.
 * 어드민·고급 사용자 가독성 용도.
 *
 * Tone: gray (obs) — 단언 회피.
 * See: Docs/prd/20260525-f1-f2-wow-design-brief-for-claude-design.md §7.3
 */
interface Props {
  children: React.ReactNode;
  className?: string;
}

export function PatternMicroChip({ children, className }: Props) {
  return (
    <span
      className={cn(
        'inline-flex items-center rounded-full border px-1.5 py-0 text-[10px] font-medium tracking-wide',
        // chip-obs 토큰 사용 (light/dark 모두)
        'border-[color:var(--border)] bg-[color:var(--chip-obs-bg)] text-[color:var(--chip-obs)]',
        className,
      )}
    >
      {children}
    </span>
  );
}
