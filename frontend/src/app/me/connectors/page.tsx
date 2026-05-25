'use client';

import { useState } from 'react';
import {
  Mail,
  Send,
  Check,
  X,
  Loader2,
  Info,
  ExternalLink,
} from 'lucide-react';
import { Card, CardContent } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Button } from '@/components/ui/button';
import { Switch } from '@/components/ui/switch';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';

/**
 * /me/connectors — 사용자 알림 채널 (이메일 / 텔레그램) 연결 관리.
 *
 * Brief 발송용 — Trigger Engine 에서 사용자의 관심종목 시그널이 발동하면
 * 여기 등록한 채널로 발송됨. 백엔드 API 가 붙기 전까지는 UI-only stub
 * (저장 시 toast 만, 실제 persist 없음).
 *
 * 디자인: brand canon v2 mobile-first.
 * - 카드 = ring-1 ring-foreground/10
 * - 본문 ≥ text-sm (14px), 캡션 ≥ text-xs (12px)
 * - 터치 타겟 ≥ 40×40
 */
export default function ConnectorsPage() {
  const [email, setEmail] = useState('');
  const [emailEnabled, setEmailEnabled] = useState(true);
  const [emailVerified] = useState(false); // 실제로는 백엔드에서 verify 상태

  const [telegramChatId, setTelegramChatId] = useState('');
  const [telegramEnabled, setTelegramEnabled] = useState(true);
  const [telegramConnected] = useState(false);

  const [saving, setSaving] = useState(false);
  const [savedAt, setSavedAt] = useState<Date | null>(null);

  const handleSave = async () => {
    setSaving(true);
    // TODO: 백엔드 API 연결 — POST /api/v1/me/connectors
    await new Promise((r) => setTimeout(r, 600));
    setSavedAt(new Date());
    setSaving(false);
  };

  const emailValid = !email || /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
  const telegramValid = !telegramChatId || /^-?\d{5,}$/.test(telegramChatId);

  return (
    <div className="space-y-6 pb-24 md:pb-6">
      {/* 페이지 헤더 */}
      <header>
        <h1 className="flex items-center gap-2 text-xl font-bold tracking-tight sm:text-2xl">
          <span aria-hidden="true">📡</span>
          알림 채널 연결
        </h1>
        <p className="mt-1 text-xs text-muted-foreground sm:text-sm">
          관심종목에 시그널이 잡힐 때마다 등록한 채널로 Brief 가 전송됩니다.
        </p>
      </header>

      {/* 안내 */}
      <div className="flex items-start gap-2 rounded-lg border border-dashed border-border bg-muted/40 p-3 text-xs text-muted-foreground sm:text-sm">
        <Info className="mt-0.5 h-4 w-4 shrink-0" />
        <p>
          백엔드 발송 파이프라인 (Stage 1 Trigger Engine) 완료 후 실제 발송이 활성화됩니다.
          지금은 채널 정보만 저장됩니다.
        </p>
      </div>

      {/* 이메일 카드 */}
      <ConnectorCard
        icon={<Mail className="h-5 w-5" />}
        title="이메일"
        description="가장 안정적인 채널. Brief HTML 본문이 도착합니다."
        connected={emailVerified}
        enabled={emailEnabled}
        onToggle={setEmailEnabled}
      >
        <div className="space-y-2">
          <Label htmlFor="email-input" className="text-xs sm:text-sm">
            이메일 주소
          </Label>
          <Input
            id="email-input"
            type="email"
            placeholder="you@example.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            className={cn(!emailValid && 'border-destructive')}
            inputMode="email"
            autoComplete="email"
          />
          {!emailValid && (
            <p className="text-xs text-destructive">올바른 이메일 형식이 아닙니다.</p>
          )}
        </div>
      </ConnectorCard>

      {/* 텔레그램 카드 */}
      <ConnectorCard
        icon={<Send className="h-5 w-5" />}
        title="텔레그램"
        description="실시간 푸시. Chat ID 가 필요합니다."
        connected={telegramConnected}
        enabled={telegramEnabled}
        onToggle={setTelegramEnabled}
      >
        <div className="space-y-2">
          <Label htmlFor="telegram-input" className="text-xs sm:text-sm">
            Chat ID
          </Label>
          <Input
            id="telegram-input"
            type="text"
            placeholder="123456789 또는 -1001234567890"
            value={telegramChatId}
            onChange={(e) => setTelegramChatId(e.target.value)}
            className={cn(!telegramValid && 'border-destructive')}
            inputMode="numeric"
          />
          {!telegramValid && (
            <p className="text-xs text-destructive">숫자만 (그룹은 - 부호 포함).</p>
          )}
          <a
            href="https://core.telegram.org/bots/features#chat-id"
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1 text-xs text-primary underline-offset-4 hover:underline"
          >
            <ExternalLink className="h-3 w-3" />
            Chat ID 알아내는 법
          </a>
        </div>
      </ConnectorCard>

      {/* 저장 — 모바일 sticky bottom (BottomNav 위), 데스크톱 inline */}
      <div
        className="fixed inset-x-0 z-30 flex justify-end gap-2 border-t bg-background/95 px-3 py-3 backdrop-blur md:static md:border-0 md:bg-transparent md:px-0 md:py-0"
        style={{
          bottom: 'calc(3.5rem + env(safe-area-inset-bottom, 0px))',
        }}
      >
        {savedAt && (
          <span className="hidden items-center text-xs text-muted-foreground sm:flex">
            저장됨 · {savedAt.toLocaleTimeString('ko-KR', { hour: '2-digit', minute: '2-digit' })}
          </span>
        )}
        <Button
          onClick={handleSave}
          disabled={saving || !emailValid || !telegramValid}
          className="h-10 min-w-[120px]"
        >
          {saving ? (
            <>
              <Loader2 className="mr-1.5 h-4 w-4 animate-spin" />
              저장 중...
            </>
          ) : savedAt ? (
            <>
              <Check className="mr-1.5 h-4 w-4" />
              저장됨
            </>
          ) : (
            '저장'
          )}
        </Button>
      </div>
    </div>
  );
}

