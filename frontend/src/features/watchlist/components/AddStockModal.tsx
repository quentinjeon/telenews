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
import { useAddToWatchlist } from '../hooks/useWatchlist';

interface Props {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}

export function AddStockModal({ open, onOpenChange }: Props) {
  const [stockCode, setStockCode] = useState('');
  const [memo, setMemo] = useState('');
  const add = useAddToWatchlist();

  const handleSubmit = async () => {
    if (!stockCode.trim()) return;
    await add.mutateAsync(
      {
        stockCode: stockCode.trim().toUpperCase(),
        memo: memo.trim() || undefined,
      },
      {
        onSuccess: (response) => {
          if (response.success) {
            setStockCode('');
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
          <DialogTitle>관심종목 추가</DialogTitle>
          <DialogDescription>
            종목 코드(예: 005930)와 선택적으로 메모를 입력하세요.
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
            <Label htmlFor="memo">메모 (선택)</Label>
            <Textarea
              id="memo"
              placeholder="삼성전자 — 반도체 사이클 관찰"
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
          <Button
            onClick={handleSubmit}
            disabled={!stockCode.trim() || add.isPending}
          >
            {add.isPending ? '추가 중...' : '추가'}
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
