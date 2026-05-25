import { CAUSE_LABELS, labelKo, type CauseKey } from "../data/briefs";
import { LabelChip } from "./LabelChip";

export interface CauseChipsProps {
  codes: CauseKey[];
  size?: "sm" | "md" | "lg";
}

export function CauseChips({ codes, size = "sm" }: CauseChipsProps) {
  // Brief §7.1: 복합 case shows "공시+섹터" with '+' join in single ink-tone chip.
  if (codes.length === 1) {
    const k = codes[0];
    const meta = CAUSE_LABELS[k];
    return (
      <LabelChip
        tone={meta.tone}
        emoji={meta.emoji}
        dashed={meta.dashed}
        size={size}
      >
        {labelKo(k)}
      </LabelChip>
    );
  }
  return (
    <LabelChip tone="ink" emoji="🔗" size={size}>
      {codes.map(labelKo).join("+")}
    </LabelChip>
  );
}
