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
};

export default nextConfig;
