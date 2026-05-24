'use client';

/**
 * 광고 슬롯 추상 컴포넌트.
 *
 * - position: 본문 상단/중간/하단 + 목록 사이드
 * - placeholder: env 변수 미설정 시 회색 박스 ("광고 영역" 표시)
 * - disclosure: 모든 광고 위/아래에 "광고" 라벨 자동 표시 (FTC/공정위 권장)
 *
 * 실제 광고 코드는 별도 컴포넌트 (CoupangSlot, AdSenseSlot) 에서 처리.
 * 이 추상은 단순히 컨테이너 + label.
 */
import { ReactNode } from 'react';

export type AdPosition = 'top' | 'mid' | 'bottom' | 'side';

interface AdSlotProps {
  position: AdPosition;
  network?: 'coupang' | 'adsense' | 'placeholder';
  children?: ReactNode;
  className?: string;
}

export function AdSlot({ position, network = 'placeholder', children, className = '' }: AdSlotProps) {
  // localhost 또는 placeholder 모드 → 회색 박스
  const isPlaceholder = network === 'placeholder' || !children;

  return (
    <div
      className={`my-6 ${className}`}
      role="complementary"
      aria-label={`광고 ${position}`}
    >
      <div className="mb-1 flex items-center justify-between text-[10px] text-muted-foreground">
        <span>광고</span>
        <span className="opacity-60">Ad</span>
      </div>
      {isPlaceholder ? (
        <div
          className="flex items-center justify-center rounded-md border border-dashed border-muted-foreground/30 bg-muted/20 py-8 text-xs text-muted-foreground"
          style={{ minHeight: position === 'side' ? 250 : 100 }}
        >
          {network === 'placeholder' ? '광고 영역 (config 미설정)' : '광고 로딩 중...'}
        </div>
      ) : (
        children
      )}
    </div>
  );
}

/**
 * 광고 disclosure — 페이지 하단에 한 번 표시.
 * 쿠팡 파트너스는 정책상 명시 의무가 있음.
 */
export function AdDisclosure() {
  return (
    <div className="my-6 rounded-md border bg-muted/20 px-3 py-2 text-[11px] text-muted-foreground">
      <p>
        ※ 본 페이지는 쿠팡 파트너스 활동의 일환으로 일정액의 수수료를 제공받습니다.
        Google AdSense 광고가 포함될 수 있으며, 제공되는 광고는 운영자가 직접 선택하지
        않습니다. 광고 클릭 여부와 무관하게 본 글의 내용에는 영향을 미치지 않습니다.
      </p>
    </div>
  );
}
