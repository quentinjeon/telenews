'use client';

import { useState } from 'react';
import type { Channel, LicenseTier } from '@/entities/channel';
import { LICENSE_TIER_INFO } from '@/entities/channel';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Switch } from '@/components/ui/switch';
import { Badge } from '@/components/ui/badge';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { useUpdateLicensePolicy } from '../hooks/useChannels';

const TIER_OPTIONS: LicenseTier[] = [
  'OPEN',
  'STANDARD',
  'AI_RESTRICTED',
  'HEADLINE_ONLY',
  'BLOCKED',
];

interface LicensePolicyDialogProps {
  channel: Channel;
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export const LicensePolicyDialog = ({
  channel,
  open,
  onOpenChange,
}: LicensePolicyDialogProps) => {
  const initial = channel.licensePolicy;
  const [tier, setTier] = useState<LicenseTier>(initial.tier);
  const [allowFullContentStorage, setAllowFullContentStorage] = useState(
    initial.allowFullContentStorage,
  );
  const [allowAiInput, setAllowAiInput] = useState(initial.allowAiInput);
  const [allowDerivativeEmbedding, setAllowDerivativeEmbedding] = useState(
    initial.allowDerivativeEmbedding,
  );
  const [allowImageStorage, setAllowImageStorage] = useState(initial.allowImageStorage);
  const [allowImageProxy, setAllowImageProxy] = useState(initial.allowImageProxy);
  const [maxQuoteChars, setMaxQuoteChars] = useState(initial.maxQuoteChars);
  const [retentionDays, setRetentionDays] = useState<number | ''>(initial.retentionDays ?? '');
  const [policyNote, setPolicyNote] = useState(initial.policyNote ?? '');

  const mutation = useUpdateLicensePolicy();

  const handleTierChange = (newTier: LicenseTier) => {
    setTier(newTier);
    // Tier 변경 시 권장 기본값으로 리셋
    switch (newTier) {
      case 'OPEN':
        setAllowFullContentStorage(true);
        setAllowAiInput(true);
        setAllowImageStorage(true);
        setAllowImageProxy(true);
        setMaxQuoteChars(10000);
        break;
      case 'STANDARD':
        setAllowFullContentStorage(false);
        setAllowAiInput(true);
        setAllowImageStorage(true);
        setAllowImageProxy(false);
        setMaxQuoteChars(200);
        break;
      case 'AI_RESTRICTED':
        setAllowFullContentStorage(false);
        setAllowAiInput(false);
        setAllowImageStorage(true);
        setAllowImageProxy(false);
        setMaxQuoteChars(150);
        break;
      case 'HEADLINE_ONLY':
        setAllowFullContentStorage(false);
        setAllowAiInput(false);
        setAllowImageStorage(false);
        setAllowImageProxy(false);
        setMaxQuoteChars(0);
        break;
      case 'BLOCKED':
        setAllowFullContentStorage(false);
        setAllowAiInput(false);
        setAllowImageStorage(false);
        setAllowImageProxy(false);
        setMaxQuoteChars(0);
        break;
    }
  };

  const handleSubmit = () => {
    mutation.mutate(
      {
        id: channel.id,
        data: {
          tier,
          allowFullContentStorage,
          allowAiInput,
          allowDerivativeEmbedding,
          allowImageStorage,
          allowImageProxy,
          maxQuoteChars,
          retentionDays: retentionDays === '' ? null : Number(retentionDays),
          policyNote: policyNote.trim() || null,
        },
      },
      {
        onSuccess: () => onOpenChange(false),
      },
    );
  };

  const tierInfo = LICENSE_TIER_INFO[tier];

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent className="max-h-[90vh] max-w-2xl overflow-y-auto">
        <DialogHeader>
          <DialogTitle>저작권 정책: {channel.name}</DialogTitle>
          <DialogDescription>
            매체별 저작권 표시·이용약관에 따라 본문 저장·AI 입력·이미지 처리를 제어합니다.
          </DialogDescription>
        </DialogHeader>

        <div className="space-y-6 py-2">
          {/* Tier 선택 */}
          <div className="space-y-2">
            <Label>라이선스 등급</Label>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-5">
              {TIER_OPTIONS.map((t) => {
                const info = LICENSE_TIER_INFO[t];
                const selected = t === tier;
                return (
                  <button
                    key={t}
                    type="button"
                    onClick={() => handleTierChange(t)}
                    className={`rounded-md border px-3 py-2 text-xs font-medium transition ${
                      selected
                        ? `${info.badgeClass} ring-2 ring-offset-1 ring-current`
                        : 'border-muted hover:bg-muted/50'
                    }`}
                  >
                    {info.label}
                  </button>
                );
              })}
            </div>
            <p className="text-xs text-muted-foreground">{tierInfo.description}</p>
          </div>

          {/* 세부 옵션 */}
          <div className="space-y-3 rounded-lg border p-4">
            <h4 className="text-sm font-semibold">세부 옵션</h4>

            <PolicySwitch
              id="full-content"
              label="본문 전문 저장"
              hint="articles.full_content 컬럼에 본문 전문을 저장"
              checked={allowFullContentStorage}
              onCheckedChange={setAllowFullContentStorage}
            />
            <PolicySwitch
              id="ai-input"
              label="LLM에 본문 입력"
              hint="OFF면 헤드라인 + RSS description만 요약 입력으로 사용"
              checked={allowAiInput}
              onCheckedChange={setAllowAiInput}
            />
            <PolicySwitch
              id="derivative-embedding"
              label="자체 요약 임베딩"
              hint="자체 생성한 요약문을 임베딩/RAG에 사용"
              checked={allowDerivativeEmbedding}
              onCheckedChange={setAllowDerivativeEmbedding}
            />
            <PolicySwitch
              id="image-storage"
              label="썸네일 URL 저장"
              hint="원문 호스트 핫링크"
              checked={allowImageStorage}
              onCheckedChange={setAllowImageStorage}
            />
            <PolicySwitch
              id="image-proxy"
              label="이미지 자체 호스트 프록시"
              hint="OFF면 원문 URL 직접 노출, ON이면 자체 캐시 (제3자 권리 위험)"
              checked={allowImageProxy}
              onCheckedChange={setAllowImageProxy}
            />

            <div className="space-y-1">
              <Label htmlFor="max-quote">발췌 최대 길이 (자)</Label>
              <Input
                id="max-quote"
                type="number"
                min={0}
                max={10000}
                value={maxQuoteChars}
                onChange={(e) => setMaxQuoteChars(Number(e.target.value))}
              />
              <p className="text-xs text-muted-foreground">
                저장·노출 허용 발췌 길이. 0은 헤드라인만, 200 권장.
              </p>
            </div>

            <div className="space-y-1">
              <Label htmlFor="retention-days">보존 기간 (일, 비우면 무기한)</Label>
              <Input
                id="retention-days"
                type="number"
                min={1}
                value={retentionDays}
                onChange={(e) =>
                  setRetentionDays(e.target.value === '' ? '' : Number(e.target.value))
                }
                placeholder="예: 30"
              />
              <p className="text-xs text-muted-foreground">
                만료 시 본문·요약을 마스킹 (배치는 Phase 2에서 추가 예정).
              </p>
            </div>

            <div className="space-y-1">
              <Label htmlFor="policy-note">정책 메모</Label>
              <Textarea
                id="policy-note"
                value={policyNote}
                onChange={(e) => setPolicyNote(e.target.value)}
                placeholder="약관 URL / 결정 근거 / 협의 메모"
                rows={2}
              />
            </div>
          </div>

          {/* 현재 효과 미리보기 */}
          <div className="rounded-lg border border-dashed p-3 text-xs">
            <p className="mb-2 font-semibold">예상 동작</p>
            <ul className="space-y-1 text-muted-foreground">
              <li>
                · 본문 전문 저장: {' '}
                <Badge variant="outline" className="text-xs">
                  {allowFullContentStorage ? '예' : '아니오 (RSS 요약만 저장)'}
                </Badge>
              </li>
              <li>
                · AI 요약 호출:{' '}
                <Badge variant="outline" className="text-xs">
                  {tier === 'BLOCKED'
                    ? '안 함'
                    : allowAiInput
                      ? '본문으로 요약'
                      : '헤드라인 + 발췌만'}
                </Badge>
              </li>
              <li>
                · 썸네일:{' '}
                <Badge variant="outline" className="text-xs">
                  {!allowImageStorage
                    ? '저장 안 함'
                    : allowImageProxy
                      ? '자체 캐시'
                      : '원문 핫링크'}
                </Badge>
              </li>
            </ul>
          </div>
        </div>

        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            취소
          </Button>
          <Button onClick={handleSubmit} disabled={mutation.isPending}>
            {mutation.isPending ? '저장 중...' : '저장'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
};

interface PolicySwitchProps {
  id: string;
  label: string;
  hint: string;
  checked: boolean;
  onCheckedChange: (checked: boolean) => void;
}

const PolicySwitch = ({ id, label, hint, checked, onCheckedChange }: PolicySwitchProps) => (
  <div className="flex items-start justify-between gap-3">
    <div className="flex-1">
      <Label htmlFor={id} className="cursor-pointer">
        {label}
      </Label>
      <p className="text-xs text-muted-foreground">{hint}</p>
    </div>
    <Switch id={id} checked={checked} onCheckedChange={onCheckedChange} />
  </div>
);
