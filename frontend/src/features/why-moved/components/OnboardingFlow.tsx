"use client";

import { useEffect, useMemo, useState } from "react";
import type { CSSProperties } from "react";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import { Loader2 } from "lucide-react";
import { BRIEFS } from "../data/briefs";
import { BriefMessage } from "./BriefMessage";
import { TelegramConnectCard } from "./TelegramConnectCard";
import { useAuthStore } from "@/features/auth/stores/authStore";
import { watchlistApi } from "@/features/watchlist/api/watchlistApi";
import {
  useStockSearch,
  useStockSuggestions,
} from "@/features/stocks/hooks/useStockSearch";
import type { StockListItem } from "@/features/stocks/api/stocksApi";
import { useDebounce } from "@/shared/hooks/useDebounce";

type ChannelKey = "telegram" | "email";

interface StockOption {
  name: string;
  code: string;
  sect: string;
}

const SUGGESTED_STOCKS: StockOption[] = [
  { name: "삼성전자", code: "005930", sect: "반도체" },
  { name: "SK하이닉스", code: "000660", sect: "반도체" },
  { name: "LG에너지솔루션", code: "373220", sect: "2차전지" },
  { name: "현대차", code: "005380", sect: "자동차" },
  { name: "NAVER", code: "035420", sect: "IT" },
  { name: "카카오", code: "035720", sect: "IT" },
  { name: "삼성SDI", code: "006400", sect: "2차전지" },
  { name: "셀트리온", code: "068270", sect: "바이오" },
];

const MAX_STOCKS_FREE = 5;

const DEFAULT_PICKS: StockOption[] = [
  SUGGESTED_STOCKS[0]!, // 삼성전자
  SUGGESTED_STOCKS[1]!, // SK하이닉스
  SUGGESTED_STOCKS[2]!, // LG에너지솔루션
];

