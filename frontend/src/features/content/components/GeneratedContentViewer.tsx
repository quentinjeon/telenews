'use client';

import { type FC, useState } from 'react';
import type { GeneratedContent, TwitterMeta, BlogMeta } from '@/entities/content';
import { CONTENT_STATUS_MAP } from '@/entities/content';
import { Button } from '@/components/ui/button';
import { Textarea } from '@/components/ui/textarea';
import {
  useApproveContent,
  useRejectContent,
  useEditContent,
  useDeleteContent,
} from '../hooks/useContentJobs';
import { toast } from 'sonner';

interface GeneratedContentViewerProps {
  content: GeneratedContent;
}

export const GeneratedContentViewer: FC<GeneratedContentViewerProps> = ({ content }) => {
  const [isEditing, setIsEditing] = useState(false);
  const [editedBody, setEditedBody] = useState(content.editedBody ?? content.contentBody);
  const [rejectReason, setRejectReason] = useState('');
  const [showRejectInput, setShowRejectInput] = useState(false);

  const approveMutation = useApproveContent();
  const rejectMutation = useRejectContent();
  const editMutation = useEditContent();
  const deleteMutation = useDeleteContent();

  const effectiveBody = content.isEdited && content.editedBody ? content.editedBody : content.contentBody;

  const handleSaveEdit = () => {
    editMutation.mutate({ id: content.id, editedBody }, {
      onSuccess: () => setIsEditing(false),
    });
  };

  const handleReject = () => {
    if (!rejectReason.trim()) {
      toast.error('반려 사유를 입력해주세요');
      return;
    }
    rejectMutation.mutate({ id: content.id, reason: rejectReason });
    setShowRejectInput(false);
  };

  // PRD 20260518-content-make-stabilization-prd.md F5: Soft Delete
  // 2단계 확인 (window.confirm) — 실수 방지
  const handleDelete = () => {
    if (!window.confirm('이 콘텐츠를 삭제하시겠습니까? (Soft Delete — 복구는 DB SQL 로만 가능)')) {
      return;
    }
    deleteMutation.mutate(content.id);
  };

  return (
    <div className="space-y-4">
      {/* 상태 배지 */}
      <div className="flex items-center justify-between">
        <div className="flex items-center gap-2">
          <span className="text-sm font-medium text-muted-foreground">상태:</span>
          <span className="text-sm font-semibold">{CONTENT_STATUS_MAP[content.status]}</span>
          {content.qualityScore != null && (
            <span className="text-xs text-muted-foreground">
              품질 {(content.qualityScore * 100).toFixed(0)}%
            </span>
          )}
        </div>

        {/* 액션 버튼 영역 */}
        <div className="flex items-center gap-2">
          {/* 승인/반려/편집 — DRAFT 상태에서만 */}
          {content.status === 'DRAFT' && (
            <>
              <Button
                variant="outline"
                size="sm"
                onClick={() => setIsEditing((v) => !v)}
              >
                {isEditing ? '편집 취소' : '편집'}
              </Button>
              <Button
                variant="outline"
                size="sm"
                className="text-red-600 border-red-300 hover:bg-red-50"
                onClick={() => setShowRejectInput((v) => !v)}
              >
                반려
              </Button>
              <Button
                size="sm"
                className="bg-green-600 hover:bg-green-700 text-white"
                onClick={() => approveMutation.mutate(content.id)}
                disabled={approveMutation.isPending}
              >
                승인
              </Button>
            </>
          )}
          {/* 삭제 — 모든 상태에서 가능 (Soft Delete) */}
          <Button
            variant="outline"
            size="sm"
            className="text-red-700 border-red-400 hover:bg-red-50"
            onClick={handleDelete}
            disabled={deleteMutation.isPending}
            title="콘텐츠 Soft Delete"
          >
            삭제
          </Button>
        </div>
      </div>

      {/* 반려 사유 입력 */}
      {showRejectInput && (
        <div className="flex gap-2">
          <input
            className="flex-1 border rounded px-3 py-1.5 text-sm"
            placeholder="반려 사유를 입력하세요"
            value={rejectReason}
            onChange={(e) => setRejectReason(e.target.value)}
          />
          <Button size="sm" variant="destructive" onClick={handleReject}>
            반려 확인
          </Button>
        </div>
      )}

      {/* 콘텐츠 본문 */}
      <div className="rounded-lg border bg-muted/30 p-4">
        {isEditing ? (
          <div className="space-y-2">
            <Textarea
              value={editedBody}
              onChange={(e) => setEditedBody(e.target.value)}
              rows={20}
              className="font-mono text-sm"
            />
            <div className="flex justify-end gap-2">
              <Button variant="outline" size="sm" onClick={() => setIsEditing(false)}>
                취소
              </Button>
              <Button size="sm" onClick={handleSaveEdit} disabled={editMutation.isPending}>
                저장
              </Button>
            </div>
          </div>
        ) : (
          <pre className="whitespace-pre-wrap text-sm font-mono leading-relaxed">
            {effectiveBody}
          </pre>
        )}
      </div>

      {/* 트위터 메타 정보 */}
      {content.outputFormat === 'TWITTER' && content.contentMeta && (
        <TwitterMetaInfo meta={content.contentMeta as TwitterMeta} />
      )}

      {/* 블로그 메타 정보 */}
      {content.outputFormat === 'BLOG' && content.contentMeta && (
        <BlogMetaInfo meta={content.contentMeta as BlogMeta} />
      )}
    </div>
  );
};

const TwitterMetaInfo: FC<{ meta: TwitterMeta }> = ({ meta }) => (
  <div className="text-xs text-muted-foreground space-y-1 border-t pt-3">
    <p>트윗 수: {meta.tweet_count}개 · 예상 반응: {meta.estimated_engagement}</p>
    {meta.hashtags?.length > 0 && <p>해시태그: {meta.hashtags.join(' ')}</p>}
    {meta.warnings?.map((w, i) => (
      <p key={i} className="text-amber-600">⚠️ {w}</p>
    ))}
  </div>
);

const BlogMetaInfo: FC<{ meta: BlogMeta }> = ({ meta }) => (
  <div className="text-xs text-muted-foreground space-y-1 border-t pt-3">
    <p>글자 수: {meta.word_count}자 · 읽기 시간: {meta.reading_time_min}분</p>
    {meta.meta_description && <p>SEO 설명: {meta.meta_description}</p>}
    {meta.seo_keywords?.length > 0 && <p>SEO 키워드: {meta.seo_keywords.join(', ')}</p>}
    {meta.warnings?.map((w, i) => (
      <p key={i} className="text-amber-600">⚠️ {w}</p>
    ))}
  </div>
);
