/**
 * 테마(카테고리) 엔티티
 */
export interface Theme {
  id: number;
  name: string;
  description?: string;
  isActive: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateThemeRequest {
  name: string;
  description?: string;
}

export interface UpdateThemeRequest {
  name?: string;
  description?: string;
  isActive?: boolean;
}

export interface AssignThemesRequest {
  themeIds: number[];
}

/**
 * 소스-테마 매핑
 */
export interface SourceTheme {
  id: number;
  sourceId: number;
  themeId: number;
  createdAt: string;
}

/**
 * RSS URL 검증 결과
 */
export interface RssValidationResult {
  valid: boolean;
  title?: string;
  description?: string;
  link?: string;
  itemCount: number;
  errorMessage?: string;
  sampleItems: RssSampleItem[];
}

export interface RssSampleItem {
  title: string;
  link?: string;
  publishedAt?: string;
}
