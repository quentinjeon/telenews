/**
 * 스크린샷 캡처 스크립트
 * 새로 개발된 페이지들의 스크린샷을 Docs/screenshots/ 에 저장
 */
import { chromium } from 'playwright';
import { existsSync, mkdirSync } from 'fs';
import path from 'path';

const SCREENSHOT_DIR = './Docs/screenshots';
const BASE_URL = 'http://localhost:3000';
const API_URL = 'http://localhost:8080';

// 스크린샷 대상 페이지 목록
const pages = [
  // 공개 페이지
  { name: '07-news-feed-categories', url: '/', description: '뉴스 피드 (카테고리 필터)', waitFor: 3000 },
  
  // 로그인 페이지
  { name: '08-login', url: '/login', description: '관리자 로그인', waitFor: 2000 },
  
  // 관리자 페이지 (로그인 필요)
  { name: '09-admin-dashboard', url: '/dashboard', description: '관리자 대시보드', needsAuth: true, waitFor: 3000 },
  { name: '10-source-management', url: '/dashboard/channels', description: '소스 관리 (채널/RSS)', needsAuth: true, waitFor: 3000 },
  { name: '11-theme-management', url: '/dashboard/channels', description: '테마 관리', needsAuth: true, waitFor: 3000, clickTab: '테마 관리' },
  { name: '12-classification-rules', url: '/dashboard/classification', description: '분류 규칙 관리', needsAuth: true, waitFor: 4000 },
  { name: '13-news-curation', url: '/dashboard/curation', description: '뉴스 큐레이션', needsAuth: true, waitFor: 3000 },
];

async function main() {
  // 스크린샷 디렉토리 확인
  if (!existsSync(SCREENSHOT_DIR)) {
    mkdirSync(SCREENSHOT_DIR, { recursive: true });
  }

  const browser = await chromium.launch({ headless: true });
  const context = await browser.newContext({
    viewport: { width: 1440, height: 900 },
    deviceScaleFactor: 2,
    locale: 'ko-KR',
  });

  const page = await context.newPage();

  // 1. 먼저 로그인하여 토큰 획득
  console.log('🔐 관리자 로그인 중...');
  try {
    const loginResponse = await fetch(`${API_URL}/api/v1/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ username: 'admin', password: 'admin1234!' }),
    });
    const loginData = await loginResponse.json();
    
    if (!loginData.data?.accessToken) {
      console.error('❌ 로그인 실패:', loginData);
      await browser.close();
      return;
    }

    const authState = {
      state: {
        accessToken: loginData.data.accessToken,
        refreshToken: loginData.data.refreshToken,
        username: loginData.data.username,
        role: loginData.data.role,
        isAuthenticated: true,
      },
      version: 0,
    };

    // localStorage에 인증 정보 주입
    await context.addInitScript((authData) => {
      window.localStorage.setItem('telenews-auth', JSON.stringify(authData));
    }, authState);

    console.log('✅ 로그인 성공');
  } catch (err) {
    console.error('❌ 로그인 API 호출 실패:', err.message);
    await browser.close();
    return;
  }

  // 2. 각 페이지 스크린샷 캡처
  for (const pageConfig of pages) {
    try {
      console.log(`📸 캡처 중: ${pageConfig.description} (${pageConfig.name})...`);
      
      await page.goto(`${BASE_URL}${pageConfig.url}`, { 
        waitUntil: 'networkidle',
        timeout: 30000,
      });

      // 추가 대기 (데이터 로딩)
      await page.waitForTimeout(pageConfig.waitFor || 2000);

      // 탭 클릭이 필요한 경우
      if (pageConfig.clickTab) {
        try {
          const tab = page.getByRole('tab', { name: pageConfig.clickTab }).first();
          if (await tab.isVisible()) {
            await tab.click();
            await page.waitForTimeout(2000);
          } else {
            // 텍스트로 시도
            const tabByText = page.getByText(pageConfig.clickTab, { exact: false }).first();
            if (await tabByText.isVisible()) {
              await tabByText.click();
              await page.waitForTimeout(2000);
            }
          }
        } catch (e) {
          console.log(`  ⚠️ 탭 "${pageConfig.clickTab}" 클릭 실패, 현재 화면으로 캡처`);
        }
      }

      const screenshotPath = path.join(SCREENSHOT_DIR, `${pageConfig.name}.png`);
      await page.screenshot({ 
        path: screenshotPath,
        fullPage: false,
      });
      
      console.log(`  ✅ 저장: ${screenshotPath}`);
    } catch (err) {
      console.error(`  ❌ 실패: ${pageConfig.name} - ${err.message}`);
    }
  }

  await browser.close();
  console.log('\n🎉 스크린샷 캡처 완료!');
}

main().catch(console.error);
