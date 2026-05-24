/**
 * Supabase 서버사이드 클라이언트 — API route handler 전용.
 *
 * 환경변수 (서버사이드 only, NEXT_PUBLIC_ 없음):
 *   SUPABASE_URL         프로젝트 URL
 *   SUPABASE_ANON_KEY    anon 공개 키 (RLS로 SELECT만 허용)
 */
import { createClient } from '@supabase/supabase-js';

const url = process.env.SUPABASE_URL ?? '';
const key = process.env.SUPABASE_ANON_KEY ?? '';

export const supabase = url && key ? createClient(url, key) : null;

export type BlogPostRow = {
  trace_id: string;
  started_at: string | null;
  ended_at: string | null;
  cluster_id: number | null;
  cluster_category: string | null;
  disclosure_type: string | null;
  impact_direction: string | null;
  angle: string | null;
  est_value: string | null;
  content: string;
  content_excerpt: string | null;
  mirror_url: string | null;
  x_thread_url: string | null;
  telegram_message_id: number | null;
  reward_usdc: string | null;
  reward_views: number | null;
  created_at: string;
};
