/**
 * React Query 우회 — native useState/useEffect 로 단순 fetch.
 * dev 환경에서 QueryClient 가 일시 stuck 되는 이슈 회피.
 */
import { useEffect, useState } from 'react';
import { blogApi } from '../api/blogApi';
import type { BlogListResponse, BlogPost } from '@/entities/blog';

interface QueryState<T> {
  data: T | null;
  isLoading: boolean;
  isFetching: boolean;
  error: unknown;
  refetch: () => void;
}

export function useBlogList(limit = 20, offset = 0): QueryState<BlogListResponse> {
  const [data, setData] = useState<BlogListResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<unknown>(null);
  const [tick, setTick] = useState(0);

  useEffect(() => {
    let alive = true;
    setIsLoading(true);
    setError(null);
    blogApi
      .list(limit, offset)
      .then((res) => {
        if (alive) {
          setData(res);
          setIsLoading(false);
        }
      })
      .catch((err) => {
        if (alive) {
          setError(err);
          setIsLoading(false);
        }
      });
    return () => {
      alive = false;
    };
  }, [limit, offset, tick]);

  return {
    data,
    isLoading,
    isFetching: isLoading,
    error,
    refetch: () => setTick((t) => t + 1),
  };
}

export function useBlogPost(traceId: string | null | undefined): QueryState<BlogPost> {
  const [data, setData] = useState<BlogPost | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<unknown>(null);

  useEffect(() => {
    if (!traceId) {
      setIsLoading(false);
      return;
    }
    let alive = true;
    setIsLoading(true);
    setError(null);
    blogApi
      .get(traceId)
      .then((res) => {
        if (alive) {
          setData(res);
          setIsLoading(false);
        }
      })
      .catch((err) => {
        if (alive) {
          setError(err);
          setIsLoading(false);
        }
      });
    return () => {
      alive = false;
    };
  }, [traceId]);

  return {
    data,
    isLoading,
    isFetching: isLoading,
    error,
    refetch: () => {},
  };
}
