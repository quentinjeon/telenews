'use client';

import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import { Rss, Search, CheckCircle2, XCircle, ExternalLink } from 'lucide-react';
import { useValidateRss } from '@/features/themes/hooks/useThemes';
import type { RssValidationResult } from '@/entities/theme';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { channelApi } from '../api/channelApi';
import { channelKeys } from '../hooks/useChannels';
import { toast } from 'sonner';

const addRssSchema = z.object({
  name: z.string().min(1, '소스명을 입력해주세요').max(100, '100자 이하로 입력해주세요'),
  rssUrl: z.string().min(1, 'RSS URL을 입력해주세요').url('올바른 URL 형식이 아닙니다'),
  websiteUrl: z.string().url('올바른 URL 형식이 아닙니다').optional().or(z.literal('')),
  description: z.string().max(500).optional(),
  logoUrl: z.string().url().optional().or(z.literal('')),
  scrapeIntervalSeconds: z.number().min(60, '최소 60초 이상').max(86400, '최대 24시간'),
});

type AddRssFormData = z.infer<typeof addRssSchema>;

export const AddRssSourceDialog = () => {
  const [open, setOpen] = useState(false);
  const [rssPreview, setRssPreview] = useState<RssValidationResult | null>(null);
  const validateRss = useValidateRss();
  const queryClient = useQueryClient();

  const createMutation = useMutation({
    mutationFn: channelApi.createNewsOutlet,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: channelKeys.all });
      toast.success('RSS 소스가 등록되었습니다');
      reset();
      setOpen(false);
      setRssPreview(null);
    },
    onError: () => toast.error('RSS 소스 등록에 실패했습니다'),
  });

  const {
    register,
    handleSubmit,
    reset,
    watch,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<AddRssFormData>({
    resolver: zodResolver(addRssSchema),
    defaultValues: {
      scrapeIntervalSeconds: 600,
    },
  });

  const rssUrl = watch('rssUrl');

  const handleValidateRss = async () => {
    if (!rssUrl) return;
    const result = await validateRss.mutateAsync(rssUrl);
    if (result.data) {
      setRssPreview(result.data);
      // RSS 피드 제목이 있으면 소스명에 자동 채움
      if (result.data.valid && result.data.title) {
        const currentName = watch('name');
        if (!currentName) {
          setValue('name', result.data.title);
        }
      }
    }
  };

  const onSubmit = async (data: AddRssFormData) => {
    await createMutation.mutateAsync({
      name: data.name,
      rssUrl: data.rssUrl,
      websiteUrl: data.websiteUrl || undefined,
      description: data.description || undefined,
      logoUrl: data.logoUrl || undefined,
      scrapeIntervalSeconds: data.scrapeIntervalSeconds,
    });
  };

  if (!open) {
    return (
      <Button variant="outline" onClick={() => setOpen(true)}>
        <Rss className="mr-2 h-4 w-4" />
        RSS 소스 추가
      </Button>
    );
  }

  return (
    <div className="rounded-lg border bg-card p-6 shadow-sm">
      <h3 className="mb-4 text-lg font-semibold flex items-center gap-2">
        <Rss className="h-5 w-5" />
        신문사/RSS 소스 등록
      </h3>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        {/* RSS URL 입력 + 검증 */}
        <div className="space-y-2">
          <Label htmlFor="rssUrl">RSS 피드 URL *</Label>
          <div className="flex gap-2">
            <Input
              id="rssUrl"
              placeholder="https://www.hankyung.com/feed/all-news"
              className="flex-1"
              {...register('rssUrl')}
            />
            <Button
              type="button"
              variant="secondary"
              onClick={handleValidateRss}
              disabled={!rssUrl || validateRss.isPending}
            >
              {validateRss.isPending ? (
                <Skeleton className="h-4 w-4" />
              ) : (
                <Search className="mr-1 h-4 w-4" />
              )}
              검증
            </Button>
          </div>
          {errors.rssUrl && (
            <p className="text-xs text-destructive">{errors.rssUrl.message}</p>
          )}
        </div>

        {/* RSS 검증 결과 미리보기 */}
        {rssPreview && (
          <Card className={rssPreview.valid ? 'border-green-500/50' : 'border-red-500/50'}>
            <CardHeader className="pb-2 pt-3 px-4">
              <CardTitle className="text-sm flex items-center gap-2">
                {rssPreview.valid ? (
                  <>
                    <CheckCircle2 className="h-4 w-4 text-green-500" />
                    <span className="text-green-700">유효한 RSS 피드</span>
                  </>
                ) : (
                  <>
                    <XCircle className="h-4 w-4 text-red-500" />
                    <span className="text-red-700">유효하지 않은 RSS</span>
                  </>
                )}
              </CardTitle>
            </CardHeader>
            <CardContent className="px-4 pb-3 pt-0">
              {rssPreview.valid ? (
                <div className="space-y-2">
                  <div className="flex items-center gap-2 text-sm">
                    <span className="text-muted-foreground">피드명:</span>
                    <span className="font-medium">{rssPreview.title}</span>
                    <Badge variant="secondary">{rssPreview.itemCount}건</Badge>
                  </div>
                  {rssPreview.description && (
                    <p className="text-xs text-muted-foreground">{rssPreview.description}</p>
                  )}
                  {rssPreview.sampleItems.length > 0 && (
                    <div className="mt-2 space-y-1">
                      <p className="text-xs font-medium text-muted-foreground">최근 기사:</p>
                      {rssPreview.sampleItems.map((item, i) => (
                        <div key={i} className="flex items-center gap-2 text-xs">
                          <span className="text-muted-foreground">{i + 1}.</span>
                          <span className="truncate flex-1">{item.title}</span>
                          {item.link && (
                            <a
                              href={item.link}
                              target="_blank"
                              rel="noopener noreferrer"
                              className="text-blue-500 hover:text-blue-700"
                            >
                              <ExternalLink className="h-3 w-3" />
                            </a>
                          )}
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              ) : (
                <p className="text-xs text-red-600">{rssPreview.errorMessage}</p>
              )}
            </CardContent>
          </Card>
        )}

        {/* 소스 정보 */}
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-2">
            <Label htmlFor="name">소스명 *</Label>
            <Input
              id="name"
              placeholder="예: 한국경제"
              {...register('name')}
            />
            {errors.name && (
              <p className="text-xs text-destructive">{errors.name.message}</p>
            )}
          </div>

          <div className="space-y-2">
            <Label htmlFor="websiteUrl">웹사이트 URL (선택)</Label>
            <Input
              id="websiteUrl"
              placeholder="https://www.hankyung.com"
              {...register('websiteUrl')}
            />
            {errors.websiteUrl && (
              <p className="text-xs text-destructive">{errors.websiteUrl.message}</p>
            )}
          </div>
        </div>

        <div className="space-y-2">
          <Label htmlFor="description">설명 (선택)</Label>
          <Textarea
            id="description"
            placeholder="해당 소스에 대한 간단한 설명"
            rows={2}
            {...register('description')}
          />
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-2">
            <Label htmlFor="logoUrl">로고 URL (선택)</Label>
            <Input
              id="logoUrl"
              placeholder="https://example.com/logo.png"
              {...register('logoUrl')}
            />
          </div>

          <div className="space-y-2">
            <Label htmlFor="scrapeIntervalSeconds">수집 주기 (초)</Label>
            <Input
              id="scrapeIntervalSeconds"
              type="number"
              min={60}
              max={86400}
              {...register('scrapeIntervalSeconds', { valueAsNumber: true })}
            />
            {errors.scrapeIntervalSeconds && (
              <p className="text-xs text-destructive">{errors.scrapeIntervalSeconds.message}</p>
            )}
            <p className="text-xs text-muted-foreground">
              기본값: 600초 (10분). 최소 60초, 최대 86400초 (24시간)
            </p>
          </div>
        </div>

        <div className="flex justify-end gap-2">
          <Button
            type="button"
            variant="outline"
            onClick={() => {
              reset();
              setOpen(false);
              setRssPreview(null);
            }}
          >
            취소
          </Button>
          <Button type="submit" disabled={isSubmitting || createMutation.isPending}>
            {createMutation.isPending ? '등록 중...' : '등록'}
          </Button>
        </div>
      </form>
    </div>
  );
};
