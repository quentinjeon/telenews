import { describe, it, expect, vi, beforeEach, afterEach } from "vitest";
import { timeAgo } from "@/shared/lib/dateUtils";

describe("timeAgo", () => {
  const NOW = new Date("2026-05-18T12:00:00Z");

  beforeEach(() => {
    vi.useFakeTimers();
    vi.setSystemTime(NOW);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("1분 미만은 방금 표기", () => {
    const result = timeAgo(new Date(NOW.getTime() - 30_000).toISOString());
    expect(result).toMatch(/방금|초/);
  });

  it("1시간 이내는 분 단위", () => {
    const result = timeAgo(new Date(NOW.getTime() - 15 * 60_000).toISOString());
    expect(result).toMatch(/분/);
  });

  it("1일 이내는 시간 단위", () => {
    const result = timeAgo(new Date(NOW.getTime() - 3 * 3600_000).toISOString());
    expect(result).toMatch(/시간/);
  });

  it("1일 이상은 일 단위", () => {
    const result = timeAgo(new Date(NOW.getTime() - 5 * 86400_000).toISOString());
    expect(result).toMatch(/일/);
  });
});
