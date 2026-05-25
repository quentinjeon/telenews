import type { CSSProperties } from "react";
import { SENT_COLORS, type BriefData } from "../data/briefs";
import { CauseChips } from "./CauseChips";
import { ImpactChip } from "./ImpactChip";

export type BriefChannel = "plain" | "tg" | "web";

/**
 * F1 Silent Move inline tail — 기존 Why Moved Brief 본문 끝에 점선 구분선 →
 * "추가 관찰" 1줄 alert. 별개 메시지가 아니라 한 메시지에서 두 관점 전달.
 * See: Docs/prd/20260525-f1-f2-wow-design-brief-for-claude-design.md §6.6
 *      Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §3.2 (BriefMessage 확장)
 */
export interface SilentTailNote {
  /** 1줄 alert 메시지 (예: "같은 종목에서 거래량만 +2.8σ 폭증, 가격 무반응이 동시 관측됐습니다.") */
  note: string;
  /** Web에서 클릭 시 이동 (silent detail page) */
  href?: string;
}

export interface BriefMessageProps {
  data: BriefData;
  channel?: BriefChannel;
  compact?: boolean;
  scale?: number;
  /** F1 inline 변종 — 본문 끝에 Silent Move "추가 관찰" 1줄 alert */
  silentTail?: SilentTailNote;
}

export function BriefMessage({
  data,
  channel = "plain",
  compact = false,
  scale = 1,
  silentTail,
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

      {/* F1 Silent Move inline tail — 점선 구분선 + "추가 관찰" 1줄 */}
      {silentTail ? (
        <div
          className="border-t border-dashed pt-2 flex flex-col"
          style={{ gap: 4, borderColor: "var(--border)" }}
        >
          <div
            className="font-semibold uppercase"
            style={{
              fontSize: fz(9.5),
              letterSpacing: "0.12em",
              color: "var(--muted-foreground)",
            }}
          >
            ─ 추가 관찰 ─
          </div>
          <div
            className="flex items-start"
            style={{ gap: 6 * scale, fontSize: fz(12) }}
          >
            <span
              className="inline-flex items-center font-semibold"
              style={{
                gap: 4,
                fontSize: fz(10.5),
                padding: "1px 6px",
                borderRadius: 999,
                border: "1px solid var(--border)",
                background: "var(--chip-steel-bg)",
                color: "var(--chip-steel)",
                whiteSpace: "nowrap",
                flexShrink: 0,
              }}
            >
              <span aria-hidden="true">📡</span> Silent Move
            </span>
            <span
              style={{
                color: "var(--foreground)",
                lineHeight: 1.5,
              }}
            >
              {silentTail.note}
              {silentTail.href && channel === "web" ? (
                <>
                  {" "}
                  <a
                    href={silentTail.href}
                    style={{
                      color: "var(--chip-steel)",
                      textDecoration: "underline",
                      textUnderlineOffset: 2,
                    }}
                  >
                    [자세히]
                  </a>
                </>
              ) : null}
            </span>
          </div>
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
