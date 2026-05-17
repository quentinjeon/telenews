/**
 * README용 스크린샷 자동 캡처 스크립트
 * - 공개 페이지(`/`, `/analysis`)와 어드민 페이지(`/dashboard/*`)를 자동 캡처
 * - 사용: cd frontend && node scripts/capture-screenshots.mjs
 */

import { chromium } from 'playwright';
import { mkdir } from 'node:fs/promises';
import { resolve } from 'node:path';

const FRONTEND_URL = process.env.FRONTEND_URL ?? 'http://localhost:3000';
const ADMIN_USERNAME = process.env.ADMIN_USERNAME ?? 'admin';
const ADMIN_PASSWORD = process.env.ADMIN_PASSWORD ?? 'admin1234!';
const OUTPUT_DIR = resolve(process.cwd(), '../Docs/screenshots');

/** 캡처할 페이지 목록 */
const PAGES = [
  { route: '/', file: '14-main-feed-trending.png', auth: false, wait: 2500, fullPage: false, viewport: { width: 1440, height: 1400 } },
  { route: '/analysis', file: '15-stock-analysis.png', auth: false, wait: 6000, fullPage: false, viewport: { width: 1440, height: 1100 } },
  { route: '/dashboard', file: '16-admin-dashboard-v2.png', auth: true, wait: 2000, fullPage: true },
  { route: '/dashboard/feed', file: '17-admin-feed-rules.png', auth: true, wait: 2500, fullPage: true },
  { route: '/dashboard/clusters', file: '18-admin-clusters.png', auth: true, wait: 2500, fullPage: true },
  { route: '/dashboard/category-anchors', file: '19-admin-anchors.png', auth: true, wait: 2500, fullPage: true },
  { route: '/dashboard/prompts', file: '20-admin-prompts.png', auth: true, wait: 2000, fullPage: true },
  { route: '/dashboard/contents', file: '21-admin-contents-wizard.png', auth: true, wait: 2000, fullPage: true },
];

/** 종목 분석 페이지용 zustand persist 시드 (삼성전자 005930 미리 선택) */
const STOCK_ANALYSIS_SEED = JSON.stringify({
  state: {
    selectedStockCode: '005930',
    favoriteStocks: ['005930', '000660', '035420', '035720', 'NVDA'],
    chartPeriod: '1M',
    selectedDate: null,
  },
  version: 0,
});

async function login(page) {
  console.log(`[login] 로그인 진행: ${ADMIN_USERNAME}`);
  await page.goto(`${FRONTEND_URL}/login`, { waitUntil: 'networkidle' });
  await page.fill('input#username', ADMIN_USERNAME);
  await page.fill('input#password', ADMIN_PASSWORD);
  await Promise.all([
    page.waitForURL(/\/dashboard/, { timeout: 15000 }),
    page.click('button[type="submit"]'),
  ]);
  console.log('[login] 성공');
}

async function capture(page, entry) {
  const { route, file, wait, fullPage = true, viewport } = entry;
  const url = `${FRONTEND_URL}${route}`;
  const out = resolve(OUTPUT_DIR, file);
  console.log(`[capture] ${route} -> ${file}`);
  if (viewport) {
    await page.setViewportSize(viewport);
  }
  await page.goto(url, { waitUntil: 'networkidle', timeout: 30000 });
  await page.waitForTimeout(wait);
  await page.screenshot({ path: out, fullPage });
}

async function main() {
  await mkdir(OUTPUT_DIR, { recursive: true });

  const browser = await chromium.launch();
  const context = await browser.newContext({
    viewport: { width: 1440, height: 900 },
    deviceScaleFactor: 2, // Retina 해상도
    locale: 'ko-KR',
  });

  // 종목 분석 페이지 진입 전에 localStorage에 삼성전자 선택 상태 시드
  await context.addInitScript((seed) => {
    try {
      window.localStorage.setItem('stock-analysis', seed);
    } catch (e) {
      // ignore (SSR 등)
    }
  }, STOCK_ANALYSIS_SEED);

  const page = await context.newPage();

  let authenticated = false;
  for (const entry of PAGES) {
    if (entry.auth && !authenticated) {
      await login(page);
      authenticated = true;
    }
    try {
      await capture(page, entry);
    } catch (err) {
      console.error(`[capture] 실패 ${entry.route}: ${err.message}`);
    }
  }

  await browser.close();
  console.log('완료');
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
