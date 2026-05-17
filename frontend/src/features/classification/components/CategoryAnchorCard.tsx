'use client';

import { useState } from 'react';
import type { CategoryAnchor } from '../api/anchorApi';
import { useUpdateAnchor } from '../hooks/useAnchors';
import { toast } from 'sonner';

interface Props {
  anchor: CategoryAnchor;
}

const STATUS_COLORS: Record<string, string> = {
  COMPLETED: 'bg-emerald-100 text-emerald-700 border-emerald-300',
  PENDING: 'bg-amber-100 text-amber-700 border-amber-300',
  FAILED: 'bg-rose-100 text-rose-700 border-rose-300',
};

export function CategoryAnchorCard({ anchor }: Props) {
  const [editing, setEditing] = useState(false);
  const [text, setText] = useState(anchor.anchorText);
  const [kw, setKw] = useState(anchor.keywordWeight);
  const [emb, setEmb] = useState(anchor.embeddingWeight);
  const [src, setSrc] = useState(anchor.sourceWeight);
  const [ai, setAi] = useState(anchor.aiWeight);
  const updateMutation = useUpdateAnchor();

  const onSave = async () => {
    const sum = kw + emb + src + ai;
    if (Math.abs(sum - 1.0) > 0.01) {
      toast.error(`가중치 합이 1.0이어야 합니다 (현재 ${sum.toFixed(2)})`);
      return;
    }
    try {
      await updateMutation.mutateAsync({
        category: anchor.category,
        body: {
          anchorText: text,
          keywordWeight: kw,
          embeddingWeight: emb,
          sourceWeight: src,
          aiWeight: ai,
        },
      });
      toast.success(`${anchor.displayName} anchor 업데이트 완료`);
      setEditing(false);
    } catch (e) {
      toast.error(`업데이트 실패: ${(e as Error).message}`);
    }
  };

  const onCancel = () => {
    setText(anchor.anchorText);
    setKw(anchor.keywordWeight);
    setEmb(anchor.embeddingWeight);
    setSrc(anchor.sourceWeight);
    setAi(anchor.aiWeight);
    setEditing(false);
  };

  return (
    <div className="rounded-lg border bg-card p-4 shadow-sm">
      <div className="flex items-start justify-between gap-2">
        <div>
          <h3 className="font-bold text-lg text-card-foreground">{anchor.displayName}</h3>
          <p className="text-xs text-muted-foreground font-mono">{anchor.category}</p>
        </div>
        <div className="flex flex-col items-end gap-1">
          <span
            className={`inline-block px-2 py-1 rounded text-xs border ${
              STATUS_COLORS[anchor.embeddingStatus] ?? ''
            }`}
          >
            {anchor.embeddingStatus}
          </span>
          {anchor.embeddingDimensions && (
            <span className="text-xs text-muted-foreground">
              dim={anchor.embeddingDimensions}
            </span>
          )}
        </div>
      </div>

      <div className="mt-3">
        <label className="text-xs font-semibold text-muted-foreground">Anchor 텍스트</label>
        <textarea
          className="w-full mt-1 px-2 py-1 text-sm rounded border bg-background disabled:opacity-60"
          rows={4}
          value={text}
          disabled={!editing}
          onChange={(e) => setText(e.target.value)}
        />
        <div className="text-xs text-muted-foreground mt-1">{text.length}자</div>
      </div>

      <div className="mt-3 grid grid-cols-4 gap-2">
        <WeightInput
          label="KW"
          value={kw}
          disabled={!editing}
          onChange={setKw}
        />
        <WeightInput
          label="EMB"
          value={emb}
          disabled={!editing}
          onChange={setEmb}
        />
        <WeightInput
          label="SRC"
          value={src}
          disabled={!editing}
          onChange={setSrc}
        />
        <WeightInput
          label="AI"
          value={ai}
          disabled={!editing}
          onChange={setAi}
        />
      </div>

      <div className="mt-3 flex items-center justify-between text-xs text-muted-foreground">
        <span>합계: {(kw + emb + src + ai).toFixed(2)}</span>
        {anchor.embeddedAt && (
          <span>임베딩: {new Date(anchor.embeddedAt).toLocaleString('ko-KR')}</span>
        )}
      </div>

      <div className="mt-3 flex justify-end gap-2">
        {editing ? (
          <>
            <button
              onClick={onCancel}
              className="px-3 py-1 text-sm rounded border hover:bg-muted"
            >
              취소
            </button>
            <button
              onClick={onSave}
              disabled={updateMutation.isPending}
              className="px-3 py-1 text-sm rounded bg-primary text-primary-foreground hover:opacity-90 disabled:opacity-50"
            >
              {updateMutation.isPending ? '저장 중...' : '저장 + 재임베딩'}
            </button>
          </>
        ) : (
          <button
            onClick={() => setEditing(true)}
            className="px-3 py-1 text-sm rounded border hover:bg-muted"
          >
            편집
          </button>
        )}
      </div>
    </div>
  );
}

function WeightInput({
  label,
  value,
  disabled,
  onChange,
}: {
  label: string;
  value: number;
  disabled: boolean;
  onChange: (v: number) => void;
}) {
  return (
    <div>
      <label className="block text-xs font-semibold text-muted-foreground">{label}</label>
      <input
        type="number"
        min={0}
        max={1}
        step={0.05}
        value={value}
        disabled={disabled}
        onChange={(e) => onChange(Number.parseFloat(e.target.value) || 0)}
        className="w-full px-1 py-1 text-sm rounded border bg-background disabled:opacity-60"
      />
    </div>
  );
}
