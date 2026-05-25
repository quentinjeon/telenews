import type { CSSProperties, ReactNode } from "react";
import { LABEL_TONES, type LabelTone } from "../data/briefs";

export interface LabelChipProps {
  tone?: LabelTone;
  emoji?: string;
  dashed?: boolean;
  size?: "sm" | "md" | "lg";
  children: ReactNode;
}

export function LabelChip({
  tone = "gray",
  emoji,
  dashed,
  size = "sm",
  children,
}: LabelChipProps) {
  const t = LABEL_TONES[tone] ?? LABEL_TONES.gray;
  const h = size === "lg" ? 24 : size === "md" ? 22 : 20;
  const style: CSSProperties = {
    height: h,
    borderRadius: 999,
    fontSize: size === "lg" ? 12 : 11,
    background: t.bg,
    color: t.fg,
    border: `1px ${dashed ? "dashed" : "solid"} ${t.border}`,
  };
  return (
    <span
      className="inline-flex items-center gap-1 px-2 font-medium tabular-nums"
      style={style}
    >
      {emoji ? <span aria-hidden="true">{emoji}</span> : null}
      {children}
    </span>
  );
}
