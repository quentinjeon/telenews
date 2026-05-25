"use client";

import { useQuery } from "@tanstack/react-query";
import { stocksApi } from "../api/stocksApi";

/**
 * Debounced stock search. Returns empty list while the query is too short.
 *
 * Caller is responsible for debouncing the input (this hook just queries).
 */
export function useStockSearch(query: string, minLength = 1) {
  const trimmed = query.trim();
  return useQuery({
    queryKey: ["stocks", "search", trimmed],
    queryFn: () => stocksApi.search(trimmed),
    enabled: trimmed.length >= minLength,
    staleTime: 30_000,
  });
}

/** Initial suggestions when search box is empty — top 8 active stocks. */
export function useStockSuggestions() {
  return useQuery({
    queryKey: ["stocks", "suggestions"],
    queryFn: () => stocksApi.list(),
    staleTime: 5 * 60_000,
  });
}
