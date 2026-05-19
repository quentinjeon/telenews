'use client';

import { Badge } from '@/components/ui/badge';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { cn } from '@/lib/utils';
import type { DecisionRecord, DecisionType } from '@/entities/user';

interface Props {
  items: DecisionRecord[];
}

const numberFormat = new Intl.NumberFormat('ko-KR');

function fmt(value: number | null | undefined): string {
  if (value == null) return '—';
  return numberFormat.format(value);
}

function decisionVariant(t: DecisionType): 'default' | 'secondary' | 'destructive' {
  switch (t) {
    case 'BUY':
      return 'destructive'; // 한국 관례: 빨강 = 매수/상승
    case 'SELL':
      return 'secondary'; // 파랑/회색 — 매도/하락
    default:
      return 'default';
  }
}

function decisionLabel(t: DecisionType): string {
  switch (t) {
    case 'BUY':
      return '매수';
    case 'SELL':
      return '매도';
    default:
      return '보류';
  }
}

function pnlColor(pnl: number | null): string {
  if (pnl == null) return 'text-muted-foreground';
  if (pnl > 0) return 'text-red-600';
  if (pnl < 0) return 'text-blue-600';
  return 'text-muted-foreground';
}

export function DecisionHistoryTable({ items }: Props) {
  if (items.length === 0) {
    return (
      <div className="rounded-lg border border-dashed p-8 text-center text-sm text-muted-foreground">
        의사결정 이력이 없습니다.
      </div>
    );
  }

  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead className="w-32">기록 시각</TableHead>
          <TableHead className="w-24">종목</TableHead>
          <TableHead className="w-20">유형</TableHead>
          <TableHead className="text-right">수량</TableHead>
          <TableHead className="text-right">단가</TableHead>
          <TableHead className="text-right">평가가</TableHead>
          <TableHead className="text-right">결과(%)</TableHead>
          <TableHead>메모</TableHead>
        </TableRow>
      </TableHeader>
      <TableBody>
        {items.map((d) => (
          <TableRow key={d.id}>
            <TableCell className="text-xs text-muted-foreground">
              {new Date(d.createdAt).toLocaleString('ko-KR', {
                year: 'numeric',
                month: '2-digit',
                day: '2-digit',
                hour: '2-digit',
                minute: '2-digit',
              })}
            </TableCell>
            <TableCell className="font-mono">{d.stockCode}</TableCell>
            <TableCell>
              <Badge variant={decisionVariant(d.decisionType)}>
                {decisionLabel(d.decisionType)}
              </Badge>
            </TableCell>
            <TableCell className="text-right">{fmt(d.quantity)}</TableCell>
            <TableCell className="text-right">{fmt(d.price)}</TableCell>
            <TableCell className="text-right">{fmt(d.resultPrice)}</TableCell>
            <TableCell className={cn('text-right font-medium', pnlColor(d.resultPnlPct))}>
              {d.resultPnlPct != null ? `${Number(d.resultPnlPct).toFixed(2)}%` : '—'}
            </TableCell>
            <TableCell className="text-sm text-muted-foreground">
              {d.memo ?? '—'}
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}