export function OnboardingFlow() {
  const router = useRouter();
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  const userId = useAuthStore((s) => s.userId);
  const [hydrated, setHydrated] = useState(false);
  useEffect(() => setHydrated(true), []);

  // 회원가입 안 한 사람이 직접 진입하면 /register 로 보낸다 (Why Moved
  // wedge 흐름: Landing → Register → Onboarding → /me). 회원가입 페이지는
  // 성공 후 /onboarding 으로 다시 돌려보낸다.
  useEffect(() => {
    if (hydrated && !isAuthenticated) {
      router.replace("/register");
    }
  }, [hydrated, isAuthenticated, router]);

  const [step, setStep] = useState<1 | 2 | 3>(1);
  const [channels, setChannels] = useState<Set<ChannelKey>>(
    new Set(["telegram"]),
  );
  const [stocks, setStocks] = useState<StockOption[]>(DEFAULT_PICKS);
  const [submitting, setSubmitting] = useState(false);

  const canAdvance = useMemo(() => {
    if (step === 1) return channels.size > 0;
    if (step === 2) return stocks.length > 0;
    return true;
  }, [step, channels, stocks]);

  const toggleChannel = (k: ChannelKey) => {
    setChannels((prev) => {
      const next = new Set(prev);
      if (next.has(k)) {
        if (next.size > 1) next.delete(k);
      } else {
        next.add(k);
      }
      return next;
    });
  };

  const toggleStock = (opt: StockOption) => {
    setStocks((prev) => {
      const i = prev.findIndex((s) => s.code === opt.code);
      if (i >= 0) return prev.filter((s) => s.code !== opt.code);
      if (prev.length >= MAX_STOCKS_FREE) return prev;
      return [...prev, opt];
    });
  };

  const removeStock = (code: string) => {
    setStocks((prev) => prev.filter((s) => s.code !== code));
  };

  const finalize = async () => {
    if (submitting) return;
    if (stocks.length === 0) {
      toast.error("관심종목을 1개 이상 선택해주세요");
      return;
    }
    setSubmitting(true);
    // 백엔드는 종목 단위 add API (POST /api/v1/users/me/watchlist) 만 있어서
    // N건 순차 호출. 일부 실패가 있어도 성공한 것은 살리고 사용자에게 알린다.
    const failures: string[] = [];
    for (const s of stocks) {
      try {
        const res = await watchlistApi.add({ stockCode: s.code });
        if (!res.success) failures.push(`${s.name} (${res.error?.message ?? "실패"})`);
      } catch (e) {
        failures.push(`${s.name} (네트워크 오류)`);
      }
    }
    setSubmitting(false);
    if (failures.length === 0) {
      toast.success(`관심종목 ${stocks.length}개 등록 완료`);
    } else if (failures.length < stocks.length) {
      toast.warning(
        `${stocks.length - failures.length}개 등록 · 일부 실패: ${failures.join(", ")}`,
      );
    } else {
      toast.error(`등록 실패: ${failures[0]}`);
      return; // 전부 실패 시 머무름
    }
    router.push("/me");
  };

  const goNext = () => {
    if (step < 3) {
      setStep((s) => (s + 1) as 1 | 2 | 3);
    } else {
      void finalize();
    }
  };

  const goPrev = () => {
    if (step > 1) setStep((s) => (s - 1) as 1 | 2 | 3);
  };

  // 인증 hydration 대기 — 깜빡임 방지
  if (!hydrated || !isAuthenticated) {
    return (
      <div className="flex min-h-[60vh] items-center justify-center">
        <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
      </div>
    );
  }

  void userId;

  return (
    <div
      style={{
        width: "100%",
        minHeight: "100%",
        background: "var(--background)",
        color: "var(--foreground)",
        display: "flex",
        flexDirection: "column",
        fontFamily: "var(--font-sans)",
      }}
    >
      {/* Top bar */}
      <div style={{ padding: "16px 20px 8px" }}>
        <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
          <span style={{ fontSize: 16 }} aria-hidden="true">
            📡
          </span>
          <strong style={{ fontSize: 13, letterSpacing: "-0.01em" }}>
            TeleNews
          </strong>
          <span
            style={{
              marginLeft: "auto",
              fontSize: 11,
              color: "var(--muted-foreground)",
              whiteSpace: "nowrap",
            }}
          >
            약 60초
          </span>
        </div>
        <ProgressBar step={step} />
      </div>

      <div
        style={{
          flex: 1,
          padding: "8px 20px 24px",
          display: "flex",
          flexDirection: "column",
        }}
      >
        {step === 1 ? (
          <Step1Channels
            channels={channels}
            onToggle={toggleChannel}
          />
        ) : null}
        {step === 2 ? (
          <Step2Stocks
            selected={stocks}
            onToggle={toggleStock}
            onRemove={removeStock}
          />
        ) : null}
        {step === 3 ? <Step3Preview /> : null}
      </div>

      {/* Sticky CTA */}
      <div
        style={{
          padding: "12px 20px 24px",
          borderTop: "1px solid var(--border)",
          display: "flex",
          gap: 8,
          alignItems: "center",
        }}
      >
        <button
          type="button"
          onClick={goPrev}
          disabled={step === 1}
          style={{
            height: 40,
            padding: "0 12px",
            fontSize: 14,
            color: "var(--foreground)",
            opacity: step === 1 ? 0.4 : 1,
            cursor: step === 1 ? "default" : "pointer",
          }}
        >
          ← 이전
        </button>
        <button
          type="button"
          onClick={goNext}
          disabled={!canAdvance || submitting}
          style={{
            flex: 1,
            height: 44,
            fontSize: 14,
            background: "var(--primary)",
            color: "var(--primary-foreground)",
            borderRadius: 10,
            fontWeight: 500,
            opacity: canAdvance && !submitting ? 1 : 0.5,
            cursor:
              canAdvance && !submitting ? "pointer" : "not-allowed",
            display: "inline-flex",
            alignItems: "center",
            justifyContent: "center",
            gap: 6,
          }}
        >
          {submitting ? (
            <>
              <Loader2 className="h-4 w-4 animate-spin" />
              등록 중...
            </>
          ) : (
            <>{step === 3 ? "시작하기" : "다음"} →</>
          )}
        </button>
      </div>
    </div>
  );
}

function ProgressBar({ step }: { step: 1 | 2 | 3 }) {
  return (
    <div
      style={{
        marginTop: 12,
        display: "flex",
        alignItems: "center",
        gap: 8,
      }}
    >
      <div style={{ display: "flex", flex: 1, gap: 4 }}>
        {[1, 2, 3].map((i) => (
          <div
            key={i}
            style={{
              flex: 1,
              height: 3,
              borderRadius: 999,
              background:
                i <= step ? "var(--foreground)" : "var(--border)",
            }}
          />
        ))}
      </div>
      <span
        className="tabular-nums"
        style={{
          fontSize: 11,
          color: "var(--muted-foreground)",
          whiteSpace: "nowrap",
        }}
      >
        {step}/3
      </span>
    </div>
  );
}

