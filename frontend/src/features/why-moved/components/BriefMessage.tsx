import type { CSSProperties } from "react";
import { SENT_COLORS, type BriefData } from "../data/briefs";
import { CauseChips } from "./CauseChips";
import { ImpactChip } from "./ImpactChip";

export type BriefChannel = "plain" | "tg" | "web";

export interface BriefMessageProps {
  data: BriefData;
  channel?: BriefChannel;
  compact?: boolean;
  scale?: number;
}

export function BriefMessage({
  data,
  channel = "plain",
  compact = false,
  scale = 1,
}: BriefMessageProps) {
  const sentDirColor = SENT_COLORS[data.sentDir];
  const bullets = compact ? data.bullets.slice(0, 3) : data.bullets;
  const fz = (n: number) => `${n * scale}px`;

  return (
    <div
      className="flex flex-col"
      style={{
        gap: 10 * scale,
        fontFamily: "var(--font-sans)",
        color: "var(--foreground)",
      }}
    >
      {/* Eyebrow + ticker */}
      <div className="flex flex-col" style={{ gap: 2 * scale }}>
        <div
          className="font-semibold uppercase"
          style={{
            fontSize: fz(10),
            letterSpacing: "0.08em",
            color: "var(--muted-foreground)",
          }}
        >
          Why Moved?
        </div>
        <div className="flex items-baseline" style={{ gap: 6 * scale }}>
          <span
            className="font-bold tracking-tight"
            style={{
              fontSize: fz(16),
              color: sentDirColor,
              whiteSpace: "nowrap",
              flexShrink: 0,
            }}
          >
            [{data.ticker.name}]
          </span>
          <span
            className="tabular-nums"
            style={{
              fontSize: fz(12),
              color: "var(--muted-foreground)",
              whiteSpace: "nowrap",
            }}
          >
            {data.ticker.code}
          </span>
        </div>
      </div>

      {/* Headline */}
      <div className="font-semibold leading-snug" style={{ fontSize: fz(14) }}>
        {data.movement}
      </div>

      {/* 5 bullets */}
      <ul
        className="flex flex-col"
        style={{
          gap: 4 * scale,
          margin: 0,
          padding: 0,
          listStyle: "none",
        }}
      >
        {bullets.map((b, i) => (
          <li
            key={i}
            className="flex"
            style={{
              fontSize: fz(13),
              lineHeight: 1.5,
              gap: 8,
              alignItems: "flex-start",
            }}
          >
            <span style={{ color: "var(--muted-foreground)", flexShrink: 0 }}>
              ▸
            </span>
            <span style={{ flex: 1, minWidth: 0 }}>{b}</span>
          </li>
        ))}
      </ul>

      {/* Cause + Impact row */}
      <div className="flex items-center gap-1.5 flex-wrap">
        <span style={{ fontSize: fz(11), color: "var(--muted-foreground)" }}>
          원인
        </span>
        <CauseChips codes={data.cause} />
        <span
          style={{
            width: 1,
            height: 12,
            background: "var(--border)",
            margin: "0 4px",
          }}
          aria-hidden="true"
        />
        <span style={{ fontSize: fz(11), color: "var(--muted-foreground)" }}>
          영향도
        </span>
        <ImpactChip code={data.impact} />
      </div>

      {/* Market context */}
      {data.marketLine ? (
        <div style={{ fontSize: fz(12), color: "var(--muted-foreground)" }}>
          시장:{" "}
          <span
            className="tabular-nums"
            style={{ color: "var(--foreground)" }}
          >
            {data.marketLine}
          </span>
          {data.reportLine ? (
            <span>
              {" "}
              · 보도:{" "}
              <span style={{ color: "var(--foreground)" }}>
                {data.reportLine}
              </span>
            </span>
          ) : null}
        </div>
      ) : null}

      {/* Action buttons (non-Telegram) */}
      {data.actions.length > 0 && channel !== "tg" ? (
        <div className="flex flex-wrap" style={{ gap: 6 * scale }}>
          {data.actions.map((a, i) => {
            const btnStyle: CSSProperties = {
              height: 30 * scale,
              padding: `0 ${12 * scale}px`,
              borderRadius: 8,
              fontSize: fz(12),
              background: "var(--background)",
              color: "var(--foreground)",
              borderColor: "var(--border)",
              whiteSpace: "nowrap",
            };
            return (
              <button
                key={i}
                type="button"
                className="inline-flex items-center justify-center font-medium border"
                style={btnStyle}
              >
                {a.label}
                <span
                  style={{
                    marginLeft: 6,
                    color: "var(--muted-foreground)",
                  }}
                >
                  →
                </span>
              </button>
            );
          })}
        </div>
      ) : null}

      {channel === "tg" ? (
        <TelegramInlineKeyboard actions={data.actions} />
      ) : null}

      {channel === "web" ? <WebFeedbackStrip /> : null}

      {/* Disclaimer + AI badge */}
      <div
        className="border-t pt-2 flex flex-col"
        style={{ gap: 2, borderColor: "var(--border)" }}
      >
        <p
          style={{
            fontSize: fz(11),
            color: "var(--muted-foreground)",
            margin: 0,
          }}
        >
          ※ 본 브리핑은 공개 데이터의 AI 해석이며, 투자 권유가 아닙니다.
        </p>
        <p
          style={{
            fontSize: fz(11),
            color: "var(--muted-foreground)",
            margin: 0,
          }}
        >
          🤖 AI 자동 생성
          {data.aiSubcopy ? `. ${data.aiSubcopy}` : " (검수 완료)"}
        </p>
      </div>
    </div>
  );
}

