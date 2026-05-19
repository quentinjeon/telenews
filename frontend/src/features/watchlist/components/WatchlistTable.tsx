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
import { Bell, BellOff, Loader2, Trash2 } from 'lucide-react';
import type { WatchlistItem } from '@/entities/user';
import { useRemoveFromWatchlist, useUpdateWatchlist } from '../hooks/useWatchlist';

interface Props {
  items: WatchlistItem[];
}

export function WatchlistTable({ items }: Props) {
  const update = useUpdateWatchlist();
  const remove = useRemoveFromWatchlist();

  if (items.length === 0) {
    return (
      <div className="rounded-lg border border-dashed p-8 text-center text-sm text-muted-foreground">
        등록된 관심종목이 없습니다.
      </div>
    );
  }

  return (
    <Table>
      <TableHeader>
        <TableRow>
          <TableHead className="w-32">종목코드</TableHead>
          <TableHead>메모</TableHead>
          <TableHead className="w-24 text-center">알림</TableHead>
          <TableHead className="w-24" />
        </TableRow>
      </TableHeader>
      <TableBody>
        {items.map((item) => (
          <TableRow key={item.id}>
            <TableCell className="font-mono">{item.stockCode}</TableCell>
            <TableCell className="text-sm text-muted-foreground">
              {item.memo ?? '—'}
            </TableCell>
            <TableCell className="text-center">
              <Button
                variant="ghost"
                size="sm"
                disabled={update.isPending}
                onClick={() =>
                  update.mutate({
                    stockCode: item.stockCode,
                    request: { alertEnabled: !item.alertEnabled },
                  })
                }
                aria-label={item.alertEnabled ? '알림 끄기' : '알림 켜기'}
              >
                {item.alertEnabled ? (
                  <Bell className="h-4 w-4 text-primary" />
                ) : (
                  <BellOff className="h-4 w-4 text-muted-foreground" />
                )}
              </Button>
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
