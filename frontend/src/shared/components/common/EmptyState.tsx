import { Inbox } from 'lucide-react';

interface EmptyStateProps {
  title?: string;
  description?: string;
}

export const EmptyState = ({
  title = '뉴스가 없습니다',
  description = '아직 수집된 뉴스가 없거나, 선택한 필터에 해당하는 뉴스가 없습니다.',
}: EmptyStateProps) => {
  return (
    <div className="flex flex-col items-center justify-center gap-4 py-20 text-center">
      <Inbox className="h-12 w-12 text-muted-foreground/50" />
      <div>
        <h3 className="text-lg font-semibold text-foreground">{title}</h3>
        <p className="mt-1 text-sm text-muted-foreground">{description}</p>
      </div>
    </div>
  );
};
