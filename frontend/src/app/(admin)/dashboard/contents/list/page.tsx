'use client';

import { useState } from 'react';
import Link from 'next/link';
import { useGeneratedContents, useContentJob } from '@/features/content/hooks/useContentJobs';
import { GeneratedContentViewer } from '@/features/content/components/GeneratedContentViewer';
import { ContentPipelineTrace } from '@/features/content/components/ContentPipelineTrace';
import { CONTENT_STATUS_MAP, OUTPUT_FORMAT_MAP, type ContentStatus } from '@/entities/content';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';

const STATUS_FILTERS: { value: ContentStatus | ''; label: string }[] = [
  { value: '', label: '전체' },
  { value: 'DRAFT', label: '초안' },
  { value: 'APPROVED', label: '승인됨' },
  { value: 'REJECTED', label: '반려됨' },
  { value: 'PUBLISHED', label: '발행됨' },
];

export default function ContentsListPage() {
  const [statusFilter, setStatusFilter] = useState<ContentStatus | ''>('');
  const [selectedContentId, setSelectedContentId] = useState<number | null>(null);
  const [detailTab, setDetailTab] = useState<'content' | 'pipeline'>('content');

  const { data, isLoading } = useGeneratedContents(0, 20, statusFilter || undefined);
  const contents = data?.data ?? [];

  const selectedContent = selectedContentId
    ? contents.find((c) => c.id === selectedContentId)
    : null;

  // 파이프라인 추적을 위해 jobId로 ContentJob 전체 조회
  const { data: jobData } = useContentJob(selectedContent?.jobId ?? 0)
  const selectedJob = jobData?.data ?? null;

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-2xl font-bold">생성된 콘텐츠</h1>
          <p className="text-muted-foreground mt-1">AI가 생성한 콘텐츠를 검토하고 승인/반려합니다.</p>
        </div>
        <Link href="/dashboard/contents">
          <Button>+ 새 콘텐츠 만들기</Button>
        </Link>
      </div>

      {/* 상태 필터 탭 */}
      <div className="flex gap-2">
        {STATUS_FILTERS.map((f) => (
          <button
            key={f.value}
            onClick={() => {
              setStatusFilter(f.value);
              setSelectedContentId(null);
            }}
            className={`px-3 py-1.5 rounded-lg text-sm font-medium transition-colors ${
              statusFilter === f.value
                ? 'bg-primary text-primary-foreground'
                : 'bg-muted text-muted-foreground hover:bg-muted/80'
            }`}
          >
            {f.label}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* 목록 패널 */}
        <div className="space-y-3">
          {isLoading ? (
            Array.from({ length: 5 }).map((_, i) => (
              <div key={i} className="h-24 bg-muted animate-pulse rounded-xl" />
            ))
          ) : contents.length === 0 ? (
            <p className="text-center text-muted-foreground py-12 text-sm">
              생성된 콘텐츠가 없습니다.
            </p>
          ) : (
            contents.map((content) => (
              <Card
                key={content.id}
                className={`cursor-pointer transition-all hover:shadow-md ${
                  selectedContentId === content.id ? 'ring-2 ring-primary' : ''
                }`}
                onClick={() => {
                  setSelectedContentId(content.id);
                  setDetailTab('content');
                }}
              >
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm line-clamp-1">
                    {OUTPUT_FORMAT_MAP[content.outputFormat]}
                  </CardTitle>
                </CardHeader>
                <CardContent>
                  <p className="text-xs text-muted-foreground line-clamp-2">
                    {content.contentBody.slice(0, 100)}...
                  </p>
                  <div className="flex items-center gap-2 mt-2">
                    <span className="text-xs px-2 py-0.5 rounded-full bg-muted font-medium">
                      {CONTENT_STATUS_MAP[content.status]}
                    </span>
                    {content.qualityScore != null && (
                      <span className="text-xs text-muted-foreground">
                        품질 {(content.qualityScore * 100).toFixed(0)}%
                      </span>
                    )}
                  </div>
                </CardContent>
              </Card>
            ))
          )}
        </div>

        {/* 상세 패널 */}
        <div className="lg:col-span-2">
          {selectedContent ? (
            <Card>
              <CardHeader className="pb-0">
                <div className="flex items-center justify-between">
                  <CardTitle className="text-base">
                    {OUTPUT_FORMAT_MAP[selectedContent.outputFormat]} 상세
                  </CardTitle>
                  {/* 탭: 콘텐츠 / 파이프라인 추적 */}
                  <div className="flex gap-1 rounded-lg bg-muted p-1 text-xs">
                    <button
                      onClick={() => setDetailTab('content')}
                      className={`px-3 py-1 rounded-md font-medium transition-colors ${
                        detailTab === 'content'
                          ? 'bg-background shadow-sm'
                          : 'text-muted-foreground hover:text-foreground'
                      }`}
                    >
                      콘텐츠
                    </button>
                    <button
                      onClick={() => setDetailTab('pipeline')}
                      className={`px-3 py-1 rounded-md font-medium transition-colors ${
                        detailTab === 'pipeline'
                          ? 'bg-background shadow-sm'
                          : 'text-muted-foreground hover:text-foreground'
                      }`}
                    >
                      파이프라인 추적
                    </button>
                  </div>
                </div>
              </CardHeader>
              <CardContent className="pt-4">
                {detailTab === 'content' ? (
                  <GeneratedContentViewer content={selectedContent} />
                ) : selectedJob ? (
                  <ContentPipelineTrace job={selectedJob} />
                ) : (
                  <div className="text-center py-8 text-sm text-muted-foreground">
                    불러오는 중...
                  </div>
                )}
              </CardContent>
            </Card>
          ) : (
            <div className="h-full flex items-center justify-center text-muted-foreground border-2 border-dashed rounded-xl min-h-[400px]">
              <p className="text-sm">왼쪽 목록에서 콘텐츠를 선택하세요</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
