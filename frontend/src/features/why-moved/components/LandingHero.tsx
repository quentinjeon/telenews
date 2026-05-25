"use client";

import type { CSSProperties, ReactNode } from "react";
import Link from "next/link";
import { BRIEFS } from "../data/briefs";
import { PhoneTGFrame } from "./PhoneTGFrame";

export interface LandingHeroProps {
  variant?: "A" | "B";
  viewport?: "desktop" | "mobile";
}

export function LandingHero({
  variant = "B",
  viewport = "desktop",
}: LandingHeroProps) {
  const isMobile = viewport === "mobile";
  const isA = variant === "A";
  return (
    <div
      style={{
        width: "100%",
        minHeight: "100%",
        background: "var(--background)",
        color: "var(--foreground)",
        display: "flex",
        flexDirection: "column",
      }}
    >
      <TopNav isMobile={isMobile} />
      <main
        style={{
          flex: 1,
          padding: isMobile ? "24px 20px 32px" : "64px 80px 56px",
        }}
      >
        {isA ? <HeroA isMobile={isMobile} /> : <HeroB isMobile={isMobile} />}
        <TrustBadgesRow isMobile={isMobile} />
        <BeforeAfterRow isMobile={isMobile} />
        <ClosingCTA isMobile={isMobile} />
      </main>
      <FooterStrip isMobile={isMobile} />
    </div>
  );
}

// ─── Top nav ─────────────────────────────────────────────────
function TopNav({ isMobile }: { isMobile: boolean }) {
  return (
    <header
      style={{
        height: 56,
        borderBottom: "1px solid var(--border)",
        display: "flex",
        alignItems: "center",
        padding: isMobile ? "0 16px" : "0 32px",
        background:
          "color-mix(in oklab, var(--background) 95%, transparent)",
        backdropFilter: "blur(8px)",
      }}
    >
      <Link
        href="/"
        style={{ display: "flex", alignItems: "center", gap: 8 }}
      >
        <span style={{ fontSize: 18 }} aria-hidden="true">
          📡
        </span>
        <strong style={{ fontSize: 15, letterSpacing: "-0.01em" }}>
          TeleNews
        </strong>
        <span
          style={{
            fontSize: 11,
            color: "var(--muted-foreground)",
            marginLeft: 4,
            padding: "2px 6px",
            border: "1px dashed var(--border)",
            borderRadius: 999,
            whiteSpace: "nowrap",
          }}
        >
          Why Moved?
        </span>
      </Link>

      {/*
        중앙 메인 네비 — AI 분석 리포트 (블로그 승격).
        Marketing surface의 LandingHero TopNav는 PublicHeader를 *대신* 그리는
        곳이라서, 여기서도 동일 진입점을 노출해야 사용자가 헤더에서 찾을 수 있다.
        See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §4 (Part B)
      */}
      {!isMobile ? (
        <nav
          style={{
            marginLeft: 24,
            display: "flex",
            alignItems: "center",
            gap: 4,
          }}
        >
          <Link
            href="/blog"
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 8,
              fontSize: 13,
              fontWeight: 500,
              padding: "6px 12px",
              borderRadius: 6,
              color: "var(--muted-foreground)",
            }}
          >
            <span>AI 분석 리포트</span>
            <span
              style={{
                display: "inline-flex",
                alignItems: "center",
                gap: 4,
                background: "oklch(0.95 0.05 155)",
                color: "oklch(0.40 0.10 155)",
                fontSize: 9,
                fontWeight: 700,
                letterSpacing: "0.06em",
                padding: "2px 6px",
                borderRadius: 999,
                textTransform: "uppercase",
              }}
              title="에이전트가 자동으로 분석글을 발행합니다"
            >
              <span
                style={{
                  display: "inline-block",
                  width: 4,
                  height: 4,
                  borderRadius: "50%",
                  background: "oklch(0.55 0.16 155)",
                }}
                className="animate-pulse"
              />
              LIVE
            </span>
          </Link>
        </nav>
      ) : null}

      <div
        style={{
          marginLeft: "auto",
          display: "flex",
          alignItems: "center",
          gap: 4,
        }}
      >
        {isMobile ? (
          <Link
            href="/blog"
            style={{
              fontSize: 13,
              padding: "0 10px",
              height: 36,
              display: "inline-flex",
              alignItems: "center",
              gap: 6,
              color: "var(--foreground)",
            }}
            aria-label="AI 분석 리포트"
          >
            🤖 리포트
          </Link>
        ) : null}
        <Link
          href="/login"
          style={{
            fontSize: 13,
            padding: "0 12px",
            height: 36,
            display: "inline-flex",
            alignItems: "center",
            color: "var(--foreground)",
          }}
        >
          로그인
        </Link>
      </div>
    </header>
  );
}

