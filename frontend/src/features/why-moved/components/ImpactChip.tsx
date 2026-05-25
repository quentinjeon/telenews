import { IMPACT_LABELS, labelKo, type ImpactKey } from "../data/briefs";
import { LabelChip } from "./LabelChip";

export interface ImpactChipProps {
  code: ImpactKey;
  size?: "sm" | "md" | "lg";
}

export function ImpactChip({ code, size = "sm" }: ImpactChipProps) {
  const meta = IMPACT_LABELS[code];
  return (
    <LabelChip
      tone={meta.tone}
      emoji={meta.emoji}
      dashed={meta.dashed}
      size={size}
    >
      {labelKo(code)}
    </LabelChip>
  );
}
