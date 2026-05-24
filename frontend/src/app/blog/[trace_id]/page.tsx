import type { Metadata } from 'next';
import { getSiteUrl } from '@/lib/siteUrl';
import { fetchBlogPostServer } from '@/lib/blogServerFetcher';
import BlogPostDetailClient from './BlogPostDetailClient';

interface Props {
  params: Promise<{ trace_id: string }>;
}

function deriveExcerpt(content: string | undefined | null, max = 160): string {
  if (!content) return '';
  const plain = content
    .replace(/!\[[^\]]*\]\([^)]*\)/g, '')
    .replace(/\[[^\]]*\]\([^)]*\)/g, '$1')
    .replace(/[`*_>#~-]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
  return plain.length > max ? `${plain.slice(0, max).trim()}…` : plain;
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { trace_id } = await params;
  const post = await fetchBlogPostServer(trace_id);
  const base = getSiteUrl();
  const canonical = `${base}/blog/${encodeURIComponent(trace_id)}`;

  if (!post) {
    return {
      title: '글을 찾을 수 없습니다',
      robots: { index: false, follow: false },
      alternates: { canonical },
    };
  }

  const category = post.cluster_category ?? '공시 분석';
  const angle = post.angle ? ` — ${post.angle}` : '';
  const title = `[${category}] AI 자율 에이전트 분석${angle}`;
  const description =
    post.content_excerpt && post.content_excerpt.length > 0
      ? post.content_excerpt
      : deriveExcerpt(post.content);
  const publishedTime = post.started_at ?? undefined;
  const modifiedTime = post.ended_at ?? publishedTime;

  return {
    title,
    description,
    alternates: { canonical },
    openGraph: {
      type: 'article',
      url: canonical,
      title,
      description,
      publishedTime,
      modifiedTime,
      siteName: 'TeleNews',
    },
    twitter: {
      card: 'summary_large_image',
      title,
      description,
    },
  };
}

export default async function BlogPostDetailPage({ params }: Props) {
  const { trace_id } = await params;
  const post = await fetchBlogPostServer(trace_id);
  const base = getSiteUrl();

  const jsonLd = post
    ? {
        '@context': 'https://schema.org',
        '@type': 'NewsArticle',
        headline: post.angle
          ? `[${post.cluster_category ?? ''}] ${post.angle}`.trim()
          : `[${post.cluster_category ?? '공시 분석'}] AI 에이전트 분석`,
        datePublished: post.started_at ?? undefined,
        dateModified: post.ended_at ?? post.started_at ?? undefined,
        description:
          post.content_excerpt && post.content_excerpt.length > 0
            ? post.content_excerpt
            : deriveExcerpt(post.content),
        author: {
          '@type': 'Organization',
          name: 'TeleNews AI Agent',
        },
        publisher: {
          '@type': 'Organization',
          name: 'TeleNews',
        },
        mainEntityOfPage: {
          '@type': 'WebPage',
          '@id': `${base}/blog/${encodeURIComponent(trace_id)}`,
        },
        articleSection: post.cluster_category ?? undefined,
      }
    : null;

  return (
    <>
      {jsonLd && (
        <script
          type="application/ld+json"
          dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd) }}
        />
      )}
      <BlogPostDetailClient params={params} />
    </>
  );
}
