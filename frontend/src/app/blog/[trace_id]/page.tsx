import BlogPostDetailClient from './BlogPostDetailClient';

interface Props {
  params: Promise<{ trace_id: string }>;
}

export default function BlogPostDetailPage({ params }: Props) {
  return <BlogPostDetailClient params={params} />;
}
