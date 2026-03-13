import { Card, CardContent, CardFooter } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';

export const ArticleCardSkeleton = () => {
  return (
    <Card className="overflow-hidden">
      {/* 이미지 스켈레톤 */}
      <Skeleton className="h-48 w-full" />

      <CardContent className="p-4">
        <div className="mb-2 flex items-center gap-2">
          <Skeleton className="h-5 w-16 rounded-full" />
          <Skeleton className="h-5 w-12 rounded-full" />
        </div>
        <Skeleton className="mb-1.5 h-5 w-full" />
        <Skeleton className="mb-1.5 h-5 w-3/4" />
        <Skeleton className="h-4 w-full" />
        <Skeleton className="mt-1 h-4 w-5/6" />
        <div className="mt-2 flex gap-1">
          <Skeleton className="h-5 w-14 rounded-full" />
          <Skeleton className="h-5 w-16 rounded-full" />
          <Skeleton className="h-5 w-12 rounded-full" />
        </div>
      </CardContent>
      <CardFooter className="flex items-center justify-between px-4 pb-3 pt-0">
        <Skeleton className="h-3 w-16" />
        <Skeleton className="h-3 w-20" />
      </CardFooter>
    </Card>
  );
};
