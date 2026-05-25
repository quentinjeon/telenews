"use client";

/**
 * ManualClaimForm — bot polling 미구현 동안 운영자가 수동으로 Telegram chat_id
 * 를 매핑하는 폼.
 *
 * 사용 시나리오:
 *  1. 사용자가 /onboarding 에서 deep link 발급
 *  2. 사용자가 텔레그램에서 봇 시작 → 자신의 username 을 운영자에게 전달
 *  3. 운영자가 사용자의 telegram chat_id 를 알아내서 (BotFather 또는 수동)
 *     이 폼으로 매핑
 *  4. 매핑 후 brief 발송 가능
 *
 * Stage 2 (bot polling) 이후엔 이 폼은 fallback 으로만 남음.
 */
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { useManualClaim } from "../hooks/useAdminBriefings";

export function ManualClaimForm() {
  const [token, setToken] = useState("");
  const [chatId, setChatId] = useState("");
  const [username, setUsername] = useState("");
  const claim = useManualClaim();

  const submit = (e: React.FormEvent) => {
    e.preventDefault();
    const cid = Number.parseInt(chatId, 10);
    if (!token.trim() || Number.isNaN(cid)) return;
    claim.mutate(
      {
        token: token.trim(),
        chatId: cid,
        telegramUsername: username.trim() || undefined,
      },
      {
        onSuccess: () => {
          setToken("");
          setChatId("");
          setUsername("");
        },
      },
    );
  };

  return (
    <form
      onSubmit={submit}
      className="space-y-3 rounded-lg border border-border bg-card p-4"
    >
      <div className="flex flex-col gap-2 md:flex-row md:items-end">
        <div className="flex-1">
          <Label htmlFor="link-token" className="text-xs">
            Link token (사용자가 발급한 것)
          </Label>
          <Input
            id="link-token"
            value={token}
            onChange={(e) => setToken(e.target.value)}
            placeholder="d5-uSTdCedeniglJ1fExaTLDYmanoqx5nQRrSHTr"
            className="font-mono text-xs"
          />
        </div>
        <div className="w-full md:w-44">
          <Label htmlFor="chat-id" className="text-xs">
            Telegram chat_id
          </Label>
          <Input
            id="chat-id"
            value={chatId}
            onChange={(e) => setChatId(e.target.value)}
            placeholder="999999"
            className="font-mono text-xs"
            inputMode="numeric"
          />
        </div>
        <div className="w-full md:w-44">
          <Label htmlFor="tg-username" className="text-xs">
            Username (선택)
          </Label>
          <Input
            id="tg-username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            placeholder="kim_jusik"
            className="text-xs"
          />
        </div>
        <Button type="submit" disabled={claim.isPending}>
          {claim.isPending ? "매핑 중..." : "매핑"}
        </Button>
      </div>
      <p className="text-xs text-muted-foreground">
        ※ 봇 자동 polling 도입 전 임시 매핑용. Stage 2 이후엔 사용자 deep link
        클릭 시 자동 처리됨.
      </p>
    </form>
  );
}
