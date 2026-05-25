"use client";

import { useState } from "react";
import Link from "next/link";
import { BRIEFS } from "@/features/why-moved/data/briefs";
import { TelegramBubble } from "@/features/why-moved/components/TelegramBubble";
import { EmailCard } from "@/features/why-moved/components/EmailCard";
import { WebCard } from "@/features/why-moved/components/WebCard";

type VariantKey = "A" | "B" | "C" | "D";
type ChannelKey = "telegram" | "email" | "web";

const VARIANTS: VariantKey[] = ["A", "B", "C", "D"];
const CHANNELS: { key: ChannelKey; label: string }[] = [
  { key: "telegram", label: "Telegram" },
  { key: "email", label: "Email" },
  { key: "web", label: "Web" },
];

export default function WhyMovedPreviewPage() {
  const [variant, setVariant] = useState<VariantKey>("A");
  const [channel, setChannel] = useState<ChannelKey>("telegram");
  const [dark, setDark] = useState(false);

  const data = BRIEFS[variant];

  return (
    <div className="mx-auto max-w-5xl px-4 py-10 md:px-6">
      <header className="mb-8 flex flex-col gap-2">
        <span className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-muted-foreground">
          <span aria-hidden="true">📡</span> TeleNews · Why Moved? Preview
        </span>
        <h1 className="text-2xl font-bold tracking-tight md:text-3xl">
          Brief 4 variants × 3 channels
        </h1>
        <p className="text-sm text-muted-foreground">
          같은 메시지를 4가지 상황(가격 변동, 공시, 통합, 이유 미확정) ×
          3가지 채널(Telegram, Email, Web)로 보냅니다. 각 채널의 wrapper만
          다르고, 본문은 동일한 BriefMessage 컴포넌트입니다.
        </p>
      </header>

      {/* Variant tabs */}
      <div className="mb-4 flex flex-wrap gap-2">
        {VARIANTS.map((v) => (
          <button
            key={v}
            type="button"
            onClick={() => setVariant(v)}
            className={`rounded-md border px-3 py-2 text-sm transition-colors ${
              variant === v
                ? "border-foreground bg-foreground text-background"
                : "border-border bg-background text-foreground hover:bg-muted"
            }`}
          >
            {BRIEFS[v].label}
          </button>
        ))}
      </div>

      {/* Channel + dark mode controls */}
      <div className="mb-8 flex flex-wrap items-center gap-2">
        <div
          className="inline-flex rounded-md border border-border p-0.5"
          role="tablist"
          aria-label="채널"
        >
          {CHANNELS.map((c) => (
            <button
              key={c.key}
              type="button"
              role="tab"
              aria-selected={channel === c.key}
              onClick={() => setChannel(c.key)}
              className={`rounded-sm px-3 py-1.5 text-sm transition-colors ${
                channel === c.key
                  ? "bg-foreground text-background"
                  : "text-foreground hover:bg-muted"
              }`}
            >
              {c.label}
            </button>
          ))}
        </div>
        {channel !== "web" ? (
          <label className="ml-auto inline-flex items-center gap-2 text-sm text-muted-foreground">
            <input
              type="checkbox"
              checked={dark}
              onChange={(e) => setDark(e.target.checked)}
              className="h-4 w-4"
            />
            Dark mode
          </label>
        ) : null}
      </div>

      {/* Canvas */}
      <div
        className="rounded-xl border border-border p-6"
        style={{
          background:
            channel === "telegram" || channel === "email"
              ? "var(--muted)"
              : "var(--background)",
          minHeight: 600,
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
        }}
      >
        {channel === "telegram" ? (
          <TelegramBubble data={data} dark={dark} />
        ) : channel === "email" ? (
          <EmailCard data={data} dark={dark} />
        ) : (
          <WebCard data={data} />
        )}
      </div>

      <footer className="mt-8 border-t border-border pt-6 text-xs text-muted-foreground">
        <p className="mb-3">
          더 보기 →{" "}
          <Link
            href="/preview/wow-moments"
            className="font-semibold text-foreground underline hover:no-underline"
          >
            PO Working Doc · F1~F4 Wow Moments
          </Link>{" "}
          (전략 + 4개 mockup + 6개월 로드맵)
        </p>
        <p>
          모든 변형은{" "}
          <code className="rounded bg-muted px-1.5 py-0.5">
            features/why-moved/data/briefs.ts
          </code>
          의 BRIEFS 데이터와{" "}
          <code className="rounded bg-muted px-1.5 py-0.5">
            BriefMessage
          </code>{" "}
          컴포넌트를 공유합니다. 채널은 wrapper(TelegramBubble · EmailCard ·
          WebCard)만 바꿔 끼웁니다.
        </p>
      </footer>
    </div>
  );
}
