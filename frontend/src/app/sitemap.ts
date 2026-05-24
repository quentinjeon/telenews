import type { MetadataRoute } from 'next';
import { getSiteUrl } from '@/lib/siteUrl';
import { fetchBlogListServer } from '@/lib/blogServerFetcher';

export const revalidate = 3600;

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const base = getSiteUrl();
  const now = new Date();

  const staticRoutes: MetadataRoute.Sitemap = [
    { url: `${base}/`, lastModified: now, changeFrequency: 'hourly', priority: 1.0 },
    { url: `${base}/blog`, lastModified: now, changeFrequency: 'hourly', priority: 0.9 },
  ];

  const posts = await fetchBlogListServer(1000);
  const postRoutes: MetadataRoute.Sitemap = posts.map((p) => ({
    url: `${base}/blog/${encodeURIComponent(p.trace_id)}`,
    lastModified: p.ended_at ? new Date(p.ended_at) : (p.started_at ? new Date(p.started_at) : now),
    changeFrequency: 'weekly',
    priority: 0.7,
  }));

  return [...staticRoutes, ...postRoutes];
}