// ─── Step 1 ───────────────────────────────────────────────────
function Step1Channels({
  channels,
  onToggle,
}: {
  channels: Set<ChannelKey>;
  onToggle: (k: ChannelKey) => void;
}) {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 16 }}>
      <div>
        <h1
          style={{
            fontSize: 22,
            fontWeight: 700,
            letterSpacing: "-0.02em",
            margin: 0,
          }}
        >
          알림 받을 채널을 골라주세요
        </h1>
        <p
          style={{
            marginTop: 4,
            fontSize: 13,
            color: "var(--muted-foreground)",
          }}
        >
          Telegram·Email 둘 다 선택 가능. 최소 1개는 필요합니다.
        </p>
      </div>
      <ChannelOption
        emoji="✈️"
        title="Telegram"
        desc="봇 추가 (Deep link · QR)"
        tag="빠르고 가벼움 · 즉시 알림"
        selected={channels.has("telegram")}
        onClick={() => onToggle("telegram")}
      />
      <TelegramConnectCard enabled={channels.has("telegram")} />
      <ChannelOption
        emoji="✉️"
        title="Email"
        desc="이메일 주소 입력"
        tag="다이제스트 형태 · 인박스에 보관"
        selected={channels.has("email")}
        onClick={() => onToggle("email")}
      />
      <p
        style={{
          marginTop: "auto",
          fontSize: 11,
          color: "var(--muted-foreground)",
        }}
      >
        둘 다 같은 정보를 전송합니다. 채널은 언제든지 추가·변경할 수 있습니다.
      </p>
    </div>
  );
}

function ChannelOption({
  emoji,
  title,
  desc,
  tag,
  selected,
  onClick,
}: {
  emoji: string;
  title: string;
  desc: string;
  tag: string;
  selected: boolean;
  onClick: () => void;
}) {
  const style: CSSProperties = {
    padding: 16,
    gap: 4,
    display: "flex",
    flexDirection: "row",
    alignItems: "center",
    textAlign: "left",
    boxShadow: selected
      ? "0 0 0 2px var(--foreground)"
      : "0 0 0 1px oklch(0.16 0 0 / 0.10)",
    border: "none",
    background: "var(--card)",
    borderRadius: 14,
    cursor: "pointer",
    width: "100%",
  };
  return (
    <button type="button" onClick={onClick} style={style}>
      <div
        style={{
          width: 44,
          height: 44,
          borderRadius: 12,
          fontSize: 20,
          display: "grid",
          placeItems: "center",
          background: "var(--muted)",
          marginRight: 12,
        }}
        aria-hidden="true"
      >
        {emoji}
      </div>
      <div style={{ flex: 1, minWidth: 0 }}>
        <div style={{ display: "flex", alignItems: "baseline", gap: 8 }}>
          <strong style={{ fontSize: 15, letterSpacing: "-0.01em" }}>
            {title}
          </strong>
          {selected ? (
            <span
              style={{
                fontSize: 10,
                padding: "2px 6px",
                borderRadius: 999,
                background: "oklch(0.93 0.04 180)",
                color: "oklch(0.32 0.10 180)",
                fontWeight: 600,
                whiteSpace: "nowrap",
              }}
            >
              선택됨
            </span>
          ) : null}
        </div>
        <div
          style={{
            marginTop: 2,
            fontSize: 12,
            color: "var(--muted-foreground)",
          }}
        >
          {desc}
        </div>
        <div
          style={{
            marginTop: 4,
            fontSize: 11,
            color: "var(--muted-foreground)",
          }}
        >
          {tag}
        </div>
      </div>
      <span
        style={{ color: "var(--muted-foreground)", marginLeft: 8 }}
        aria-hidden="true"
      >
        →
      </span>
    </button>
  );
}

