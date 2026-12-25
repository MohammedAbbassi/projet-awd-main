import type { ActuatorHealthResponse, CircuitBreakerSnapshot } from '@/types/marketing';
import { APP_ENV } from './env';
import { httpRequest } from './http-client';

export interface MetricSampleResponse {
  name: string;
  description?: string;
  baseUnit?: string;
  measurements?: Array<{ statistic: string; value: number }>;
}

export interface GatewayRouteInfo {
  route_id?: string;
  uri?: string;
  predicate?: string;
  order?: number;
}

export const observabilityApi = {
  async getMarketingHealth(): Promise<ActuatorHealthResponse | null> {
    try {
      return await httpRequest<ActuatorHealthResponse>(`${APP_ENV.marketingActuatorUrl}/health`);
    } catch {
      return null;
    }
  },

  async getMarketingInfo(): Promise<Record<string, unknown> | null> {
    try {
      return await httpRequest<Record<string, unknown>>(`${APP_ENV.marketingActuatorUrl}/info`);
    } catch {
      return null;
    }
  },

  async getMarketingMetricNames(): Promise<string[]> {
    try {
      const res = await httpRequest<{ names?: string[] }>(`${APP_ENV.marketingActuatorUrl}/metrics`);
      return res.names ?? [];
    } catch {
      return [];
    }
  },

  async getMarketingMetricDetail(metricName: string): Promise<MetricSampleResponse | null> {
    try {
      return await httpRequest<MetricSampleResponse>(
        `${APP_ENV.marketingActuatorUrl}/metrics/${encodeURIComponent(metricName)}`
      );
    } catch {
      return null;
    }
  },

  async getCircuitBreakers(): Promise<CircuitBreakerSnapshot[]> {
    try {
      const res = await httpRequest<{ circuitBreakers?: Record<string, Record<string, unknown>> }>(
        `${APP_ENV.marketingActuatorUrl}/circuitbreakers`
      );
      return Object.entries(res.circuitBreakers ?? {}).map(([name, cfg]) => ({
        name,
        state: String(cfg.state ?? 'UNKNOWN'),
        failureRate: String(cfg.failureRate ?? '-'),
        slowCallRate: String(cfg.slowCallRate ?? '-'),
        bufferedCalls: Number(cfg.bufferedCalls ?? 0),
        failedCalls: Number(cfg.failedCalls ?? 0),
        notPermittedCalls: Number(cfg.notPermittedCalls ?? 0),
      }));
    } catch {
      return [];
    }
  },

  async getGatewayHealth(): Promise<ActuatorHealthResponse | null> {
    try {
      return await httpRequest<ActuatorHealthResponse>(`${APP_ENV.gatewayActuatorUrl}/health`);
    } catch {
      return null;
    }
  },

  async getGatewayRoutes(): Promise<GatewayRouteInfo[]> {
    try {
      return await httpRequest<GatewayRouteInfo[]>(`${APP_ENV.gatewayActuatorUrl}/gateway/routes`);
    } catch {
      return [];
    }
  },
};
