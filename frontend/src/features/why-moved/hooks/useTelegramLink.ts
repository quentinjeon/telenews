"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { telegramLinkApi } from "../api/telegramLinkApi";

export const telegramLinkKeys = {
  all: ["telegram-link"] as const,
  status: () => [...telegramLinkKeys.all, "status"] as const,
};

export function useTelegramLinkStatus(enabled = true) {
  return useQuery({
    queryKey: telegramLinkKeys.status(),
    queryFn: () => telegramLinkApi.status(),
    enabled,
    // Poll every 5s while user is in onboarding — bot might claim it from
    // their phone any moment.
    refetchInterval: enabled ? 5_000 : false,
    staleTime: 0,
  });
}

export function useCreateTelegramLink() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: () => telegramLinkApi.create(),
    onSuccess: (res) => {
      if (!res.success) {
        toast.error(res.error?.message ?? "Telegram link 발급 실패");
        return;
      }
      qc.invalidateQueries({ queryKey: telegramLinkKeys.all });
    },
    onError: (e: Error) => toast.error(e.message ?? "Telegram link 발급 실패"),
  });
}