// ─── Step 2 ───────────────────────────────────────────────────
function Step2Stocks({
  selected,
  onToggle,
  onRemove,
}: {
  selected: StockOption[];
  onToggle: (opt: StockOption) => void;
  onRemove: (code: string) => void;
}) {
  const [searchInput, setSearchInput] = useState("");
  const debouncedQuery = useDebounce(searchInput, 300);
  const { data: searchResp, isFetching: searching } = useStockSearch(
    debouncedQuery,
    1,
  );
  const { data: suggestResp, isLoading: suggestLoading } =
    useStockSuggestions();

  const isSearching = debouncedQuery.trim().length >= 1;
  const apiList: StockListItem[] = isSearching
    ? (searchResp?.success ? searchResp.data ?? [] : [])
    : (suggestResp?.success ? suggestResp.data ?? [] : []);

  // Backend 가 비어있거나 API 실패시 hardcoded SUGGESTED_STOCKS 로 fallback —
  // 사용자가 어쨌든 ≥1 종목 선택할 수 있게.
  const optionList: StockOption[] = apiList.length > 0
    ? apiList.slice(0, isSearching ? 30 : 8).map(stockToOption)
    : SUGGESTED_STOCKS;

  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
      <div>
        <h1
          style={{
            fontSize: 22,
            fontWeight: 700,
            letterSpacing: "-0.02em",
            margin: 0,
          }}
        >
          관심종목을 골라주세요
        </h1>
        <p
          style={{
            marginTop: 4,
            fontSize: 13,
            color: "var(--muted-foreground)",
          }}
        >
          최대 {MAX_STOCKS_FREE}개 (Free). Pro로 업그레이드 시 20개까지
          가능합니다.
        </p>
      </div>

      <div
        style={{
          height: 44,
          display: "flex",
          alignItems: "center",
          gap: 8,
          padding: "0 12px",
          border: "1px solid var(--border)",
          borderRadius: 10,
          background: "var(--background)",
          fontSize: 14,
        }}
      >
        <span aria-hidden="true">🔍</span>
        <input
          type="search"
          value={searchInput}
          onChange={(e) => setSearchInput(e.target.value)}
          placeholder="종목명·코드 (예: 삼성)"
          style={{
            flex: 1,
            background: "transparent",
            border: "none",
            outline: "none",
            fontSize: 14,
            color: "var(--foreground)",
          }}
          aria-label="종목 검색"
        />
        {searching ? (
          <Loader2
            className="h-3.5 w-3.5 animate-spin"
            style={{ color: "var(--muted-foreground)" }}
          />
        ) : null}
      </div>

      {/* Selected chips */}
      <div style={{ display: "flex", flexWrap: "wrap", gap: 6 }}>
        {selected.map((s) => (
          <button
            key={s.code}
            type="button"
            onClick={() => onRemove(s.code)}
            style={{
              display: "inline-flex",
              alignItems: "center",
              gap: 6,
              padding: "6px 10px",
              height: 30,
              borderRadius: 999,
              fontSize: 13,
              fontWeight: 500,
              background: "var(--foreground)",
              color: "var(--background)",
              whiteSpace: "nowrap",
              flexShrink: 0,
            }}
          >
            {s.name}
            <span style={{ opacity: 0.8 }} aria-hidden="true">
              ✕
            </span>
          </button>
        ))}
        {Array.from({ length: MAX_STOCKS_FREE - selected.length }).map(
          (_, i) => (
            <span
              key={`empty-${i}`}
              style={{
                display: "inline-flex",
                alignItems: "center",
                justifyContent: "center",
                padding: "6px 10px",
                height: 30,
                borderRadius: 999,
                fontSize: 12,
                fontWeight: 500,
                background: "transparent",
                color: "var(--muted-foreground)",
                border: "1px dashed var(--border)",
                minWidth: 60,
                whiteSpace: "nowrap",
                flexShrink: 0,
              }}
            >
              + 추가
            </span>
          ),
        )}
      </div>

      <div>
        <div
          style={{
            fontSize: 11,
            fontWeight: 600,
            textTransform: "uppercase",
            letterSpacing: "0.06em",
            color: "var(--muted-foreground)",
            marginBottom: 8,
          }}
        >
          {isSearching
            ? `검색 결과 (${apiList.length}건)`
            : suggestLoading
              ? "추천 종목 로딩 중..."
              : "추천 종목"}
        </div>
        {optionList.length === 0 ? (
          <p
            style={{
              fontSize: 12,
              color: "var(--muted-foreground)",
              padding: "12px 8px",
            }}
          >
            검색 결과가 없습니다. 다른 키워드로 시도해주세요.
          </p>
        ) : null}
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
          {optionList.map((s) => {
            const isSelected = selected.some((x) => x.code === s.code);
            const atMax = !isSelected && selected.length >= MAX_STOCKS_FREE;
            return (
              <li
                key={s.code}
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 10,
                  padding: "8px 10px",
                  borderRadius: 10,
                  background: "var(--muted)",
                }}
              >
                <div
                  style={{
                    width: 32,
                    height: 32,
                    borderRadius: 8,
                    background: "var(--background)",
                    color: "var(--foreground)",
                    display: "grid",
                    placeItems: "center",
                    fontSize: 13,
                    fontWeight: 700,
                    letterSpacing: "-0.01em",
                  }}
                >
                  {s.name.slice(0, 1)}
                </div>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div
                    style={{
                      display: "flex",
                      alignItems: "baseline",
                      gap: 6,
                    }}
                  >
                    <strong
                      style={{ fontSize: 13, whiteSpace: "nowrap" }}
                    >
                      {s.name}
                    </strong>
                    <span
                      className="tabular-nums"
                      style={{
                        fontSize: 10,
                        color: "var(--muted-foreground)",
                      }}
                    >
                      {s.code}
                    </span>
                  </div>
                  <div
                    style={{
                      fontSize: 11,
                      color: "var(--muted-foreground)",
                    }}
                  >
                    {s.sect}
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => onToggle(s)}
                  disabled={atMax}
                  style={{
                    height: 28,
                    padding: "0 10px",
                    fontSize: 11,
                    whiteSpace: "nowrap",
                    flexShrink: 0,
                    border: "1px solid var(--border)",
                    borderRadius: 8,
                    background: isSelected
                      ? "var(--foreground)"
                      : "var(--background)",
                    color: isSelected
                      ? "var(--background)"
                      : "var(--foreground)",
                    opacity: atMax ? 0.4 : 1,
                    cursor: atMax ? "not-allowed" : "pointer",
                  }}
                >
                  {isSelected ? "✓ 추가됨" : "+ 추가"}
                </button>
              </li>
            );
          })}
        </ul>
      </div>

      <p
        style={{ fontSize: 11, color: "var(--muted-foreground)" }}
      >
        1개라도 등록하면 다음 단계로 진행할 수 있습니다.
      </p>
    </div>
  );
}

