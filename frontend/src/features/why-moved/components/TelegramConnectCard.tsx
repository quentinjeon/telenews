"use client";

/**
 * TelegramConnectCard — Onboarding Step 1 에서 사용자가 Telegram 채널을
 * 선택했을 때 노출. 백엔드에서 deep link 토큰을 받아 사용자에게 클릭 가능한
 * "Telegram 에서 봇 시작 →" 링크를 보여준다.
 *
 * 흐름:
 *   mount → useCreateTelegramLink (한 번만)
 *   useTelegramLinkStatus (5s 폴링) → linked 되면 "연결 완료" UI 로 swap
 *
 * Bot polling 미구현 동안: 사용자가 봇을 시작해도 chat_id 가 자동으로 안 들어옴.
 * 운영자가 /dashboard/briefings 에서 manual-claim 으로 채워야 함. UI 는 그래도
 * 사용자에게 "기다리는 중" 으로 보임 → 운영자가 매핑하면 polling 으로 자동 갱신.
 *
 * PRD: Docs/prd/20260525-p0-team-assignment-and-w1-execution-prd.md §3 D3
 */
import { useEffect } from "react";
import { Check, ExternalLink, Loader2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import {
  useCreateTelegramLink,
  useTelegramLinkStatus,
} from "../hooks/useTelegramLink";

export interface TelegramConnectCardProps {
  enabled: boolean;
}

export function TelegramConnectCard({ enabled }: TelegramConnectCardProps) {
  const { data: statusResp, isLoading: statusLoading } =
    useTelegramLinkStatus(enabled);
  const create = useCreateTelegramLink();

  // 처음 mount 시 한 번 발급. 이미 linked 인 경우엔 굳이 발급하지 않음.
  useEffect(() => {
    if (!enabled) return;
    if (statusLoading) return;
    if (statusResp?.success && statusResp.data?.linked) return;
    if (create.isSuccess || create.isPending) return;
    create.mutate();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [enabled, statusLoading, statusResp?.data?.linked]);

  if (!enabled) return null;

  const linked = statusResp?.success && statusResp.data?.linked === true;
  const username = statusResp?.success ? statusResp.data?.telegramUsername : null;
  const deepLink = create.data?.success ? create.data.data?.deepLink : null;

  return (
    <div className="rounded-lg border border-border bg-muted/30 p-4">
      {linked ? (
        <div className="flex items-center gap-3">
          <span className="grid h-9 w-9 shrink-0 place-items-center rounded-full bg-teal-100">
            <Check className="h-4 w-4 text-teal-700" />
          </span>
          <div>
            <p className="text-sm font-semibold">Telegram 봇 연결 완료</p>
            <p className="mt-0.5 text-xs text-muted-foreground">
              {username ? `@${username}` : "사용자 확인됨"} — 이제 트리거가
              잡히면 이 채팅으로 Brief 가 도착합니다.
            </p>
          </div>
        </div>
      ) : create.isPending || (!deepLink && !create.isError) ? (
        <div className="flex items-center gap-3 text-sm text-muted-foreground">
          <Loader2 className="h-4 w-4 animate-spin" />
          <span>Telegram 봇 연결 링크 생성 중...</span>
        </div>
      ) : create.isError ? (
        <div className="flex flex-col gap-2 text-sm">
          <p className="text-destructive">
            Telegram 봇 연결 링크 생성에 실패했습니다.
          </p>
          <Button
            type="button"
            size="sm"
            variant="outline"
            onClick={() => create.mutate()}
          >
            다시 시도
          </Button>
        </div>
      ) : (
        <div className="space-y-3">
          <p className="text-sm">
            <strong>다음 버튼을 누르면 Telegram 앱이 열립니다.</strong>{" "}
            나오는 봇 화면에서 <code className="rounded bg-muted px-1.5 py-0.5 font-mono text-xs">START</code>{" "}
            를 누르세요.
          </p>
          {deepLink ? (
            <a
              href={deepLink}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex h-10 items-center justify-center gap-2 rounded-md bg-foreground px-4 text-sm font-medium text-background hover:bg-foreground/90"
            >
              <ExternalLink className="h-4 w-4" />
              Telegram 에서 봇 시작
            </a>
          ) : null}
          <p className="text-xs text-muted-foreground">
            연결 후 자동으로 다음 단계로 진행됩니다 · 5초마다 확인 중...
          </p>
        </div>
      )}
    </div>
  );
}
