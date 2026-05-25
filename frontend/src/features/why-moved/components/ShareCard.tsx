import type { CSSProperties } from "react";
import {
  IMPACT_LABELS,
  LABEL_TONES,
  labelKo,
  type BriefData,
  type LabelTone,
} from "../data/briefs";

export type ShareSize = "1080x1350" | "1200x630" | "1080x1920";

export interface ShareCardProps {
  data: BriefData;
  size?: ShareSize;
}

interface SizeSpec {
  w: number;
  h: number;
  headlinePx: number;
  bulletPx: number;
  padding: number;
  bullets: number;
}

const SIZE_SPECS: Record<ShareSize, SizeSpec> = {
  "1080x1350": {
    w: 1080,
    h: 1350,
    headlinePx: 84,
    bulletPx: 36,
    padding: 80,
    bullets: 5,
  },
  "1200x630": {
    w: 1200,
    h: 630,
    headlinePx: 60,
    bulletPx: 26,
    padding: 60,
    bullets: 3,
  },
  "1080x1920": {
    w: 1080,
    h: 1920,
    headlinePx: 88,
    bulletPx: 40,
    padding: 96,
    bullets: 5,
  },
};

const SENT_FILL: Record<BriefData["sentDir"], string> = {
  up: "oklch(0.62 0.18 27)",
  down: "oklch(0.55 0.16 250)",
  flat: "oklch(0.50 0 0)",
};

