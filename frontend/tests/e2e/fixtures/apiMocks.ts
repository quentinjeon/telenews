import type { Page, Route } from "@playwright/test";

/**
 * 백엔드가 없는 CI 환경을 위해 NEXT_PUBLIC_API_BASE_URL 호출을 모두 모킹한다.
 * — 실제 백엔드와 함께 돌리려면 이 함수를 호출하지 말 것.
 */
export async function mockBackend(page: Page) {
  await page.route("**/api/v1/articles*", async (route: Route) => {
    const url = new URL(route.request().url());
    if (url.pathname.match(/\/api\/v1\/articles\/\d+$/)) {
      return route.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          success: true,
          data: sampleArticle(1),
          message: null,
          errorCode: null,
          timestamp: new Date().toISOString(),
        }),
      });
    }
    return route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        success: true,
        data: {
          content: [sampleArticle(1), sampleArticle(2), sampleArticle(3)],
          totalElements: 3,
          totalPages: 1,
          page: 0,
          size: 30,
        },
        message: null,
        errorCode: null,
        timestamp: new Date().toISOString(),
      }),
    });
  });

  await page.route("**/api/v1/articles/*/view", (route) =>
    route.fulfill({
      status: 204,
      body: "",
    }),
  );

  await page.route("**/api/v1/themes", (route) =>
    route.fulfill({
      status: 200,
      contentType: "application/json",
      body: JSON.stringify({
        success: true,
        data: [
          { id: 1, slug: "ECONOMY", name: "경제", description: "경제 뉴스" },
          { id: 2, slug: "TECH", name: "IT/기술", description: "IT 뉴스" },
        ],
      }),
    }),
  );
}

function sampleArticle(id: number) {
  return {
    id,
    title: `[E2E] 샘플 기사 ${id}`,
    summary: "E2E 테스트용 더미 요약입니다.",
    keywords: ["E2E", "샘플"],
    category: "ECONOMY",
    contentType: "NEWS",
    sourceType: "NEWS_OUTLET",
    importanceScore: 0.7,
    sentiment: "NEUTRAL",
    contentHash: `hash-${id}`,
    sourceChannel: { id: 1, name: "샘플 매체" },
    status: id === 1 ? "AUTO_PUBLISHED" : "PUBLISHED",
    publishedAt: new Date().toISOString(),
    createdAt: new Date().toISOString(),
    viewCount: id * 10,
    publishedBy: id === 1 ? "AUTO" : "MANUAL",
    feedScore: 0.8 - id * 0.1,
  };
}