// ─── Step 3 ───────────────────────────────────────────────────
function Step3Preview() {
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: 14 }}>
      <div>
        <h1
          style={{
            fontSize: 22,
            fontWeight: 700,
            letterSpacing: "-0.02em",
            margin: 0,
          }}
        >
          이런 메시지가 도착합니다
        </h1>
        <p
          style={{
            marginTop: 4,
            fontSize: 13,
            color: "var(--muted-foreground)",
          }}
        >
          기본 임계값 — Pro에서 종목별로 조정할 수 있습니다.
        </p>
      </div>

      <ul
        style={{
          margin: 0,
          padding: "12px 14px",
          listStyle: "none",
          display: "flex",
          flexDirection: "column",
          gap: 6,
          background: "var(--muted)",
          borderRadius: 12,
        }}
      >
        <Threshold
          label="가격 ±3% 이상 움직일 때"
          hint="5일 변동성의 2.4σ 자동"
        />
        <Threshold
          label="관심종목에 공시 발생 시"
          hint="DART 실시간"
        />
        <Threshold
          label="거래량 평소 2배 이상 급증"
          hint="20일 평균 대비"
        />
      </ul>

      <div
        style={{
          fontSize: 11,
          fontWeight: 600,
          textTransform: "uppercase",
          letterSpacing: "0.06em",
          color: "var(--muted-foreground)",
          marginTop: 4,
        }}
      >
        예시 — 삼성전자 트리거가 잡히면
      </div>

      {/* Sample brief embedded — H2 variant A */}
      <div
        style={{
          padding: 16,
          background: "var(--card)",
          boxShadow: "0 0 0 1px oklch(0.16 0 0 / 0.10)",
          borderRadius: 14,
        }}
      >
        <BriefMessage data={BRIEFS.A} channel="plain" scale={0.92} />
      </div>
    </div>
  );
}

function Threshold({ label, hint }: { label: string; hint: string }) {
  return (
    <li
      style={{
        display: "flex",
        alignItems: "baseline",
        gap: 8,
        fontSize: 13,
      }}
    >
      <span style={{ color: "var(--muted-foreground)" }}>•</span>
      <span style={{ flex: 1, minWidth: 0 }}>{label}</span>
      <span
        className="tabular-nums"
        style={{
          fontSize: 10,
          color: "var(--muted-foreground)",
          whiteSpace: "nowrap",
          flexShrink: 0,
        }}
      >
        {hint}
      </span>
    </li>
  );
}
