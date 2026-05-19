'use client';

import { useState } from 'react';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { useRecordDecision } from '../hooks/useDecisions';
import type { DecisionType } from '@/entities/user';

interface Props {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

const DECISION_OPTIONS: { value: DecisionType; label: string }[] = [
  { value: 'BUY', label: '매수' },
  { value: 'SELL', label: '매도' },
  { value: 'HOLD', label: '보류' },
];

export function RecordDecisionModal({ open, onOpenChange }: Props) {
  const [stockCode, setStockCode] = useState('');
  const [decisionType, setDecisionType] = useState<DecisionType>('BUY');
  const [quantity, setQuantity] = useState('');
  const [price, setPrice] = useState('');
  const [memo, setMemo] = useState('');
  const record = useRecordDecision();

  const canSubmit = stockCode.trim().length > 0;

  const handleSubmit = async () => {
    if (!canSubmit) return;
    await record.mutateAsync(
      {
        stockCode: stockCode.trim().toUpperCase(),
        decisionType,
        quantity: quantity ? Number(quantity) : undefined,
        price: price ? Number(price) : undefined,
        memo: memo.trim() || undefined,
      },
      {
        onSuccess: (response) => {
          if (response.success) {
            setStockCode('');
            setQuantity('');
            setPrice('');
            setMemo('');
            setDecisionType('BUY');
            onOpenChange(false);
          }
        },
      },
    );
  };

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>의사결정 기록</DialogTitle>
          <DialogDescription>
            매수/매도/보류 결정과 그 근거를 기록합니다. 결과는 자동으로 평일 18시에 평가됩니다.
          </DialogDescription>
        </DialogHeader>
        <div className="space-y-4">
          <div>
            <Label htmlFor="stockCode">종목 코드</Label>
            <Input
              id="stockCode"
              placeholder="005930"
              value={stockCode}
              onChange={(e) => setStockCode(e.target.value)}
            />
          </div>
          <div>
            <Label htmlFor="decisionType">의사결정 유형</Label>
            <div className="flex gap-2 pt-1">
              {DECISION_OPTIONS.map((opt) => (
                <Button
                  key={opt.value}
                  type="button"
                  variant={decisionType === opt.value ? 'default' : 'outline'}
                  size="sm"
                  onClick={() => setDecisionType(opt.value)}
                >
                  {opt.label}
                </Button>
              ))}
            </div>
          </div>
          {decisionType !== 'HOLD' && (
            <div className="grid grid-cols-2 gap-4">
              <div>
                <Label htmlFor="quantity">수량</Label>
                <Input
                  id="quantity"
                  type="number"
                  min={1}
                  placeholder="10"
                  value={quantity}
                  onChange={(e) => setQuantity(e.target.value)}
                />
              </div>
              <div>
                <Label htmlFor="price">단가 (원)</Label>
                <Input
                  id="price"
                  type="number"
                  min={1}
                  placeholder="70000"
                  value={price}
                  onChange={(e) => setPrice(e.target.value)}
                />
              </div>
            </div>
          )}
          <div>
            <Label htmlFor="memo">메모 / 의사결정 근거</Label>
            <Textarea
              id="memo"
              placeholder="AI 시그널이 BUY 75 점이라 분할 매수"
              value={memo}
              onChange={(e) => setMemo(e.target.value)}
              rows={2}
            />
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            취소
          </Button>
          <Button onClick={handleSubmit} disabled={!canSubmit || record.isPending}>
            {record.isPending ? '기록 중...' : '기록하기'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
