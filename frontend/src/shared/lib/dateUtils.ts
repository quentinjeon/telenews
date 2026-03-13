import { formatDistanceToNow, format } from 'date-fns';
import { ko } from 'date-fns/locale';

/**
 * 상대 시간 표시 (ex: "5분 전", "2시간 전")
 */
export function timeAgo(dateString: string | null): string {
  if (!dateString) return '발행 예정';
  try {
    return formatDistanceToNow(new Date(dateString), {
      addSuffix: true,
      locale: ko,
    });
  } catch {
    return '알 수 없음';
  }
}

/**
 * 날짜 포맷 (ex: "2026년 3월 13일 14:30")
 */
export function formatDate(dateString: string | null): string {
  if (!dateString) return '-';
  try {
    return format(new Date(dateString), 'yyyy년 M월 d일 HH:mm', { locale: ko });
  } catch {
    return '-';
  }
}

/**
 * 짧은 날짜 (ex: "3/13 14:30")
 */
export function formatShortDate(dateString: string | null): string {
  if (!dateString) return '-';
  try {
    return format(new Date(dateString), 'M/d HH:mm', { locale: ko });
  } catch {
    return '-';
  }
}