interface ConnectorCardProps {
  icon: React.ReactNode;
  title: string;
  description: string;
  connected: boolean;
  enabled: boolean;
  onToggle: (v: boolean) => void;
  children: React.ReactNode;
}

function ConnectorCard({
  icon,
  title,
  description,
  connected,
  enabled,
  onToggle,
  children,
}: ConnectorCardProps) {
  return (
    <Card>
      <CardContent className="space-y-3 p-4 sm:p-5">
        {/* 헤더 — 아이콘 + 타이틀 + 연결상태 + 알림 토글 */}
        <div className="flex items-start gap-3">
          <span className="grid h-9 w-9 shrink-0 place-items-center rounded-lg bg-muted text-muted-foreground sm:h-10 sm:w-10">
            {icon}
          </span>
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2">
              <h2 className="text-sm font-bold sm:text-base">{title}</h2>
              <ConnectionBadge connected={connected} />
            </div>
            <p className="mt-0.5 text-xs text-muted-foreground sm:text-sm">
              {description}
            </p>
          </div>
          <Switch
            checked={enabled}
            onCheckedChange={onToggle}
            aria-label={`${title} 알림 받기`}
          />
        </div>
        {/* 입력 영역 */}
        <div className="pt-1">{children}</div>
      </CardContent>
    </Card>
  );
}

function ConnectionBadge({ connected }: { connected: boolean }) {
  return connected ? (
    <Badge variant="outline" className="text-[11px] text-emerald-700">
      <Check className="mr-0.5 h-2.5 w-2.5" />
      연결됨
    </Badge>
  ) : (
    <Badge variant="outline" className="text-[11px] text-muted-foreground">
      <X className="mr-0.5 h-2.5 w-2.5" />
      미연결
    </Badge>
  );
}