// ─── HeroA — message centered ────────────────────────────────
function HeroA({ isMobile }: { isMobile: boolean }) {
  return (
    <section
      style={{
        textAlign: "center",
        maxWidth: 720,
        margin: "0 auto",
        padding: isMobile ? "8px 0 16px" : "24px 0 40px",
      }}
    >
      <Eyebrow />
      <h1
        style={{
          fontSize: isMobile ? 28 : 44,
          lineHeight: 1.15,
          fontWeight: 700,
          letterSpacing: "-0.02em",
          margin: "12px 0 14px",
          textWrap: "balance",
        }}
      >
        트렌딩 기회를 잡으세요.
        <br />
        빠른 뉴스로 불안을 해소하세요.
      </h1>
      <p
        style={{
          fontSize: isMobile ? 14 : 17,
          color: "var(--muted-foreground)",
          lineHeight: 1.6,
          margin: "0 auto 28px",
          maxWidth: 560,
          textWrap: "pretty",
        }}
      >
        내 종목 −3% 빠진 이유, 3분 안에 도착합니다.
        <br />
        DART 공시 · 뉴스 · SNS를 AI가 통합 분석합니다.
      </p>
      <CTARow isMobile={isMobile} center />
      <div
        style={{
          marginTop: 36,
          display: "flex",
          justifyContent: "center",
        }}
      >
        <PhoneTGFrame data={BRIEFS.A} isMobile={isMobile} />
      </div>
    </section>
  );
}

// ─── HeroB — 2-column ────────────────────────────────────────
function HeroB({ isMobile }: { isMobile: boolean }) {
  if (isMobile) {
    return (
      <section style={{ padding: "8px 0 16px" }}>
        <Eyebrow />
        <h1
          style={{
            fontSize: 28,
            lineHeight: 1.15,
            fontWeight: 700,
            letterSpacing: "-0.02em",
            margin: "10px 0 12px",
            textWrap: "balance",
          }}
        >
          트렌딩 기회를 잡으세요. 빠른 뉴스로 불안을 해소하세요.
        </h1>
        <p
          style={{
            fontSize: 14,
            color: "var(--muted-foreground)",
            lineHeight: 1.6,
            margin: "0 0 20px",
          }}
        >
          내 종목 −3% 빠진 이유, 3분 안에 도착합니다. DART
          공시·보도·섹터까지 AI가 통합 분석합니다.
        </p>
        <CTARow isMobile />
        <div
          style={{
            marginTop: 28,
            display: "flex",
            justifyContent: "center",
          }}
        >
          <PhoneTGFrame data={BRIEFS.A} isMobile />
        </div>
      </section>
    );
  }
  return (
    <section
      style={{
        display: "grid",
        gridTemplateColumns: "1.05fr 0.95fr",
        gap: 64,
        alignItems: "center",
        padding: "32px 0 48px",
      }}
    >
      <div>
        <Eyebrow />
        <h1
          style={{
            fontSize: 48,
            lineHeight: 1.1,
            fontWeight: 700,
            letterSpacing: "-0.025em",
            margin: "14px 0 16px",
            textWrap: "balance",
          }}
        >
          시황 트렌딩을 확인하세요.
          <br />
          빠른 뉴스로 불안을 해소하세요.
        </h1>
        <p
          style={{
            fontSize: 17,
            lineHeight: 1.65,
            color: "var(--muted-foreground)",
            margin: "0 0 24px",
            maxWidth: 460,
            textWrap: "pretty",
          }}
        >
          내 종목 −3% 빠진 이유, 3분 안에 확인할 수 있어요. DART
          공시·보도, SNS 트렌드를 AI가 통합 분석.
          <br />
          <span style={{ color: "var(--foreground)" }}>
            오늘 오르고 빠진 이유, 메일로 바로 받아보세요.
          </span>
        </p>
        <CTARow />
        <div
          style={{
            marginTop: 24,
            display: "flex",
            gap: 12,
            alignItems: "center",
            fontSize: 12,
            color: "var(--muted-foreground)",
          }}
        >
          <span
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 4,
              whiteSpace: "nowrap",
            }}
          >
            <span
              style={{
                width: 6,
                height: 6,
                borderRadius: "50%",
                background: "oklch(0.55 0.12 152)",
              }}
            />{" "}
            24/7 트리거 가동
          </span>
          <span
            style={{
              width: 1,
              height: 12,
              background: "var(--border)",
            }}
          />
          <span style={{ whiteSpace: "nowrap" }}>오늘만 4,318건 분석</span>
        </div>
      </div>
      <div style={{ display: "flex", justifyContent: "center" }}>
        <PhoneTGFrame data={BRIEFS.A} />
      </div>
    </section>
  );
}

