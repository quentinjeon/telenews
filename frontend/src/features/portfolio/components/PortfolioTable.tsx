'use client';

import { Button } from '@/components/ui/button';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { Loader2, Trash2 } from 'lucide-react';
import { cn } from '@/lib/utils';
import type { PortfolioItem } from '@/entities/user';
import { useRemovePortfolio } from '../hooks/usePortfolio';

interface Props {
  items: PortfolioItem[];
}

const numberFormat = new Intl.NumberFormat('ko-KR');

function fmt(value: number | null | undefined): string {
  if (value == null) return '—';
  return numberFormat.format(value);
}

function pnlColor(pnl: number | null): string {
  if (pnl == null) return 'text-muted-foreground';
  if (pnl > 0) return 'text-red-600';
  if (pnl < 0) return 'text-blue-600';
  return 'text-muted-foreground';
}

export function PortfolioTable({ items }: Props) {
  const remove = useRemovePortfolio();

  if (items.length === 0) {
    return (
      <div className="rounded-lg border border-dashed p-8 text-center text-sm text-muted-foreground">
        등록된 포지션이 없습니다.
      </div>
    );
  }

  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead className="w-28">종목코드</TableHead>
          <TableHead className="text-right">수량</TableHead>
          <TableHead className="text-right">평균 매수가</TableHead>
          <TableHead className="text-right">현재가</TableHead>
          <TableHead className="text-right">평가금액</TableHead>
          <TableHead className="text-right">손익률</TableHead>
          <TableHead className="w-16" />
        </TableRow>
      </TableHeader>
      <TableBody>
        {items.map((item) => (
          <TableRow key={item.id}>
            <TableCell className="font-mono">{item.stockCode}</TableCell>
            <TableCell className="text-right">{fmt(item.quantity)}</TableCell>
            <TableCell className="text-right">{fmt(item.avgBuyPrice)}</TableCell>
            <TableCell className="text-right">{fmt(item.currentPrice)}</TableCell>
            <TableCell className="text-right">{fmt(item.marketValue)}</TableCell>
            <TableCell className={cn('text-right font-medium', pnlColor(item.pnlPct))}>
              {item.pnlPct != null ? `${item.pnlPct.toFixed(2)}%` : '—'}
            </TableCell>
            <TableCell className="text-right">
              <Button
                variant="ghost"
                size="sm"
                disabled={remove.isPending}
                onClick={() => remove.mutate(item.stockCode)}
                aria-label="삭제"
              >
                {remove.isPending ? (
                  <Loader2 className="h-4 w-4 animate-spin" />
                ) : (
                  <Trash2 className="h-4 w-4 text-destructive" />
                )}
              </Button>
            </TableCell>
          </TableRow>
        ))}
      </TableBody>
    </Table>
  );
}