// ─── Telegram inline keyboard ────────────────────────────────
function TelegramInlineKeyboard({
  actions,
}: {
  actions: BriefData["actions"];
}) {
  const topRow = actions.slice(0, 2);
  const feedback = [
    { emoji: "👍", label: "도움됨" },
    { emoji: "👎", label: "안 맞음" },
    { emoji: "🚩", label: "오류" },
    { emoji: "📤", label: "공유" },
  ];
  const kbStyle: CSSProperties = {
    height: 30,
    fontSize: 12,
    borderRadius: 6,
    background: "var(--tg-kb-bg, oklch(0.93 0.01 230))",
    color: "var(--tg-kb-fg, oklch(0.32 0.07 230))",
    whiteSpace: "nowrap",
  };
  return (
    <div className="flex flex-col gap-1">
      {topRow.length > 0 ? (
        <div
          className="grid gap-1"
          style={{
            gridTemplateColumns: `repeat(${topRow.length}, minmax(0, 1fr))`,
          }}
        >
          {topRow.map((a, i) => (
            <button
              key={i}
              type="button"
              className="inline-flex items-center justify-center font-medium"
              style={kbStyle}
            >
              {a.label}
            </button>
          ))}
        </div>
      ) : null}
      <div
        className="grid gap-1"
        style={{ gridTemplateColumns: "repeat(4, minmax(0, 1fr))" }}
      >
        {feedback.map((f, i) => (
          <button
            key={i}
            type="button"
            aria-label={f.label}
            className="inline-flex items-center justify-center font-medium"
            style={{ ...kbStyle, fontSize: 13 }}
          >
            {f.emoji}
          </button>
        ))}
      </div>
    </div>
  );
}

function WebFeedbackStrip() {
  return (
    <div
      className="flex items-center justify-between border rounded-md px-3"
      style={{
        height: 40,
        borderColor: "var(--border)",
        background: "var(--muted)",
      }}
    >
      <div
        className="flex items-center gap-3"
        style={{ fontSize: 12, color: "var(--muted-foreground)" }}
      >
        <span>이 브리핑이 도움됐나요?</span>
      </div>
      <div className="flex items-center gap-1">
        {["👍", "👎", "🚩", "📤"].map((e, i) => (
          <button
            key={i}
            type="button"
            className="inline-flex items-center justify-center"
            style={{
              width: 28,
              height: 28,
              borderRadius: 6,
              fontSize: 14,
              background: "var(--background)",
              border: "1px solid var(--border)",
            }}
          >
            {e}
          </button>
        ))}
      </div>
    </div>
  );
}
