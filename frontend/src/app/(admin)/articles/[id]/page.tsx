'use client';

import { use } from 'react';
import { ArticleDetail } from '@/features/articles/components/ArticleDetail';

interface ArticlePageProps {
  params: Promise<{ id: string }>;
}

export default function ArticlePage({ params }: ArticlePageProps) {
  const { id } = use(params);
  const articleId = parseInt(id, 10);

  if (isNaN(articleId) || articleId <= 0) {
    return (
      <div className="flex flex-col items-center justify-center gap-4 py-20">
        <h2 className="text-xl font-bold">잘못된 요청입니다</h2>
        <p className="text-muted-foreground">올바른 뉴스 ID를 입력해주세요.</p>
      </div>
    );
  }

  return (
    <div className="px-4 py-6 sm:px-6 lg:px-8">
      <ArticleDetail articleId={articleId} />
    </div>
  );
}
