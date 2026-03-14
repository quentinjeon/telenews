/**
 * 분류 규칙 엔티티 타입 정의
 */

// ===== 분류 규칙 타입 =====

export type RuleType = 'KEYWORD' | 'SOURCE_BASED' | 'AI_PROMPT';

export type MatchField = 'TITLE_ONLY' | 'CONTENT_ONLY' | 'TITLE_AND_CONTENT';

export type MatchMode = 'OR' | 'AND';

/** 규칙 설정 (타입별 필드) */
export interface RuleConfig {
  // KEYWORD 전용
  keywords?: string[];
  matchField?: MatchField;
  matchMode?: MatchMode;
  caseSensitive?: boolean;
  // SOURCE_BASED 전용
  sourceIds?: number[];
  // AI_PROMPT 전용
  aiPrompt?: string;
  aiModel?: string;
  aiThreshold?: number;
}

/** 분류 규칙 응답 */
export interface CategoryRule {
  id: number;
  name: string;
  description?: string;
  ruleType: RuleType;
  themeId: number;
  priority: number;
  isActive: boolean;
  config: RuleConfig;
  matchCount: number;
  createdAt: string;
  updatedAt: string;
}

/** 분류 규칙 생성 요청 */
export interface CreateRuleRequest {
  name: string;
  description?: string;
  ruleType: string;
  themeId: number;
  priority?: number;
  isActive?: boolean;
  // KEYWORD 전용
  keywords?: string[];
  matchField?: string;
  matchMode?: string;
  caseSensitive?: boolean;
  // SOURCE_BASED 전용
  sourceIds?: number[];
  // AI_PROMPT 전용
  aiPrompt?: string;
  aiModel?: string;
  aiThreshold?: number;
}

/** 분류 규칙 수정 요청 */
export interface UpdateRuleRequest {
  name?: string;
  description?: string;
  themeId?: number;
  priority?: number;
  // KEYWORD 전용
  keywords?: string[];
  matchField?: string;
  matchMode?: string;
  caseSensitive?: boolean;
  // SOURCE_BASED 전용
  sourceIds?: number[];
  // AI_PROMPT 전용
  aiPrompt?: string;
  aiModel?: string;
  aiThreshold?: number;
}

// ===== 분류 실행 결과 =====

/** 일괄 분류 결과 */
export interface ClassificationResult {
  totalProcessed: number;
  classified: number;
  unclassified: number;
  byTheme: Record<string, number>;
}

/** 단일 기사 분류 결과 (ArticleTheme) */
export interface ArticleThemeResult {
  id: number;
  articleId: number;
  themeId: number;
  taggedBy: string;
  confidence: number;
  ruleId?: number;
  createdAt: string;
}

/** 분류 통계 */
export interface ClassificationStats {
  totalRules: number;
  activeRules: number;
  /** 유니크 분류된 기사 수 (article_id 중복 제거) */
  totalClassified: number;
  unclassifiedArticles: number;
  /** 전체 테마 매핑 수 (1:N — 한 기사가 여러 테마에 매핑되면 중복 카운트) */
  totalMappings: number;
  byTheme: ThemeClassificationStat[];
}

/** 테마별 분류 통계 */
export interface ThemeClassificationStat {
  themeId: number;
  themeName: string;
  ruleCount: number;
  classifiedCount: number;
}

// ===== 표시용 유틸 =====

export const RULE_TYPE_LABELS: Record<RuleType, string> = {
  KEYWORD: '키워드 매칭',
  SOURCE_BASED: '소스 기반',
  AI_PROMPT: 'AI 프롬프트',
};

export const MATCH_FIELD_LABELS: Record<MatchField, string> = {
  TITLE_ONLY: '제목만',
  CONTENT_ONLY: '본문만',
  TITLE_AND_CONTENT: '제목+본문',
};

export const MATCH_MODE_LABELS: Record<MatchMode, string> = {
  OR: 'OR (하나라도 포함)',
  AND: 'AND (모두 포함)',
};
