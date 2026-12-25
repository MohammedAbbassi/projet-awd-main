'use client';

import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { AppShell } from '@/components/AppShell';
import { StatusBadge } from '@/components/StatusBadge';
import { APP_ENV } from '@/lib/env';
import {
  observabilityApi,
  type GatewayRouteInfo,
  type MetricSampleResponse,
} from '@/lib/observability-api';
import type { ActuatorHealthResponse, CircuitBreakerSnapshot } from '@/types/marketing';

const PREFERRED_METRICS = [
  'process.uptime',
  'jvm.memory.used',
  'system.cpu.usage',
  'http.server.requests',
  'resilience4j.circuitbreaker.calls',
];

export default function AdminObservabilityPage() {
  const [loading, setLoading] = useState(true);
  const [lastUpdated, setLastUpdated] = useState<string | null>(null);
  const [gatewayHealth, setGatewayHealth] = useState<ActuatorHealthResponse | null>(null);
  const [marketingHealth, setMarketingHealth] = useState<ActuatorHealthResponse | null>(null);
  const [gatewayRoutes, setGatewayRoutes] = useState<GatewayRouteInfo[]>([]);
  const [circuitBreakers, setCircuitBreakers] = useState<CircuitBreakerSnapshot[]>([]);
  const [metricNames, setMetricNames] = useState<string[]>([]);
  const [marketingInfo, setMarketingInfo] = useState<Record<string, unknown> | null>(null);

  const [metricSearch, setMetricSearch] = useState('');
  const [selectedMetric, setSelectedMetric] = useState('process.uptime');
  const [metricDetail, setMetricDetail] = useState<MetricSampleResponse | null>(null);
  const [metricLoading, setMetricLoading] = useState(false);

  const loadMetric = useCallback(async (name: string) => {
    if (!name.trim()) {
      setMetricDetail(null);
      return;
    }
    setSelectedMetric(name);
    setMetricLoading(true);
    try {
      const detail = await observabilityApi.getMarketingMetricDetail(name);
      setMetricDetail(detail);
    } finally {
      setMetricLoading(false);
    }
  }, []);

  const refreshAll = useCallback(async () => {
    setLoading(true);
    try {
      const [gwHealth, mkHealth, routes, cbs, names, info] = await Promise.all([
        observabilityApi.getGatewayHealth(),
        observabilityApi.getMarketingHealth(),
        observabilityApi.getGatewayRoutes(),
        observabilityApi.getCircuitBreakers(),
        observabilityApi.getMarketingMetricNames(),
        observabilityApi.getMarketingInfo(),
      ]);

      setGatewayHealth(gwHealth);
      setMarketingHealth(mkHealth);
      setGatewayRoutes(routes);
      setCircuitBreakers(cbs);
      setMetricNames(names);
      setMarketingInfo(info);
      setLastUpdated(new Date().toLocaleTimeString('fr-FR'));

      if (names.length > 0) {
        const defaultName =
          names.includes(selectedMetric)
            ? selectedMetric
            : (PREFERRED_METRICS.find((m) => names.includes(m)) ?? names[0]);
        await loadMetric(defaultName);
      } else {
        setMetricDetail(null);
      }
    } finally {
      setLoading(false);
    }
  }, [loadMetric, selectedMetric]);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void refreshAll();
    }, 0);
    return () => window.clearTimeout(timer);
    // Initial snapshot load on mount; manual refresh button triggers subsequent fetches.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const filteredMetricNames = useMemo(() => {
    const q = metricSearch.trim().toLowerCase();
    const source = q ? metricNames.filter((m) => m.toLowerCase().includes(q)) : metricNames;
    return source.slice(0, 60);
  }, [metricNames, metricSearch]);

  const gatewayComponents = Object.entries(gatewayHealth?.components ?? {});
  const marketingComponents = Object.entries(marketingHealth?.components ?? {});

  return (
    <AppShell allowedRoles={['ROLE_ADMIN']}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Observabilite Microservices &amp; Resilience</h1>
          <p className="page-subtitle">
            Supervision admin via Next.js proxies (<code>/gateway-actuator</code> &amp;{' '}
            <code>/marketing-actuator</code>), Resilience4j et routes Spring Cloud Gateway.
          </p>
        </div>
        <div className="page-actions">
          <a
            className="btn btn-secondary"
            href={APP_ENV.eurekaDashboardUrl}
            target="_blank"
            rel="noreferrer"
          >
            Eureka (8761)
          </a>
          <a
            className="btn btn-secondary"
            href={APP_ENV.swaggerGatewayUrl}
            target="_blank"
            rel="noreferrer"
          >
            Swagger Gateway (8080)
          </a>
          <button
            type="button"
            className="btn btn-primary"
            onClick={() => void refreshAll()}
            disabled={loading}
          >
            {loading ? 'Actualisation...' : 'Actualiser'}
          </button>
        </div>
      </div>

      {lastUpdated ? (
        <p className="muted" style={{ marginBottom: '0.85rem' }}>
          Derniere synchronisation : {lastUpdated} &bull; Endpoints cibles : {APP_ENV.apiBaseUrl}
        </p>
      ) : null}

      <div className="kpi-grid">
        <div className="kpi-card">
          <span className="kpi-label">API Gateway (:8080)</span>
          <div style={{ marginTop: '0.25rem' }}>
            <StatusBadge value={gatewayHealth?.status ?? 'DOWN'} />
          </div>
          <span className="kpi-hint">{gatewayRoutes.length} route(s) exposee(s)</span>
        </div>

        <div className="kpi-card">
          <span className="kpi-label">Marketing Service (:8088)</span>
          <div style={{ marginTop: '0.25rem' }}>
            <StatusBadge value={marketingHealth?.status ?? 'DOWN'} />
          </div>
          <span className="kpi-hint">
            {marketingComponents.length} composant(s) Actuator detecte(s)
          </span>
        </div>

        <div className="kpi-card">
          <span className="kpi-label">Circuit Breakers</span>
          <span className="kpi-value">{circuitBreakers.length}</span>
          <span className="kpi-hint">Instances Resilience4j surveillees</span>
        </div>

        <div className="kpi-card">
          <span className="kpi-label">Metriques JVM / HTTP</span>
          <span className="kpi-value">{metricNames.length}</span>
          <span className="kpi-hint">Exposees via Actuator /metrics</span>
        </div>
      </div>

      <div className="grid-2" style={{ marginBottom: '1rem' }}>
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Composants Sante — Marketing Service</h2>
            <StatusBadge value={marketingHealth?.status ?? 'DOWN'} />
          </div>
          {marketingComponents.length === 0 ? (
            <div className="empty-state">
              Actuator Marketing Service indisponible ou details proteges sur le port 8088.
            </div>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Composant</th>
                    <th>Etat</th>
                    <th>Details</th>
                  </tr>
                </thead>
                <tbody>
                  {marketingComponents.map(([name, info]) => (
                    <tr key={name}>
                      <td>
                        <strong>{name}</strong>
                      </td>
                      <td>
                        <StatusBadge value={info.status ?? 'UNKNOWN'} />
                      </td>
                      <td className="muted">
                        {info.details ? JSON.stringify(info.details) : 'Aucun detail'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Composants Sante — API Gateway</h2>
            <StatusBadge value={gatewayHealth?.status ?? 'DOWN'} />
          </div>
          {gatewayComponents.length === 0 ? (
            <div className="empty-state">
              Actuator API Gateway indisponible ou details limites sur le port 8080.
            </div>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Composant</th>
                    <th>Etat</th>
                    <th>Details</th>
                  </tr>
                </thead>
                <tbody>
                  {gatewayComponents.map(([name, info]) => (
                    <tr key={name}>
                      <td>
                        <strong>{name}</strong>
                      </td>
                      <td>
                        <StatusBadge value={info.status ?? 'UNKNOWN'} />
                      </td>
                      <td className="muted">
                        {info.details ? JSON.stringify(info.details) : 'Aucun detail'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>

      <section className="card" style={{ marginBottom: '1rem' }}>
        <div className="card-header">
          <h2 className="card-title">Resilience4j — Circuit Breakers</h2>
          <span className="muted">Appels synchrones (ex: StoreServiceClient)</span>
        </div>
        {circuitBreakers.length === 0 ? (
          <div className="empty-state">
            Aucun circuit breaker reporte (verifiez l&apos;exposition Actuator <code>/circuitbreakers</code>).
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Nom</th>
                  <th>Etat</th>
                  <th>Taux echec</th>
                  <th>Appels lents</th>
                  <th>Bufferises</th>
                  <th>Echecs</th>
                  <th>Bloques</th>
                </tr>
              </thead>
              <tbody>
                {circuitBreakers.map((cb) => (
                  <tr key={cb.name}>
                    <td>
                      <strong>{cb.name}</strong>
                    </td>
                    <td>
                      <StatusBadge value={cb.state} />
                    </td>
                    <td className="tabular">{cb.failureRate ?? '-'}</td>
                    <td className="tabular">{cb.slowCallRate ?? '-'}</td>
                    <td className="tabular">{cb.bufferedCalls ?? 0}</td>
                    <td className="tabular">{cb.failedCalls ?? 0}</td>
                    <td className="tabular">{cb.notPermittedCalls ?? 0}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="card" style={{ marginBottom: '1rem' }}>
        <div className="card-header">
          <h2 className="card-title">Routes Spring Cloud API Gateway</h2>
          <span className="muted">Routage dynamique via Eureka (lb://MARKETING-SERVICE)</span>
        </div>
        {gatewayRoutes.length === 0 ? (
          <div className="empty-state">
            Liste <code>/actuator/gateway/routes</code> indisponible ou vide. Verifiez que la Gateway (8080) est demarree avec Actuator Gateway actif.
          </div>
        ) : (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Route ID</th>
                  <th>URI cible</th>
                  <th>Predicat</th>
                  <th>Ordre</th>
                </tr>
              </thead>
              <tbody>
                {gatewayRoutes.map((route, idx) => (
                  <tr key={route.route_id ?? `route-${idx}`}>
                    <td>
                      <strong>{route.route_id ?? `route-${idx}`}</strong>
                    </td>
                    <td>
                      <code>{route.uri ?? '-'}</code>
                    </td>
                    <td className="muted">{route.predicate ?? '-'}</td>
                    <td className="tabular">{route.order ?? 0}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <div className="grid-2">
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Explorateur de metriques Actuator</h2>
            {metricLoading ? <span className="muted">Chargement...</span> : null}
          </div>
          <div className="toolbar" style={{ padding: '0.65rem', marginBottom: '0.85rem' }}>
            <div className="field grow">
              <label htmlFor="metric-search">Filtrer une metrique</label>
              <input
                id="metric-search"
                type="text"
                value={metricSearch}
                onChange={(e) => setMetricSearch(e.target.value)}
                placeholder="ex: jvm, http, resilience4j..."
              />
            </div>
            <div className="field grow">
              <label htmlFor="metric-select">Metrique selectionnee</label>
              <select
                id="metric-select"
                value={selectedMetric}
                onChange={(e) => void loadMetric(e.target.value)}
                disabled={metricNames.length === 0}
              >
                {filteredMetricNames.length === 0 ? (
                  <option value="">Aucune metrique</option>
                ) : (
                  filteredMetricNames.map((name) => (
                    <option key={name} value={name}>
                      {name}
                    </option>
                  ))
                )}
              </select>
            </div>
          </div>

          {metricDetail ? (
            <div>
              <p style={{ fontWeight: 600 }}>{metricDetail.name}</p>
              <p className="muted" style={{ marginBottom: '0.75rem' }}>
                {metricDetail.description ?? 'Aucune description'}
                {metricDetail.baseUnit ? ` (${metricDetail.baseUnit})` : ''}
              </p>
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Statistique</th>
                      <th>Valeur</th>
                    </tr>
                  </thead>
                  <tbody>
                    {(metricDetail.measurements ?? []).map((m, idx) => (
                      <tr key={`${m.statistic}-${idx}`}>
                        <td>{m.statistic}</td>
                        <td className="tabular">{m.value}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          ) : (
            <div className="empty-state">
              Selectionnez une metrique lorsque Marketing Service (:8088) est demarre.
            </div>
          )}
        </section>

        <section className="card">
          <div className="card-header">
            <h2 className="card-title">Actuator /info — Marketing Service</h2>
          </div>
          {marketingInfo && Object.keys(marketingInfo).length > 0 ? (
            <pre
              style={{
                margin: 0,
                padding: '0.85rem',
                borderRadius: '8px',
                background: 'var(--bg-subtle)',
                border: '1px solid var(--border)',
                overflowX: 'auto',
                fontSize: '0.8rem',
              }}
            >
              {JSON.stringify(marketingInfo, null, 2)}
            </pre>
          ) : (
            <div className="empty-state">
              Aucune donnee retournee par <code>/actuator/info</code>.
            </div>
          )}
        </section>
      </div>
    </AppShell>
  );
}
