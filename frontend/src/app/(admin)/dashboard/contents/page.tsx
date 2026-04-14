import { ContentWizard } from '@/features/content/components/ContentWizard';

export const metadata = {
  title: '콘텐츠 만들기 | TeleNews Admin',
};

export default function ContentsPage() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold">콘텐츠 만들기</h1>
        <p className="text-muted-foreground mt-1">
          수집된 투자 뉴스·공시·리서치를 AI가 자동으로 트위터 스레드·블로그 포스트로 변환합니다.
        </p>
      </div>

      <ContentWizard />
    </div>
  );
}
