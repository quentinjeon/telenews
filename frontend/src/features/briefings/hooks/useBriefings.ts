"use client";

import { useQuery } from "@tanstack/react-query";
import { briefingApi } from "../api/briefingApi";

export const briefingKeys = {
  all: ["briefings"] as const,
  list: (limit: number) => [...briefingKeys.all, "list", limit] as const,
  one: (id: number) => [...briefingKeys.all, "one", id] as const,
};

/**
 * 사용자 Brief 인박스. 폴링 1분 — 새 brief 가 들어오면 자동 refresh.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D7
 */
export function useBriefings(limit = 20) {
  return useQuery({
    queryKey: briefingKeys.list(limit),
    queryFn: () => briefingApi.list(limit),
    staleTime: 30_000,
    refetchInterval: 60_000,
  });
}

export function useBriefing(id: number | null) {
  return useQuery({
    queryKey: id ? briefingKeys.one(id) : briefingKeys.all,
    queryFn: () => briefingApi.getById(id!),
    enabled: id != null,
    staleTime: 60_000,
  });
}
