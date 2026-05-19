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
import { useAddPosition } from '../hooks/usePortfolio';

interface Props {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function AddPositionModal({ open, onOpenChange }: Props) {
  const [stockCode, setStockCode] = useState('');
  const [quantity, setQuantity] = useState('');
  const [buyPrice, setBuyPrice] = useState('');
  const [memo, setMemo] = useState('');
  const add = useAddPosition();

  const canSubmit =
    stockCode.trim().length > 0 &&
    Number(quantity) > 0 &&
    Number(buyPrice) > 0;

  const handleSubmit = async () => {
    if (!canSubmit) return;
    await add.mutateAsync(
      {
        stockCode: stockCode.trim().toUpperCase(),
        quantity: Number(quantity),
        buyPrice: Number(buyPrice),
        memo: memo.trim() || undefined,
      },
      {
        onSuccess: (response) => {
          if (response.success) {
            setStockCode('');
            setQuantity('');
            setBuyPrice('');
            setMemo('');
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
          <DialogTitle>매수 기록 추가</DialogTitle>
          <DialogDescription>
            기존 포지션이 있으면 평균 매수가가 자동으로 재계산됩니다.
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
              <Label htmlFor="buyPrice">매수가 (원)</Label>
              <Input
                id="buyPrice"
                type="number"
                min={1}
                placeholder="70000"
                value={buyPrice}
                onChange={(e) => setBuyPrice(e.target.value)}
              />
            </div>
          </div>
          <div>
            <Label htmlFor="memo">메모 (선택)</Label>
            <Input
              id="memo"
              placeholder="장기 보유 — 배당 + 반도체 사이클"
              value={memo}
              onChange={(e) => setMemo(e.target.value)}
            />
          </div>
        </div>
        <DialogFooter>
          <Button variant="outline" onClick={() => onOpenChange(false)}>
            취소
          </Button>
          <Button onClick={handleSubmit} disabled={!canSubmit || add.isPending}>
            {add.isPending ? '추가 중...' : '매수 기록'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
