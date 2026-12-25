'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { AppShell } from '@/components/AppShell';
import { StatusBadge } from '@/components/StatusBadge';
import { extractApiError } from '@/lib/api-error';
import { marketingApi } from '@/lib/marketing-api';
import type {
  CampaignResponse,
  MarketingPerformanceOverviewResponse,
  PublicationResponse,
} from '@/types/marketing';

export default function DashboardPage() {
  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [overview, setOverview] = useState<MarketingPerformanceOverviewResponse | null>(null);
  const [recentCampaigns, setRecentCampaigns] = useState<CampaignResponse[]>([]);
  const [upcomingPosts, setUpcomingPosts] = useState<PublicationResponse[]>([]);

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const [ov, camps, pubs] = await Promise.all([
        marketingApi.getPerformanceOverview(),
        marketingApi.getCampaigns({ page: 0, size: 5, sortBy: 'createdAt', direction: 'desc' }),
        marketingApi.getPublications({ page: 0, size: 5, sortBy: 'scheduledDate', direction: 'asc' }),
      ]);
      setOverview(ov);
      setRecentCampaigns(camps.content);
      setUpcomingPosts(pubs.content);
    } catch (err) {
      setErrorMsg(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void loadDashboard();
    }, 0);
    return () => window.clearTimeout(timer);
  }, [loadDashboard]);

  return (
    <AppShell>
      <div className="page-header">
        <div>
          <h1 className="page-title">Tableau de bord Marketing Studio</h1>
          <p className="page-subtitle">
            Synthese temps reel de vos campagnes, publications planifiees et engagement social.
          </p>
        </div>
        <div className="page-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => void loadDashboard()}
            disabled={loading}
          >
            Actualiser
          </button>
          <Link className="btn btn-primary" href="/campaigns">
            Gerer les campagnes
          </Link>
        </div>
      </div>

      {errorMsg ? (
        <div className="banner-error" style={{ marginBottom: '1rem' }}>
          {errorMsg}
        </div>
      ) : null}

      {loading ? (
        <div className="card">Chargement du tableau de bord...</div>
      ) : overview ? (
        <>
          <div className="kpi-grid">
            <div className="kpi-card">
              <span className="kpi-label">Campagnes totales</span>
              <span className="kpi-value">{overview.totalCampaigns}</span>
              <span className="kpi-hint">{overview.activeCampaigns} active(s)</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Comptes connectes</span>
              <span className="kpi-value">{overview.connectedSocialAccounts}</span>
              <span className="kpi-hint">
                <Link href="/social-accounts">Gerer les canaux</Link>
              </span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Publications</span>
              <span className="kpi-value">{overview.totalPublications}</span>
              <span className="kpi-hint">
                {overview.publishedPublications} publiees &bull; {overview.scheduledPublications}{' '}
                planifiees
              </span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Portee cumulee</span>
              <span className="kpi-value">{overview.totalReach.toLocaleString('fr-FR')}</span>
              <span className="kpi-hint">
                {overview.totalLikes} likes &bull; {overview.totalComments} com. &bull;{' '}
                {overview.totalShares} partages
              </span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Taux d&apos;engagement</span>
              <span className="kpi-value">{overview.overallEngagementRate.toFixed(2)}%</span>
              <span className="kpi-hint">
                <Link href="/performance">Voir analytique</Link>
              </span>
            </div>
          </div>

          <div className="grid-2" style={{ marginBottom: '1rem' }}>
            <div className="card">
              <div className="card-header">
                <h2 className="card-title">Repartition par reseau social</h2>
                <Link href="/performance" className="muted">
                  Details KPIs
                </Link>
              </div>
              {overview.platformBreakdown.length === 0 ? (
                <p className="muted">Aucune donnee sociale enregistree pour le moment.</p>
              ) : (
                <div className="table-wrap" style={{ border: 'none' }}>
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Plateforme</th>
                        <th>Posts (Publies)</th>
                        <th>Portee</th>
                        <th>Engagement</th>
                      </tr>
                    </thead>
                    <tbody>
                      {overview.platformBreakdown.map((p) => (
                        <tr key={p.platform}>
                          <td>
                            <StatusBadge value={p.platform} />
                          </td>
                          <td className="tabular">
                            {p.publicationsCount} ({p.publishedCount})
                          </td>
                          <td className="tabular">{p.totalReach.toLocaleString('fr-FR')}</td>
                          <td className="tabular">
                            <strong>{p.engagementRate.toFixed(2)}%</strong>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>

            <div className="card">
              <div className="card-header">
                <h2 className="card-title">Campagnes recentes</h2>
                <Link href="/campaigns" className="muted">
                  Toutes les campagnes
                </Link>
              </div>
              {recentCampaigns.length === 0 ? (
                <p className="muted">Aucune campagne trouvee.</p>
              ) : (
                <div className="table-wrap" style={{ border: 'none' }}>
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Nom</th>
                        <th>Canal</th>
                        <th>Statut</th>
                        <th>Budget</th>
                      </tr>
                    </thead>
                    <tbody>
                      {recentCampaigns.map((c) => (
                        <tr key={c.id}>
                          <td>
                            <Link href={`/campaigns/${c.id}`}>
                              <strong>{c.name}</strong>
                            </Link>
                          </td>
                          <td>{c.channel}</td>
                          <td>
                            <StatusBadge value={c.status} />
                          </td>
                          <td className="tabular">{Number(c.budget).toFixed(2)} DT</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2 className="card-title">Prochaines publications planifiees</h2>
              <Link href="/publications" className="muted">
                Ouvrir le calendrier
              </Link>
            </div>
            {upcomingPosts.length === 0 ? (
              <p className="muted">Aucune publication planifiee.</p>
            ) : (
              <div className="table-wrap" style={{ border: 'none' }}>
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Campagne</th>
                      <th>Contenu</th>
                      <th>Plateforme</th>
                      <th>Date planifiee</th>
                      <th>Statut</th>
                    </tr>
                  </thead>
                  <tbody>
                    {upcomingPosts.map((post) => (
                      <tr key={post.id}>
                        <td>
                          <Link href={`/campaigns/${post.campaignId}`}>{post.campaignName}</Link>
                        </td>
                        <td>{post.contentTitle}</td>
                        <td>
                          <StatusBadge value={post.platform} />{' '}
                          <span className="muted">{post.accountName}</span>
                        </td>
                        <td className="tabular">{post.scheduledDate}</td>
                        <td>
                          <StatusBadge value={post.status} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      ) : null}
    </AppShell>
  );
}
