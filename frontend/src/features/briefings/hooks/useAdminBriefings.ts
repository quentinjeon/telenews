"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import {
  adminBriefingApi,
  type BriefingType,
  type DeliveryStatus,
} from "../api/adminBriefingApi";

export const adminBriefingKeys = {
  all: ["admin-briefings"] as const,
  list: (type?: BriefingType, status?: DeliveryStatus) =>
    [...adminBriefingKeys.all, "list", type ?? "*", status ?? "*"] as const,
};

export function useAdminBriefings(opts: {
  type?: BriefingType;
  status?: DeliveryStatus;
  limit?: number;
}) {
  return useQuery({
    queryKey: adminBriefingKeys.list(opts.type, opts.status),
    queryFn: () =>
      adminBriefingApi.list({
        type: opts.type,
        status: opts.status,
        limit: opts.limit ?? 50,
      }),
    staleTime: 15_000,
    refetchInterval: 30_000,
  });
}

export function useApproveBrief() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, autoDispatch }: { id: number; autoDispatch: boolean }) =>
      adminBriefingApi.approve(id, autoDispatch),
    onSuccess: (res) => {
      if (res.success && res.data) {
        const d = res.data;
        toast.success(
          d.dispatched
            ? `승인 + 발송 완료 · ${d.dispatchDetail ?? ""}`
            : `승인 완료 (status=${d.status})`,
        );
        qc.invalidateQueries({ queryKey: adminBriefingKeys.all });
      } else {
        toast.error(res.error?.message ?? "승인 실패");
      }
    },
    onError: (e: Error) => toast.error(e.message ?? "승인 실패"),
  });
}

export function useRejectBrief() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => adminBriefingApi.reject(id),
    onSuccess: () => {
      toast.success("반려 처리됨");
      qc.invalidateQueries({ queryKey: adminBriefingKeys.all });
    },
    onError: (e: Error) => toast.error(e.message ?? "반려 실패"),
  });
}

export function useDispatchBrief() {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (id: number) => adminBriefingApi.dispatch(id),
    onSuccess: (res) => {
      const detail = typeof res.data === "string" ? res.data : "";
      toast.success(`발송 시도: ${detail}`);
      qc.invalidateQueries({ queryKey: adminBriefingKeys.all });
    },
    onError: (e: Error) => toast.error(e.message ?? "발송 실패"),
  });
}

export function useManualClaim() {
  return useMutation({
    mutationFn: adminBriefingApi.manualClaim,
    onSuccess: (res) =>
      toast.success(`Telegram 매핑: ${res.data ?? "결과 없음"}`),
    onError: (e: Error) => toast.error(e.message ?? "매핑 실패"),
  });
}
