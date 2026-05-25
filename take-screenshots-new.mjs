/**
 * 신규 페이지 스크린샷 캡쳐 스크립트 (README 22~ 번대 추가용)
 *
 * 캡쳐 대상 — 사용자가 합의한 4그룹:
 *   1. /me/* 사용자 수직선 전체
 *   2. 블로그 (/blog, /blog/[trace_id], /b/[id])
 *   3. 분봉 임팩트 클러스터/랭킹/분석
 *   4. DART/agent/category-anchors/feed/contents 추가 어드민
 *
 * 사전 조건:
 *   - 프론트엔드 dev 서버: http://localhost:3003  (port 3000 의 dev 는 hang 상태라 3003 사용)
 *   - 백엔드:                http://localhost:8088
 */
import { chromium } from 'playwright';
import { existsSync, mkdirSync } from 'fs';
import path from 'path';

const SCREENSHOT_DIR = process.env.SCREENSHOT_DIR || '/Users/junyongsub/Snu_gra/openclaw-news/Docs/screenshots';
const BASE_URL = process.env.FRONT_URL || 'http://localhost:3003';
const API_URL  = process.env.API_URL  || 'http://localhost:8088';

// 캡쳐 대상. 번호는 기존 21번 이후로 이어붙임.
const pages = [
  // ── 사용자 수직선 (/me/*) ────────────────────────────
  { name: '22-me-inbox',           url: '/me',                 desc: '사용자 인박스 — 워치리스트 기반 브리핑 큐', needsAuth: true, waitFor: 2500 },
  { name: '23-me-watchlist',       url: '/me/watchlist',       desc: '관심종목 워치리스트',                       needsAuth: true, waitFor: 2500 },
  { name: '24-me-portfolio',       url: '/me/portfolio',       desc: '포트폴리오 — 보유 비중·손익·수직 시그널',    needsAuth: true, waitFor: 2500 },
  { name: '25-me-decisions',       url: '/me/decisions',       desc: '의사결정 저널 — 매수/매도 근거 로그',         needsAuth: true, waitFor: 2500 },
  { name: '26-me-diary',           url: '/me/diary',           desc: '투자 다이어리 — AI 회고 + 자율 메모',          needsAuth: true, waitFor: 2500 },
  { name: '27-me-daily-digest',    url: '/me/daily-digest',    desc: '데일리 다이제스트 — 어제 / 오늘 / 내일',        needsAuth: true, waitFor: 2500 },
  { name: '28-me-thesis-report',   url: '/me/thesis-report',   desc: '투자 가설 리포트 — 종목별 thesis 점검',         needsAuth: true, waitFor: 2500 },
  { name: '29-me-settings',        url: '/me/settings',        desc: '사용자 환경설정 — 알림·테마·계정',               needsAuth: true, waitFor: 2500 },

  // ── 블로그 ─────────────────────────────────────────
  { name: '30-blog-list',          url: '/blog',                                       desc: '공개 AI 분석 리포트 목록 — agent-wallet 자동 생성', waitFor: 3500 },
  { name: '31-blog-detail',        url: '/blog/trace-mpiyphwn-3edc67',                  desc: '블로그 상세 — DART/분봉 임팩트 해설',                waitFor: 3500 },
  { name: '32-b-share-brief',      url: '/b/A',                                        desc: '공유 브리핑 — Why Moved 카드 단독 페이지',           waitFor: 2500 },

  // ── 분봉 임팩트 클러스터/랭킹/분석 ─────────────────
  { name: '33-cluster-ranking',    url: '/dashboard/clusters/ranking',                 desc: '클러스터 트렌딩 랭킹 튜닝 — 가중치 슬라이더 + 미리보기', needsAuth: true, waitFor: 3500 },
  { name: '34-cluster-analytics',  url: '/dashboard/clusters/analytics',               desc: '클러스터 분석 — 카테고리/타임라인 분포',                 needsAuth: true, waitFor: 3500 },
  { name: '35-impact-analysis',    url: '/analysis',                                   desc: '분봉 임팩트 분석 — 캔들 차트 × 뉴스 × AI 시그널',         needsAuth: true, waitFor: 4000 },

  // ── 추가 어드민 (DART / agent / anchors / feed / contents) ──
  { name: '36-admin-dart',         url: '/dashboard/dart',                             desc: 'DART 공시 수집 모니터링',                                needsAuth: true, waitFor: 3000 },
  { name: '37-admin-agent',        url: '/dashboard/agent',                            desc: 'AI 에이전트 시그널 — News/Chart/Portfolio 가중합',         needsAuth: true, waitFor: 3000 },
  { name: '38-admin-anchors',      url: '/dashboard/category-anchors',                 desc: '카테고리 Anchor 관리 — 하이브리드 분류 임베딩',           needsAuth: true, waitFor: 3000 },
  { name: '39-admin-feed-public',  url: '/feed',                                       desc: '어드민 피드 모니터 — 발행 큐/실패/지연 추적',              needsAuth: true, waitFor: 3000 },
  { name: '40-admin-contents-list',url: '/dashboard/contents/list',                    desc: '생성 콘텐츠 보관함 — 트위터/블로그/뉴스레터 이력',        needsAuth: true, waitFor: 3000 },
];

async function main() {
  if (!existsSync(SCREENSHOT_DIR)) mkdirSync(SCREENSHOT_DIR, { recursive: true });

  const browser = await chromium.launch({ headless: true });
  const context = await browser.newContext({
    viewport: { width: 1440, height: 900 },
    deviceScaleFactor: 2,
    locale: 'ko-KR',
  });

  // 1. 로그인 + localStorage 주입
  console.log('🔐 관리자 로그인…');
  const loginRes = await fetch(`${API_URL}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: 'admin', password: 'admin1234!' }),
  });
  const login = await loginRes.json();
  if (!login?.data?.accessToken) {
    console.error('❌ 로그인 실패', login);
    await browser.close();
    process.exit(1);
  }
  const authState = {
    state: {
      accessToken: login.data.accessToken,
      refreshToken: login.data.refreshToken,
      username: login.data.username,
      role: login.data.role,
      isAuthenticated: true,
    },
    version: 0,
  };
  await context.addInitScript((auth) => {
    window.localStorage.setItem('telenews-auth', JSON.stringify(auth));
  }, authState);
  console.log('✅ 로그인 OK');

  const page = await context.newPage();
  page.setDefaultTimeout(60000);

  let okCount = 0;
  for (const p of pages) {
    try {
      console.log(`📸 ${p.name} — ${p.desc}`);
      await page.goto(`${BASE_URL}${p.url}`, { waitUntil: 'domcontentloaded', timeout: 60000 });
      // dev 모드 첫 컴파일은 길 수 있어 networkidle 까지 추가 대기 (best-effort)
      await page.waitForLoadState('networkidle', { timeout: 30000 }).catch(() => {});
      await page.waitForTimeout(p.waitFor ?? 2500);
      const out = path.join(SCREENSHOT_DIR, `${p.name}.png`);
      await page.screenshot({ path: out, fullPage: false });
      console.log(`   ✅ ${out}`);
      okCount += 1;
    } catch (err) {
      console.error(`   ❌ ${p.name}: ${err.message}`);
    }
  }

  await browser.close();
  console.log(`\n🎉 완료: ${okCount}/${pages.length} 캡쳐`);
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
