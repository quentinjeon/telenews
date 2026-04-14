import { apiClient } from '@/shared/api/apiClient';

/**
 * DART 수집 Job 상태
 */
export interface DartCollectionJob {
  jobId: string | null;
  status: 'IDLE' | 'RUNNING' | 'COMPLETED' | 'FAILED';
  startedAt: string | null;
  completedAt: string | null;
  progress: DartCollectionProgress;
  result: DartCollectionResult | null;
  errorMessage: string | null;
}

export interface DartCollectionProgress {
  totalPages: number;
  processedPages: number;
  currentPage: number | null;
  collectedSoFar: number;
}

export interface DartCollectionResult {
  totalCollected: number;
  totalSkipped: number;
  totalAutoPublished: number;
  totalErrors: number;
  errors: string[];
  dailyApiCallCount: number;
}

export interface DartCollectorStatus {
  isConfigured: boolean;
  dailyApiCallCount: number;
  maxDailyApiCalls: number;
  collectionIntervalMs: number;
  autoPublishEnabled: boolean;
  autoPublishThreshold: number;
  lastJob: DartCollectionJob | null;
  timestamp: string;
}

export interface DartCollectRequest {
  stockCode?: string;
  dateFrom?: string;
  dateTo?: string;
}

/**
 * DART 자동 발행 설정
 */
export interface AutoPublishSettings {
  enabled?: boolean;
  importanceThreshold?: number;
}

/**
 * DART 관리자 API 클라이언트
 */
export const dartApi = {
  /**
   * DART 수집기 상태 조회
   */
  getCollectorStatus: async () => {
    const res = await apiClient.get<{ success: boolean; data: DartCollectorStatus }>(
      '/api/v1/admin/dart/status',
    );
    return res.data;
  },

  /**
   * DART 수집 상태 조회
   */
  getCollectionStatus: async () => {
    const res = await apiClient.get<{ success: boolean; data: DartCollectionJob }>(
      '/api/v1/admin/dart/collect/status',
    );
    return res.data;
  },

  /**
   * DART 수집 트리거
   */
  triggerCollection: async (request?: DartCollectRequest) => {
    const res = await apiClient.post<{ success: boolean; data: DartCollectionJob }>(
      '/api/v1/admin/dart/collect',
      request ?? {},
    );
    return res.data;
  },

  /**
   * 자동 발행 설정 조회
   */
  getAutoPublishSettings: async () => {
    const res = await apiClient.get<{ success: boolean; data: AutoPublishSettings }>(
      '/api/v1/admin/dart/auto-publish',
    );
    return res.data;
  },

  /**
   * 자동 발행 설정 변경
   */
  updateAutoPublishSettings: async (settings: AutoPublishSettings) => {
    const res = await apiClient.patch<{ success: boolean; data: AutoPublishSettings }>(
      '/api/v1/admin/dart/auto-publish',
      settings,
    );
    return res.data;
  },
};
