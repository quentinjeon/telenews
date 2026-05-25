import type { BriefData } from "../data/briefs";
import { BriefMessage } from "./BriefMessage";

export interface WebCardProps {
  data: BriefData;
  width?: number;
}

export function WebCard({ data, width = 520 }: WebCardProps) {
  const urlSlug = `${data.id.toLowerCase()}${data.timeISO.replace(/\D/g, "").slice(-6)}`;
  return (
    <div
      style={{
        width,
        background: "var(--card)",
        padding: 0,
        borderRadius: 14,
        boxShadow:
          "0 0 0 1px oklch(0.16 0 0 / 0.08), 0 1px 2px oklch(0.16 0 0 / 0.04)",
        overflow: "hidden",
      }}
    >
      <div
        style={{
          padding: "12px 20px",
          borderBottom: "1px solid var(--border)",
          display: "flex",
          alignItems: "center",
          gap: 8,
        }}
      >
        <span aria-hidden="true">📡</span>
        <strong style={{ fontSize: 13, letterSpacing: "-0.01em" }}>
          TeleNews · Why Moved?
        </strong>
        <span
          className="tabular-nums"
          style={{
            marginLeft: "auto",
            fontSize: 11,
            color: "var(--muted-foreground)",
          }}
        >
          telenews.app/b/{urlSlug}
        </span>
      </div>
      <div style={{ padding: 20 }}>
        <BriefMessage data={data} channel="web" />
      </div>
    </div>
  );
}
