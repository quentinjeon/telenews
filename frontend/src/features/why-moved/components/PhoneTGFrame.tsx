import type { BriefData } from "../data/briefs";
import { TelegramBubble } from "./TelegramBubble";

export interface PhoneTGFrameProps {
  data: BriefData;
  isMobile?: boolean;
  dark?: boolean;
}

export function PhoneTGFrame({
  data,
  isMobile = false,
  dark = false,
}: PhoneTGFrameProps) {
  const w = isMobile ? 304 : 320;
  return (
    <div
      style={{
        background: "oklch(0.99 0 0)",
        border: "1px solid var(--border)",
        borderRadius: 32,
        padding: 12,
        boxShadow:
          "0 30px 60px -20px oklch(0.16 0 0 / 0.18), 0 0 0 1px oklch(0.16 0 0 / 0.04)",
      }}
    >
      <div
        style={{
          width: w + 24,
          height: 540,
          background: dark
            ? "oklch(0.27 0.04 240)"
            : "oklch(0.95 0.01 230)",
          borderRadius: 22,
          padding: 12,
          position: "relative",
          overflow: "hidden",
        }}
      >
        <div
          style={{
            display: "flex",
            justifyContent: "space-between",
            fontSize: 11,
            fontWeight: 600,
            color: dark ? "oklch(0.95 0 0)" : "oklch(0.20 0 0)",
            padding: "4px 6px 10px",
          }}
        >
          <span className="tabular-nums">14:32</span>
          <span>📶 5G 🔋</span>
        </div>
        <TelegramBubble data={data} width={w} dark={dark} />
        <div
          style={{
            marginTop: 4,
            fontSize: 10,
            color: dark
              ? "oklch(0.72 0.02 230)"
              : "oklch(0.55 0 0)",
            paddingLeft: 44,
          }}
        >
          14:32 ✓✓
        </div>
      </div>
    </div>
  );
}