function Eyebrow() {
  return (
    <div
      style={{
        display: "inline-flex",
        alignItems: "center",
        gap: 6,
        padding: "4px 10px",
        height: 24,
        borderRadius: 999,
        background: "var(--muted)",
        color: "var(--muted-foreground)",
        fontSize: 11,
        fontWeight: 600,
        letterSpacing: "0.04em",
        whiteSpace: "nowrap",
        flexShrink: 0,
      }}
    >
      <span>📡</span>
      <span>오늘 4,318건 트리거 분석 중</span>
    </div>
  );
}

function CTARow({
  isMobile = false,
  center = false,
}: {
  isMobile?: boolean;
  center?: boolean;
}) {
  const primaryStyle: CSSProperties = {
    height: 44,
    padding: "0 18px",
    fontSize: 14,
    background: "var(--primary)",
    color: "var(--primary-foreground)",
    borderRadius: 10,
    fontWeight: 500,
    display: "inline-flex",
    alignItems: "center",
    justifyContent: "center",
    gap: 4,
    whiteSpace: "nowrap",
  };
  const ghostStyle: CSSProperties = {
    height: 44,
    padding: "0 14px",
    fontSize: 14,
    color: "var(--foreground)",
    borderRadius: 10,
    fontWeight: 500,
    display: "inline-flex",
    alignItems: "center",
    justifyContent: "center",
    whiteSpace: "nowrap",
  };
  return (
    <div
      style={{
        display: "flex",
        flexDirection: isMobile ? "column" : "row",
        gap: 10,
        alignItems: isMobile ? "stretch" : "center",
        justifyContent: center
          ? "center"
          : isMobile
            ? "stretch"
            : "flex-start",
      }}
    >
      <Link href="/onboarding" style={primaryStyle}>
        관심종목 5개 등록하고 시작하기
        <span style={{ marginLeft: 4 }}>→</span>
      </Link>
      <Link href="/preview" style={ghostStyle}>
        먼저 샘플 메시지 보기
      </Link>
    </div>
  );
}

