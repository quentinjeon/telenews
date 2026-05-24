'use client';

/**
 * Google AdSense 광고 슬롯.
 *
 * 환경변수:
 *   NEXT_PUBLIC_ADSENSE_CLIENT_ID    ca-pub-XXXXXXXXXXXXXXXX (필수)
 *   NEXT_PUBLIC_ADSENSE_SLOT_TOP     본문 상단 slot id
 *   NEXT_PUBLIC_ADSENSE_SLOT_MID     본문 중간 slot id
 *   NEXT_PUBLIC_ADSENSE_SLOT_BOTTOM  본문 하단 slot id
 *   NEXT_PUBLIC_ADSENSE_SLOT_SIDE    사이드 (옵션)
 *
 * ⚠ AdSense 정책:
 *   - localhost 거부 — public domain 필수
 *   - 사이트 심사 통과 필요 (1~2주)
 *   - public/ads.txt 파일에 publisher ID 등록 필요
 *
 * 미설정 또는 localhost → placeholder.
 */
import { useEffect } from 'react';
import { AdSlot, AdPosition } from './AdSlot';

interface AdSenseSlotProps {
  position: AdPosition;
  format?: 'auto' | 'rectangle' | 'horizontal' | 'vertical';
}

declare global {
  interface Window {
    adsbygoogle?: unknown[];
  }
}

const SLOT_ENV_MAP: Record<AdPosition, string | undefined> = {
  top: process.env.NEXT_PUBLIC_ADSENSE_SLOT_TOP,
  mid: process.env.NEXT_PUBLIC_ADSENSE_SLOT_MID,
  bottom: process.env.NEXT_PUBLIC_ADSENSE_SLOT_BOTTOM,
  side: process.env.NEXT_PUBLIC_ADSENSE_SLOT_SIDE,
};

export function AdSenseSlot({ position, format = 'auto' }: AdSenseSlotProps) {
  const clientId = process.env.NEXT_PUBLIC_ADSENSE_CLIENT_ID;
  const slotId = SLOT_ENV_MAP[position];

  useEffect(() => {
    if (!clientId || !slotId) return;
    if (typeof window === 'undefined') return;

    // localhost 에서는 push 해도 의미 없음 — 거부됨. 그래도 시도는 함 (개발자가 인지하도록).
    try {
      (window.adsbygoogle = window.adsbygoogle || []).push({});
    } catch (e) {
      console.warn('AdSense push failed', e);
    }
  }, [clientId, slotId]);

  if (!clientId || !slotId) {
    return <AdSlot position={position} network="placeholder" />;
  }

  return (
    <AdSlot position={position} network="adsense">
      <ins
        className="adsbygoogle"
        style={{ display: 'block', minHeight: position === 'side' ? 250 : 100 }}
        data-ad-client={clientId}
        data-ad-slot={slotId}
        data-ad-format={format}
        data-full-width-responsive="true"
      />
    </AdSlot>
  );
}

/**
 * AdSense script tag — _app 또는 layout 의 <head> 에 1회만 삽입.
 * Next.js Script 컴포넌트로 wrap 하는 게 정석이지만 layout 단순화를 위해 client 컴포넌트에서.
 */
export function AdSenseScript() {
  const clientId = process.env.NEXT_PUBLIC_ADSENSE_CLIENT_ID;

  useEffect(() => {
    if (!clientId) return;
    if (typeof window === 'undefined') return;

    const id = 'adsbygoogle-js';
    if (document.getElementById(id)) return;

    const script = document.createElement('script');
    script.id = id;
    script.async = true;
    script.crossOrigin = 'anonymous';
    script.src = `https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js?client=${clientId}`;
    document.head.appendChild(script);
  }, [clientId]);

  return null;
}
