import { cn } from '@/lib/utils';

/**
 * 🎯 오늘의 주의 1가지 — F2 Morning Signal daution 박스.
 *
 * 모닝 brief 본문 마지막에 시선을 모으는 amber/warn 컨테이너.
 * 디자인 brief §7.1 — 차분한 황색 + 다크 박스로 분리.
 *
 * "오늘 09:00 전 봐야 할 단 한 가지"를 부드럽게 전달 (단언 회피).
 */
interface Props {
  title?: string;
  children: React.ReactNode;
  className?: string;
}

export function DautionBox({
  title = '🎯 오늘의 주의 1가지',
  children,
  className,
}: Props) {
  return (
    <div
      className={cn(
        'rounded-lg border px-3 py-2.5',
        'border-[color:var(--border)] bg-[color:var(--chip-warn-bg)]',
        className,
      )}
    >
      <div className="mb-1 text-[11px] font-semibold uppercase tracking-wide text-[color:var(--chip-warn)]">
        {title}
      </div>
      <p className="text-[12.5px] leading-snug text-foreground">{children}</p>
    </div>
  );
}
