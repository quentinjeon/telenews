import type { CSSProperties } from "react";
import type { BriefData } from "../data/briefs";
import { BriefMessage } from "./BriefMessage";

export interface TelegramBubbleProps {
  data: BriefData;
  dark?: boolean;
  width?: number;
}

const TG_LIGHT = {
  chatBg: "oklch(0.95 0.01 230)",
  bubbleBg: "#ffffff",
  fg: "oklch(0.16 0 0)",
  subText: "oklch(0.50 0 0)",
  botName: "oklch(0.40 0.10 235)",
  border: "oklch(0.92 0 0)",
  kbBg: "oklch(0.96 0.02 235)",
  kbFg: "oklch(0.40 0.10 235)",
};

const TG_DARK = {
  chatBg: "oklch(0.27 0.04 240)",
  bubbleBg: "oklch(0.32 0.04 235)",
  fg: "oklch(0.97 0 0)",
  subText: "oklch(0.72 0.02 230)",
  botName: "oklch(0.80 0.10 235)",
  border: "oklch(1 0 0 / 0.10)",
  kbBg: "oklch(0.38 0.05 235)",
  kbFg: "oklch(0.90 0.05 235)",
};

export function TelegramBubble({
  data,
  dark = false,
  width = 376,
}: TelegramBubbleProps) {
  const tg = dark ? TG_DARK : TG_LIGHT;
  const bubbleStyle: CSSProperties = {
    background: tg.bubbleBg,
    color: tg.fg,
    padding: 14,
    borderRadius: "4px 14px 14px 14px",
    width,
    // CSS var overrides so BriefMessage picks up Telegram bubble theming
    ["--tg-kb-bg" as string]: tg.kbBg,
    ["--tg-kb-fg" as string]: tg.kbFg,
    ["--foreground" as string]: tg.fg,
    ["--muted-foreground" as string]: tg.subText,
    ["--border" as string]: tg.border,
    ["--background" as string]: tg.bubbleBg,
    ["--muted" as string]: tg.kbBg,
  };
  return (
    <div
      style={{ background: tg.chatBg, padding: 12, width: width + 24 }}
      className="rounded-2xl"
    >
      <div className="flex items-start gap-2" style={{ marginBottom: 6 }}>
        <div
          className="grid place-items-center shrink-0 font-semibold"
          style={{
            width: 32,
            height: 32,
            borderRadius: "50%",
            background: "oklch(0.42 0.11 235)",
            color: "white",
            fontSize: 12,
          }}
          aria-hidden="true"
        >
          OC
        </div>
        <div className="flex flex-col" style={{ lineHeight: 1.2 }}>
          <span
            style={{
              fontSize: 12,
              fontWeight: 600,
              color: tg.botName,
              whiteSpace: "nowrap",
            }}
          >
            TeleNews Brief
          </span>
          <span
            style={{
              fontSize: 10,
              color: tg.subText,
              whiteSpace: "nowrap",
            }}
          >
            bot · 14:32
          </span>
        </div>
      </div>
      <div style={bubbleStyle}>
        <BriefMessage data={data} channel="tg" />
      </div>
    </div>
  );
}
