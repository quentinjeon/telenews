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
    <>
      {/* 모바일: 카드 리스트 — brand canon v2 mobile spec
          (테이블이 모바일에서 가로 스크롤 발생 + 정보 식별 어려움) */}
      <ul className="flex flex-col gap-2 md:hidden">
        {items.map((item) => (
          <li
            key={item.id}
            className="flex items-center gap-3 rounded-xl bg-card p-3 ring-1 ring-foreground/10"
          >
            {/* 좌측 letter avatar — brand canon: 카테고리 chip 없는 단순 letter */}
            <div className="grid h-10 w-10 shrink-0 place-items-center rounded-lg bg-muted text-sm font-bold tracking-tight text-foreground">
              {item.stockCode.slice(0, 1)}
            </div>
            {/* 가운데: 종목코드 + 메모 */}
            <div className="min-w-0 flex-1">
              <div className="font-mono text-sm font-semibold">
                {item.stockCode}
              </div>
              {item.memo && (
                <div className="mt-0.5 truncate text-[11px] text-muted-foreground">
                  {item.memo}
                </div>
              )}
            </div>
            {/* 우측: 알림 toggle + 삭제 */}
            <div className="flex shrink-0 items-center gap-0.5">
              <Button
                variant="ghost"
                size="icon"
                className="h-10 w-10"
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
              <Button
                variant="ghost"
                size="icon"
                className="h-10 w-10"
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
            </div>
          </li>
        ))}
      </ul>

      {/* 데스크톱(md+): 기존 테이블 */}
      <Table className="hidden md:table">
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
    </>
  );
}
