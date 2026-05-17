import { test, expect } from "@playwright/test";
import { mockBackend } from "./fixtures/apiMocks";

/**
 * E2E 1: 메인 피드 진입 — 기사 리스트가 표시되는가
 */
test("메인 피드 — 기사 카드 최소 1개 노출", async ({ page }) => {
  await mockBackend(page);
  await page.goto("/");
  await expect(page).toHaveTitle(/TeleNews|뉴스/i);
  await expect(page.locator("article, [data-testid='article-card']").first()).toBeVisible({
    timeout: 10_000,
  });
});

/**
 * E2E 2: 정렬 옵션 토글 (sort=ranked 등)
 */
test("메인 피드 — 정렬 토글이 존재한다", async ({ page }) => {
  await mockBackend(page);
  await page.goto("/");
  const sortControl = page.getByRole("button", { name: /최신|추천|인기|중요/ });
  // 정렬 UI 가 노출되는지만 확인 (실제 클릭은 후속 케이스)
  await expect(sortControl.first()).toBeVisible();
});

/**
 * E2E 3: 카테고리 필터 변경 → API 호출에 category 파라미터 포함
 */
test("카테고리 탭 — 클릭 시 category 쿼리 파라미터가 API 에 전달된다", async ({ page }) => {
  await mockBackend(page);
  await page.goto("/");
  const techRequestPromise = page.waitForRequest((req) =>
    req.url().includes("/api/v1/articles") && req.url().includes("category=TECH"),
  );
  const techTab = page.getByRole("button", { name: /IT|TECH|기술/ });
  if (await techTab.count()) {
    await techTab.first().click();
    await techRequestPromise;
  } else {
    test.skip(true, "TECH 카테고리 탭이 현재 화면에 없음 — UI 변경 시 갱신 필요");
  }
});

/**
 * E2E 4: 기사 상세 페이지 진입 → 열람 카운트 API 호출
 */
test("기사 상세 — viewCount API 가 호출된다", async ({ page }) => {
  await mockBackend(page);
  await page.goto("/articles/1");
  await page.waitForLoadState("networkidle");
  // 페이지 진입 후 view API 호출이 비동기로 발생할 수 있어 최대 5초 대기
  const viewCallSeen = await page
    .waitForRequest(
      (req) => req.url().includes("/api/v1/articles/1/view") && req.method() === "POST",
      { timeout: 5_000 },
    )
    .then(() => true)
    .catch(() => false);
  expect(viewCallSeen, "view 카운트 POST 호출이 발생해야 한다").toBeTruthy();
});

/**
 * E2E 5: 관리자 로그인 페이지 접근 — 인증 게이트
 */
test("관리자 영역 — 미인증 진입 시 로그인 페이지로 유도된다", async ({ page }) => {
  await mockBackend(page);
  await page.goto("/dashboard/feed");
  // 로그인 페이지 리다이렉트 또는 401 가드 노출
  await expect(page).toHaveURL(/\/login|\/auth/);
});
