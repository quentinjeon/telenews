import type { NextConfig } from "next";

/**
 * BACKEND_BASE_URL  백엔드 Spring Boot 서버 주소 (서버사이드 env, NEXT_PUBLIC_ 불필요)
 *                   프로덕션: https://api.yourdomain.com
 *                   개발:     http://localhost:8088  (기본값)
 *
 * AGENT_SERVE_URL   agent-serve FastAPI 주소 (서버사이드 env)
 *                   프로덕션: https://agent.yourdomain.com
 *                   개발:     http://localhost:8089  (기본값)
 *                   → src/app/api/agent/[...path]/route.ts 에서 사용
 */
const BACKEND_BASE_URL = process.env.BACKEND_BASE_URL || "http://localhost:8088";

const nextConfig: NextConfig = {
  images: {
    remotePatterns: [
      { protocol: "https", hostname: "**" },
      { protocol: "http", hostname: "**" },
    ],
  },
  // 백엔드 API 프록시 — /api/v1/* 만 대상 (agent proxy route handler 와 충돌 방지)
  // Next.js route handler(/api/agent/*) 가 rewrite 보다 우선순위 높음
  async rewrites() {
    return [
      {
        source: "/api/v1/:path*",
        destination: `${BACKEND_BASE_URL}/api/v1/:path*`,
      },
    ];
  },
  // Wedge IA 이전 — /why-moved/* 가 top-level 로 승격됐다. 기존 공유 링크
  // (Telegram·X·문서 등)가 살아남도록 308(permanent)로 영구 이동.
  async redirects() {
    return [
      { source: "/why-moved", destination: "/", permanent: true },
      {
        source: "/why-moved/preview",
        destination: "/preview",
        permanent: true,
      },
      {
        source: "/why-moved/onboarding",
        destination: "/onboarding",
        permanent: true,
      },
      {
        source: "/why-moved/b/:id",
        destination: "/b/:id",
        permanent: true,
      },
    ];
  },
  async headers() {
    return [
      {
        source: "/:path*",
        headers: [
          {
            key: "X-Robots-Tag",
            value: "noindex, nofollow, noarchive, nosnippet, noimageindex",
          },
        ],
      },
    ];
  },
};

export default nextConfig;
