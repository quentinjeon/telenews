'use client';

import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { Plus } from 'lucide-react';
import { useCreateChannel } from '../hooks/useChannels';

const addChannelSchema = z.object({
  name: z.string().min(1, '채널명을 입력해주세요').max(100, '100자 이하로 입력해주세요'),
  telegramUrl: z
    .string()
    .min(1, '텔레그램 URL을 입력해주세요')
    .regex(/^https?:\/\/t\.me\/[a-zA-Z0-9_]+$/, '올바른 텔레그램 URL 형식이 아닙니다 (예: https://t.me/channel_name)'),
  description: z.string().max(500).optional(),
  scrapeIntervalSeconds: z
    .number()
    .min(60, '최소 60초 이상')
    .max(86400, '최대 24시간'),
});

type AddChannelFormData = z.infer<typeof addChannelSchema>;

export const AddChannelDialog = () => {
  const [open, setOpen] = useState(false);
  const createMutation = useCreateChannel();

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors, isSubmitting },
  } = useForm<AddChannelFormData>({
    resolver: zodResolver(addChannelSchema),
    defaultValues: {
      scrapeIntervalSeconds: 300,
    },
  });

  const onSubmit = async (data: AddChannelFormData) => {
    await createMutation.mutateAsync({
      name: data.name,
      telegramUrl: data.telegramUrl,
      description: data.description,
      scrapeIntervalSeconds: data.scrapeIntervalSeconds,
    });
    reset();
    setOpen(false);
  };

  if (!open) {
    return (
      <Button onClick={() => setOpen(true)}>
        <Plus className="mr-2 h-4 w-4" />
        채널 추가
      </Button>
    );
  }

  return (
    <div className="rounded-lg border bg-card p-6 shadow-sm">
      <h3 className="mb-4 text-lg font-semibold">새 채널 등록</h3>
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-2">
            <Label htmlFor="name">채널명 *</Label>
            <Input
              id="name"
              placeholder="예: 코인 뉴스 채널"
              {...register('name')}
            />
            {errors.name && (
              <p className="text-xs text-destructive">{errors.name.message}</p>
            )}
          </div>

          <div className="space-y-2">
            <Label htmlFor="telegramUrl">텔레그램 URL *</Label>
            <Input
              id="telegramUrl"
              placeholder="https://t.me/channel_name"
              {...register('telegramUrl')}
            />
            {errors.telegramUrl && (
              <p className="text-xs text-destructive">
                {errors.telegramUrl.message}
              </p>
            )}
          </div>
        </div>

        <div className="space-y-2">
          <Label htmlFor="description">설명 (선택)</Label>
          <Textarea
            id="description"
            placeholder="채널에 대한 간단한 설명"
            rows={2}
            {...register('description')}
          />
        </div>

        <div className="space-y-2">
          <Label htmlFor="scrapeIntervalSeconds">
            스크래핑 주기 (초)
          </Label>
          <Input
            id="scrapeIntervalSeconds"
            type="number"
            min={60}
            max={86400}
            {...register('scrapeIntervalSeconds')}
          />
          {errors.scrapeIntervalSeconds && (
            <p className="text-xs text-destructive">
              {errors.scrapeIntervalSeconds.message}
            </p>
          )}
          <p className="text-xs text-muted-foreground">
            기본값: 300초 (5분). 최소 60초, 최대 86400초 (24시간)
          </p>
        </div>

        <div className="flex justify-end gap-2">
          <Button
            type="button"
            variant="outline"
            onClick={() => {
              reset();
              setOpen(false);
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
