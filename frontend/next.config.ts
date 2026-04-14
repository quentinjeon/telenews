import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  images: {
    // RSS 피드에서 수집되는 외부 이미지를 허용 (다양한 도메인)
    remotePatterns: [
      {
        protocol: "https",
        hostname: "**",
      },
      {
        protocol: "http",
        hostname: "**",
      },
    ],
  },
  // API 프록시 — 프론트엔드 → 백엔드 (CORS 문제 해결)
  async rewrites() {
    return [
      {
        source: "/api/:path*",
        destination: "http://localhost:8080/api/:path*",
      },
    ];
  },
};

export default nextConfig;
