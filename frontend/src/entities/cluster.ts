/**
 * 클러스터 도메인 타입 (Phase 4.8 — 클러스터링 큐레이션)
 */

export type ClusterStatus =
  | 'PENDING_REVIEW'
  | 'AUTO_PUBLISHED'
  | 'PUBLISHED'
  | 'REJECTED'
  | 'ARCHIVED';

export type ClusterContentType = 'NEWS' | 'DISCLOSURE' | 'RESEARCH';

export const CLUSTER_STATUS_LABEL: Record<ClusterStatus, string> = {
  PENDING_REVIEW: '검토 대기',
  AUTO_PUBLISHED: '자동 발행',
  PUBLISHED: '발행',
  REJECTED: '반려',
  ARCHIVED: '보관',
};

export const CLUSTER_STATUS_COLOR: Record<ClusterStatus, string> = {
  PENDING_REVIEW: 'bg-yellow-100 text-yellow-800 border-yellow-300',
  AUTO_PUBLISHED: 'bg-blue-100 text-blue-800 border-blue-300',
  PUBLISHED: 'bg-green-100 text-green-800 border-green-300',
  REJECTED: 'bg-red-100 text-red-800 border-red-300',
  ARCHIVED: 'bg-gray-100 text-gray-700 border-gray-300',
};

export interface ClusterSummary {
  id: number;
  representativeArticleId: number;
  label: string | null;
  contentType: ClusterContentType;
  category: string;
  categoryDisplayName: string;
  memberCount: number;
  sourceCount: number;
  avgImportance: number;
  hasTrustedSource: boolean;
  status: ClusterStatus;
  statusDisplayName: string;
  firstSeenAt: string;
  lastUpdatedAt: string;
  publishedAt: string | null;
  isAutoPublishEligible: boolean;
  trendingScore: number;
}

/** 메인 피드 "지금 뜨는 이슈" 카드용 */
export interface TrendingCluster {
  id: number;
  label: string | null;
  representativeArticleId: number;
  representativeTitle: string;
  representativeSummary: string | null;
  category: string;
  categoryDisplayName: string;
  contentType: ClusterContentType;
  memberCount: number;
  sourceCount: number;
  avgImportance: number;
  hasTrustedSource: boolean;
  firstSeenAt: string;
  lastUpdatedAt: string;
  trendingScore: number;
  topSourceNames: string[];
}

export interface ClusterMember {
  articleId: number;
  title: string;
  sourceName: string;
  publishedAt: string | null;
  importanceScore: number;
  similarity: number;
  isRepresentative: boolean;
  articleStatus: string;
}

export interface ClusterDetail {
  cluster: ClusterSummary;
  members: ClusterMember[];
}

export interface ClusterStats {
  pendingReview: number;
  autoPublishedToday: number;
  publishedToday: number;
  rejected: number;
  archived: number;
  totalActive: number;
  avgMembersPerCluster: number;
}

export interface ClusterPipelineRunResult {
  embedding: { total: number; succeeded: number; failed: number };
  clustering: { total: number; absorbed: number; createdNew: number; skipped: number };
  publishing: {
    evaluated: number;
    autoPublished: number;
    skipped: number;
    articlesPublished: number;
  };
}