// ─── Trust badges ────────────────────────────────────────────
function TrustBadgesRow({ isMobile }: { isMobile: boolean }) {
  const badges = [
    { icon: "📑", label: "DART 공시 실시간 연동" },
    { icon: "⚡", label: "이슈 발생 → 3분 안에 메시징" },
    { icon: "🎯", label: '"이유 미확정"도 정직하게' },
  ];
  return (
    <section
      style={{
        marginTop: isMobile ? 28 : 32,
        padding: isMobile ? "16px 0" : "20px 24px",
        borderTop: "1px solid var(--border)",
        borderBottom: "1px solid var(--border)",
        display: "flex",
        flexDirection: isMobile ? "column" : "row",
        gap: isMobile ? 12 : 32,
        justifyContent: isMobile ? "flex-start" : "space-around",
        alignItems: isMobile ? "flex-start" : "center",
      }}
    >
      {badges.map((b, i) => (
        <div
          key={i}
          style={{
            display: "flex",
            alignItems: "center",
            gap: 10,
            flexShrink: 0,
          }}
        >
          <span
            style={{
              display: "inline-grid",
              placeItems: "center",
              width: 28,
              height: 28,
              borderRadius: 8,
              background: "var(--muted)",
              fontSize: 14,
              flexShrink: 0,
            }}
            aria-hidden="true"
          >
            {b.icon}
          </span>
          <span
            style={{
              fontSize: isMobile ? 13 : 14,
              fontWeight: 500,
              whiteSpace: "nowrap",
            }}
          >
            {b.label}
          </span>
        </div>
      ))}
    </section>
  );
}

// ─── Before / After comparison ───────────────────────────────
function BeforeAfterRow({ isMobile }: { isMobile: boolean }) {
  return (
    <section style={{ marginTop: isMobile ? 36 : 56 }}>
      <h2
        style={{
          fontSize: isMobile ? 18 : 22,
          fontWeight: 700,
          letterSpacing: "-0.015em",
          margin: "0 0 4px",
        }}
      >
        왜 주가가 빠졌는지 찾으려 10분 헤매셨나요?
      </h2>
      <p
        style={{
          fontSize: isMobile ? 13 : 14,
          color: "var(--muted-foreground)",
          margin: "0 0 20px",
        }}
      >
        평균 10분 → 3분 이내. 추측하지 않고, &quot;이유 모를 때&quot;도 정직하게.
      </p>
      <div
        style={{
          display: "grid",
          gridTemplateColumns: isMobile ? "1fr" : "1fr 1fr 1fr",
          gap: 12,
        }}
      >
        <CompareCard
          tag="Before"
          tagBg="oklch(0.96 0 0)"
          tagFg="oklch(0.46 0 0)"
          title="지금까지: 앱 4개 · 이리저리 10분"
          lines={[
            "DART 알리미 → 공시 수동 확인",
            "종목토론방 → 추측 댓글 수백 개",
            "네이버 뉴스 → 비슷한 기사 7개",
            "증권앱 → 차트만 다시 열어보기",
          ]}
          dim
        />
        <CompareCard
          tag="After"
          tagBg="oklch(0.95 0.05 180)"
          tagFg="oklch(0.36 0.12 180)"
          title="TeleNews: 메시지 1통 · 3분"
          lines={[
            "▸ 가격·거래량 트리거 24/7 감지",
            "▸ 공시·보도·섹터까지 통합 해석",
            "▸ 5줄 설명 + 영향도 라벨로 바로 판단",
            "▸ Telegram·Email로 즉시 도착",
          ]}
        />
        <CompareCard
          tag="차별점"
          tagBg="oklch(0.95 0 0)"
          tagFg="oklch(0.30 0 0)"
          title={`추측 안 함. "원인 모를 때"도 정직하게.`}
          lines={[
            "❓ 원인 미확정 라벨 사용",
            "✅ DART 공시 원문 링크 그대로",
            "📰 보도는 매체·톤·건수만 노출",
            "🤖 AI가 팩트만 전달합니다",
          ]}
          accent
        />
      </div>
    </section>
  );
}

interface CompareCardProps {
  tag: string;
  tagBg: string;
  tagFg: string;
  title: string;
  lines: string[];
  dim?: boolean;
  accent?: boolean;
}

