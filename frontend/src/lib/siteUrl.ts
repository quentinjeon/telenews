/**
 * 사이트 base URL 결정 — sitemap/robots/canonical/OG 메타데이터에 공통 사용.
 *
 * 우선순위:
 *   1. NEXT_PUBLIC_SITE_URL            (커스텀 도메인 사용 시 명시적으로 설정)
 *   2. VERCEL_PROJECT_PRODUCTION_URL   (Vercel이 자동 주입, production 도메인)
 *   3. VERCEL_URL                      (Vercel이 자동 주입, 현재 배포 URL — preview 포함)
 *   4. http://localhost:3000           (로컬 dev fallback)
 *
 * 끝의 trailing slash 제거 — URL 조합 시 // 방지.
 */
export function getSiteUrl(): string {
  const explicit = process.env.NEXT_PUBLIC_SITE_URL;
  if (explicit) return explicit.replace(/\/$/, '');

  const prodUrl = process.env.VERCEL_PROJECT_PRODUCTION_URL;
  if (prodUrl) return `https://${prodUrl}`;

  const vercelUrl = process.env.VERCEL_URL;
  if (vercelUrl) return `https://${vercelUrl}`;

  return 'http://localhost:3000';
}
