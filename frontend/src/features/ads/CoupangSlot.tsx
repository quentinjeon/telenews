'use client';

/**
 * 쿠팡 파트너스 광고 슬롯.
 *
 * 환경변수:
 *   NEXT_PUBLIC_COUPANG_PARTNER_ID    파트너 ID (필수)
 *   NEXT_PUBLIC_COUPANG_TRACKING_CODE 추적 코드 (예: AF1234567)
 *
 * 위젯 모드 — 쿠팡 다이내믹 배너 (g.js + PartnersCoupang.G).
 * 미설정 시 placeholder.
 *
 * 콘텐츠 카테고리 (운영자 조정 권장):
 *   blog (공시 분석) → 경제 도서, 모니터, 키보드, 노트북 등 사무용품
 */
import { useEffect, useRef } from 'react';
import { AdSlot, AdPosition } from './AdSlot';

interface CoupangSlotProps {
  position: AdPosition;
  template?: 'carousel' | 'banner' | 'card';
  width?: number;
  height?: number;
}

declare global {
  interface Window {
    PartnersCoupang?: { G: new (opts: Record<string, unknown>) => unknown };
  }
}

export function CoupangSlot({
  position,
  template = 'carousel',
  width,
  height,
}: CoupangSlotProps) {
  const ref = useRef<HTMLDivElement>(null);
  const partnerId = process.env.NEXT_PUBLIC_COUPANG_PARTNER_ID;
  const trackingCode = process.env.NEXT_PUBLIC_COUPANG_TRACKING_CODE || '';

  // 기본 사이즈 (position 별)
  const w = width ?? (position === 'side' ? 300 : 680);
  const h = height ?? (position === 'side' ? 250 : 140);

  useEffect(() => {
    if (!partnerId || !ref.current) return;

    // g.js 가 이미 로드돼 있는지 확인 — 없으면 script 추가
    const scriptId = 'coupang-partners-g-js';
    let script = document.getElementById(scriptId) as HTMLScriptElement | null;

    const renderBanner = () => {
      if (!window.PartnersCoupang || !ref.current) return;
      // 기존 자식 제거 (re-render 대비)
      ref.current.innerHTML = '';
      try {
        // 컨테이너에 ref 박아 위젯이 거기에 렌더링
        const target = document.createElement('div');
        target.id = `coupang-${position}-${Date.now()}`;
        ref.current.appendChild(target);
        new window.PartnersCoupang.G({
          id: Number(partnerId),
          template,
          trackingCode,
          width: String(w),
          height: String(h),
          tsource: '',
          // partnerId 의 위젯이 querySelector 로 마지막 div 찾는 경우가 많아 target 만 마지막에 두면 됨
        });
      } catch (e) {
        console.warn('CoupangSlot render failed', e);
      }
    };

    if (!script) {
      script = document.createElement('script');
      script.id = scriptId;
      script.src = 'https://ads-partners.coupang.com/g.js';
      script.async = true;
      script.onload = renderBanner;
      document.head.appendChild(script);
    } else if (window.PartnersCoupang) {
      renderBanner();
    } else {
      script.addEventListener('load', renderBanner);
    }
  }, [partnerId, trackingCode, template, w, h, position]);

  if (!partnerId) {
    return <AdSlot position={position} network="placeholder" />;
  }

  return (
    <AdSlot position={position} network="coupang">
      <div ref={ref} style={{ minHeight: h, width: '100%', overflow: 'hidden' }} />
    </AdSlot>
  );
}
