import type { NextConfig } from 'next';

const gatewayOrigin = process.env.NEXT_PUBLIC_GATEWAY_ORIGIN || 'http://localhost:8080';
const marketingOrigin = process.env.MARKETING_DIRECT_ORIGIN || 'http://localhost:8088';

const nextConfig: NextConfig = {
  async rewrites() {
    return [
      {
        source: '/api/v1/:path*',
        destination: `${gatewayOrigin}/api/v1/:path*`,
      },
      {
        source: '/MARKETING/:path*',
        destination: `${gatewayOrigin}/MARKETING/:path*`,
      },
      {
        source: '/gateway-actuator/:path*',
        destination: `${gatewayOrigin}/actuator/:path*`,
      },
      {
        source: '/marketing-actuator/:path*',
        destination: `${marketingOrigin}/actuator/:path*`,
      },
    ];
  },
};

export default nextConfig;