function CompareCard({
  tag,
  tagBg,
  tagFg,
  title,
  lines,
  dim,
  accent,
}: CompareCardProps): ReactNode {
  return (
    <div
      style={{
        padding: 18,
        gap: 10,
        background: "var(--card)",
        boxShadow: accent
          ? "0 0 0 1px oklch(0.16 0 0 / 0.18)"
          : "0 0 0 1px oklch(0.16 0 0 / 0.08)",
        border: "none",
        opacity: dim ? 0.85 : 1,
        borderRadius: 14,
        display: "flex",
        flexDirection: "column",
      }}
    >
      <span
        style={{
          alignSelf: "flex-start",
          padding: "3px 8px",
          borderRadius: 999,
          fontSize: 10,
          fontWeight: 700,
          letterSpacing: "0.05em",
          textTransform: "uppercase",
          background: tagBg,
          color: tagFg,
        }}
      >
        {tag}
      </span>
      <div
        style={{
          fontSize: 16,
          fontWeight: 700,
          letterSpacing: "-0.01em",
          textWrap: "balance",
        }}
      >
        {title}
      </div>
      <ul
        style={{
          margin: 0,
          padding: 0,
          listStyle: "none",
          display: "flex",
          flexDirection: "column",
          gap: 6,
        }}
      >
        {lines.map((l, i) => (
          <li
            key={i}
            style={{
              fontSize: 13,
              color: "var(--muted-foreground)",
              lineHeight: 1.5,
            }}
          >
            {l}
          </li>
        ))}
      </ul>
    </div>
  );
}

// ─── Closing CTA ─────────────────────────────────────────────
function ClosingCTA({ isMobile }: { isMobile: boolean }) {
  return (
    <section
      style={{
        marginTop: isMobile ? 36 : 56,
        padding: isMobile ? "24px 20px" : "32px 40px",
        background: "var(--muted)",
        borderRadius: 18,
        display: "flex",
        flexDirection: isMobile ? "column" : "row",
        gap: 16,
        alignItems: isMobile ? "flex-start" : "center",
        justifyContent: "space-between",
      }}
    >
      <div>
        <div
          style={{
            fontSize: isMobile ? 17 : 20,
            fontWeight: 700,
            letterSpacing: "-0.01em",
          }}
        >
          오늘 4,318건의 종목 움직임, 내 관심종목 5개만 받아보세요.
        </div>
        <div
          style={{
            marginTop: 4,
            fontSize: 13,
            color: "var(--muted-foreground)",
          }}
        >
          무료 · 카드 등록 없이 · 60초 안에 설정 완료
        </div>
      </div>
      <Link
        href="/onboarding"
        style={{
          height: 44,
          padding: "0 20px",
          fontSize: 14,
          background: "var(--primary)",
          color: "var(--primary-foreground)",
          borderRadius: 10,
          fontWeight: 500,
          display: "inline-flex",
          alignItems: "center",
          gap: 4,
          whiteSpace: "nowrap",
        }}
      >
        지금 시작하기 →
      </Link>
    </section>
  );
}

function FooterStrip({ isMobile }: { isMobile: boolean }) {
  return (
    <footer
      style={{
        marginTop: 8,
        padding: isMobile ? "20px 20px 24px" : "20px 80px",
        borderTop: "1px solid var(--border)",
        display: "flex",
        flexDirection: isMobile ? "column" : "row",
        gap: 10,
        alignItems: isMobile ? "flex-start" : "center",
        justifyContent: "space-between",
        fontSize: 11,
        color: "var(--muted-foreground)",
      }}
    >
      <span>
        © 2026 TeleNews · 공개 데이터의 AI 해석. 본 서비스는 투자 권유가
        아닌 정보 제공입니다.
      </span>
      <span style={{ display: "flex", gap: 12 }}>
        <a>이용약관</a>
        <a>개인정보처리방침</a>
        <a>문의</a>
      </span>
    </footer>
  );
}