export function ShareCard({ data, size = "1080x1350" }: ShareCardProps) {
  const dims = SIZE_SPECS[size];
  const sentDirColor = SENT_FILL[data.sentDir];

  const moveMatch = data.movement.match(/([+-]\d+\.\d+%)/);
  const movePct = moveMatch?.[0] ?? "";
  const movedVerb =
    data.sentDir === "up"
      ? "올랐나?"
      : data.sentDir === "down"
        ? "빠졌나?"
        : "움직였나?";

  const bullets = data.bullets.slice(0, dims.bullets);
  const causeTone: LabelTone =
    data.cause[0] === "이유미확정" ? "gray" : "ink";

  return (
    <div
      style={{
        width: dims.w,
        height: dims.h,
        background: "oklch(0.985 0 0)",
        color: "oklch(0.16 0 0)",
        fontFamily: "var(--font-sans)",
        display: "flex",
        flexDirection: "column",
        padding: dims.padding,
        position: "relative",
        overflow: "hidden",
        boxSizing: "border-box",
      }}
    >
      {/* Subtle grid texture */}
      <div
        aria-hidden="true"
        style={{
          position: "absolute",
          inset: 0,
          backgroundImage: `
            linear-gradient(to right, oklch(0.16 0 0 / 0.025) 1px, transparent 1px),
            linear-gradient(to bottom, oklch(0.16 0 0 / 0.025) 1px, transparent 1px)
          `,
          backgroundSize: `${dims.padding}px ${dims.padding}px`,
          pointerEvents: "none",
        }}
      />

      {/* Header line */}
      <div
        style={{
          display: "flex",
          alignItems: "center",
          fontSize: dims.bulletPx * 0.7,
          letterSpacing: "0.06em",
          textTransform: "uppercase",
          fontWeight: 600,
          color: "oklch(0.45 0 0)",
          zIndex: 1,
        }}
      >
        <span
          style={{ fontSize: dims.bulletPx * 0.9, marginRight: 12 }}
          aria-hidden="true"
        >
          📡
        </span>
        <span>TeleNews · Why Moved · {data.timeISO}</span>
      </div>

      {/* Headline */}
      <div style={{ marginTop: dims.padding * 0.5, zIndex: 1 }}>
        <h1
          style={{
            fontSize: dims.headlinePx,
            lineHeight: 1.1,
            letterSpacing: "-0.025em",
            fontWeight: 800,
            margin: 0,
            color: "oklch(0.16 0 0)",
            textWrap: "balance",
          }}
        >
          왜{" "}
          <span style={{ color: sentDirColor }}>[{data.ticker.name}]</span>가
          <br />
          {movePct ? (
            <span style={{ color: sentDirColor }}>{movePct} </span>
          ) : null}
          {movedVerb}
        </h1>
      </div>

      {/* Bullets */}
      <ul
        style={{
          marginTop: dims.padding * 0.5,
          zIndex: 1,
          padding: 0,
          listStyle: "none",
          display: "flex",
          flexDirection: "column",
          gap: dims.bulletPx * 0.55,
        }}
      >
        {bullets.map((b, i) => (
          <li
            key={i}
            style={{
              display: "flex",
              gap: 16,
              fontSize: dims.bulletPx,
              lineHeight: 1.45,
              color: "oklch(0.20 0 0)",
            }}
          >
            <span style={{ color: "oklch(0.55 0 0)", fontWeight: 700 }}>
              ▸
            </span>
            <span style={{ flex: 1 }}>{b}</span>
          </li>
        ))}
      </ul>

      <div style={{ flex: 1 }} />

      {/* Label row */}
      <div
        style={{
          marginTop: dims.padding * 0.4,
          zIndex: 1,
          display: "flex",
          flexWrap: "wrap",
          gap: 12,
          fontSize: dims.bulletPx * 0.78,
          color: "oklch(0.30 0 0)",
        }}
      >
        <ShareChip
          emoji="📊"
          label={`원인: ${data.cause.map(labelKo).join("+")}`}
          tone={causeTone}
          fontSize={dims.bulletPx * 0.78}
        />
        <ShareChip
          emoji={IMPACT_LABELS[data.impact].emoji}
          label={`영향도: ${labelKo(data.impact)}`}
          tone={IMPACT_LABELS[data.impact].tone}
          fontSize={dims.bulletPx * 0.78}
          dashed={IMPACT_LABELS[data.impact].dashed}
        />
        {data.marketLine ? (
          <ShareChip
            emoji={
              data.sentDir === "down"
                ? "📉"
                : data.sentDir === "up"
                  ? "📈"
                  : "—"
            }
            label={`시장: ${data.marketLine}`}
            tone="gray"
            fontSize={dims.bulletPx * 0.78}
          />
        ) : null}
      </div>

      {/* CTA strip */}
      <div
        style={{
          marginTop: dims.padding * 0.4,
          zIndex: 1,
          display: "flex",
          alignItems: "center",
          justifyContent: "space-between",
          padding: `${dims.bulletPx * 0.5}px ${dims.bulletPx * 0.8}px`,
          background: "oklch(0.16 0 0)",
          color: "oklch(0.99 0 0)",
          borderRadius: dims.bulletPx * 0.5,
        }}
      >
        <span
          style={{
            fontSize: dims.bulletPx * 0.95,
            fontWeight: 700,
            letterSpacing: "-0.01em",
          }}
        >
          내 종목도 받기 →
        </span>
        <span
          style={{ fontSize: dims.bulletPx * 0.75, opacity: 0.75 }}
          className="tabular-nums"
        >
          telenews.app
        </span>
      </div>

      {/* Disclaimer */}
      <div
        style={{
          marginTop: dims.padding * 0.3,
          zIndex: 1,
          fontSize: dims.bulletPx * 0.55,
          lineHeight: 1.4,
          color: "oklch(0.50 0 0)",
        }}
      >
        본 브리핑은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다. · 🤖 AI
        자동 생성
      </div>
    </div>
  );
}

interface ShareChipProps {
  emoji: string;
  label: string;
  tone?: LabelTone;
  fontSize: number;
  dashed?: boolean;
}

function ShareChip({
  emoji,
  label,
  tone = "gray",
  fontSize,
  dashed,
}: ShareChipProps) {
  const t = LABEL_TONES[tone] ?? LABEL_TONES.gray;
  const style: CSSProperties = {
    display: "inline-flex",
    alignItems: "center",
    gap: 8,
    padding: `${fontSize * 0.32}px ${fontSize * 0.6}px`,
    borderRadius: 999,
    fontSize,
    fontWeight: 600,
    background: t.bg,
    color: t.fg,
    border: `1px ${dashed ? "dashed" : "solid"} ${t.border}`,
  };
  return (
    <span style={style}>
      <span aria-hidden="true">{emoji}</span>
      <span>{label}</span>
    </span>
  );
}
