/**
 * HTML/텍스트 콘텐츠 처리 유틸리티
 * - 기존 DB에 HTML이 포함된 originalContent 처리
 * - 새로 수집된 plain text 콘텐츠도 호환
 */

/**
 * 문자열이 HTML인지 판별
 */
export function isHtmlContent(content: string): boolean {
  return /<\/?[a-z][\s\S]*>/i.test(content);
}

/**
 * HTML 태그를 제거하고 읽기 좋은 텍스트로 변환
 * - 블록 태그(p, div, br, li) → 줄바꿈 변환
 * - HTML 엔티티 디코딩
 * - 연속 빈 줄 정리
 */
export function stripHtmlToText(html: string): string {
  return html
    // 블록 태그 → 줄바꿈
    .replace(/<\/p>\s*<p[^>]*>/gi, '\n\n')
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<\/p>/gi, '\n\n')
    .replace(/<\/div>/gi, '\n')
    .replace(/<\/li>/gi, '\n')
    .replace(/<\/h[1-6]>/gi, '\n\n')
    .replace(/<\/blockquote>/gi, '\n\n')
    // 나머지 태그 제거
    .replace(/<[^>]+>/g, '')
    // HTML 엔티티 디코딩
    .replace(/&nbsp;/g, ' ')
    .replace(/&amp;/g, '&')
    .replace(/&lt;/g, '<')
    .replace(/&gt;/g, '>')
    .replace(/&quot;/g, '"')
    .replace(/&#39;|&#x27;|&apos;/g, "'")
    .replace(/&#(\d+);/g, (_, code) => {
      const num = parseInt(code, 10);
      return num >= 32 && num <= 126 ? String.fromCharCode(num) : '';
    })
    // 연속 빈 줄 정리
    .replace(/\n{3,}/g, '\n\n')
    // 각 줄 trim
    .split('\n')
    .map((line) => line.trim())
    .join('\n')
    .trim();
}

/**
 * 콘텐츠를 문단 배열로 변환
 * - HTML이면 태그 제거 후 분리
 * - 일반 텍스트면 줄바꿈으로 분리
 * - 빈 문단 제거
 */
export function contentToParagraphs(content: string): string[] {
  const text = isHtmlContent(content) ? stripHtmlToText(content) : content;

  return text
    .split(/\n\n+/)
    .map((p) => p.trim())
    .filter((p) => p.length > 0);
}
