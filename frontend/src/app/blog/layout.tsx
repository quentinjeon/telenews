import type { Metadata } from 'next';

/**
 * Public blog layout — promoted from (admin)/blog/ to the main navigation
 * as "AI 분석 리포트" (the agent-wallet autonomous publishing channel).
 *
 * Chrome is supplied by the AppShell default bucket (PublicHeader + Footer).
 * This layout only adds the content wrapper.
 *
 * Why Moved? canon: max-w-6xl content shell, py-6 vertical rhythm, no SEO meta
 * beyond title (CLAUDE.md private-demo policy — no openGraph/twitter/JSON-LD).
 *
 * See: Docs/prd/20260526-f1-f2-blog-agent-integration-prd.md §4 (Part B)
 */
export const metadata: Metadata = {
  title: 'AI 분석 리포트 — TeleNews',
};

export default function BlogLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="mx-auto w-full max-w-6xl px-4 py-6 sm:px-6 lg:px-8">
      {children}
    </div>
  );
}
