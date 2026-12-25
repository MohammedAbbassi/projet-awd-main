'use client';

import React, { useCallback, useEffect, useState } from 'react';
import { AppShell } from '@/components/AppShell';
import { ConfirmDialog } from '@/components/ConfirmDialog';
import { StatusBadge } from '@/components/StatusBadge';
import { extractApiError } from '@/lib/api-error';
import { marketingApi } from '@/lib/marketing-api';
import { useToast } from '@/lib/toast-context';
import type {
  CampaignPerformanceResponse,
  CampaignResponse,
  MarketingPerformanceOverviewResponse,
  PerformanceMetricResponse,
  PublicationResponse,
} from '@/types/marketing';

export default function PerformancePage() {
  const toast = useToast();
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [overview, setOverview] = useState<MarketingPerformanceOverviewResponse | null>(null);
  const [campaigns, setCampaigns] = useState<CampaignResponse[]>([]);
  const [selectedCampaignPerf, setSelectedCampaignPerf] =
    useState<CampaignPerformanceResponse | null>(null);
  const [publications, setPublications] = useState<PublicationResponse[]>([]);
  const [selectedPubId, setSelectedPubId] = useState<number | null>(null);
  const [pubMetrics, setPubMetrics] = useState<PerformanceMetricResponse[]>([]);
  const [editingMetric, setEditingMetric] = useState<PerformanceMetricResponse | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<PerformanceMetricResponse | null>(null);

  const [reach, setReach] = useState('0');
  const [likes, setLikes] = useState('0');
  const [comments, setComments] = useState('0');
  const [shares, setShares] = useState('0');

  const selectCampaign = useCallback(
    async (idRaw: string) => {
      const id = Number(idRaw);
      if (!Number.isFinite(id) || id <= 0) {
        setSelectedCampaignPerf(null);
        return;
      }
      try {
        setSelectedCampaignPerf(await marketingApi.getCampaignPerformance(id));
      } catch (err) {
        const parsed = extractApiError(err);
        toast.error(parsed.title, parsed.message);
      }
    },
    [toast]
  );

  const selectPublication = useCallback(
    async (idRaw: string) => {
      const id = Number(idRaw);
      if (!Number.isFinite(id) || id <= 0) {
        setSelectedPubId(null);
        setPubMetrics([]);
        return;
      }
      setSelectedPubId(id);
      setEditingMetric(null);
      setReach('0');
      setLikes('0');
      setComments('0');
      setShares('0');
      try {
        setPubMetrics(await marketingApi.getMetricsByPublication(id));
      } catch (err) {
        const parsed = extractApiError(err);
        toast.error(parsed.title, parsed.message);
      }
    },
    [toast]
  );

  const loadOverview = useCallback(async () => {
    setLoading(true);
    try {
      const [ov, camps, pubs] = await Promise.all([
        marketingApi.getPerformanceOverview().catch(() => null),
        marketingApi.getCampaigns({ page: 0, size: 100 }).catch(() => null),
        marketingApi.getPublications({ page: 0, size: 100 }).catch(() => null),
      ]);
      setOverview(ov);
      const campList = camps?.content ?? [];
      const pubList = pubs?.content ?? [];
      setCampaigns(campList);
      setPublications(pubList);
      if (campList.length && !selectedCampaignPerf) {
        await selectCampaign(String(campList[0].id));
      }
      if (pubList.length && !selectedPubId) {
        await selectPublication(String(pubList[0].id));
      }
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    } finally {
      setLoading(false);
    }
  }, [selectCampaign, selectPublication, selectedCampaignPerf, selectedPubId, toast]);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void loadOverview();
    }, 0);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const previewEngagement = (() => {
    const r = Number(reach || 0);
    if (!Number.isFinite(r) || r <= 0) return 0;
    const total = Number(likes || 0) + Number(comments || 0) + Number(shares || 0);
    return Math.round(((total * 100) / r) * 100) / 100;
  })();

  const handleSaveMetric = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedPubId) return;
    setSaving(true);
    try {
      const payload = {
        reach: Number(reach || 0),
        likes: Number(likes || 0),
        comments: Number(comments || 0),
        shares: Number(shares || 0),
      };
      const saved = editingMetric
        ? await marketingApi.updateMetrics(editingMetric.id, payload)
        : await marketingApi.recordMetrics(selectedPubId, payload);
      toast.success(
        editingMetric ? 'Releve mis a jour' : 'Releve enregistre',
        `Engagement calcule : ${saved.engagementRate}%`
      );
      setEditingMetric(null);
      setReach('0');
      setLikes('0');
      setComments('0');
      setShares('0');
      await selectPublication(String(selectedPubId));
      await loadOverview();
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message, parsed.validationErrors);
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteMetric = async () => {
    if (!deleteTarget || !selectedPubId) return;
    setSaving(true);
    try {
      await marketingApi.deleteMetrics(deleteTarget.id);
      toast.success('Releve supprime', `#${deleteTarget.id}`);
      setDeleteTarget(null);
      await selectPublication(String(selectedPubId));
      await loadOverview();
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
      setDeleteTarget(null);
    } finally {
      setSaving(false);
    }
  };

  return (
    <AppShell>
      <div className="page-header">
        <div>
          <h1 className="page-title">Performances &amp; Metriques Sociales</h1>
          <p className="page-subtitle">
            Suivi des KPIs (reach, likes, comments, shares), calcul automatique du taux d&apos;engagement et analyse par campagne.
          </p>
        </div>
        <div className="page-actions">
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => void loadOverview()}
            disabled={loading}
          >
            Actualiser
          </button>
        </div>
      </div>

      {overview ? (
        <div className="kpi-grid">
          <div className="kpi-card">
            <span className="kpi-label">Reach total</span>
            <span className="kpi-value">{overview.totalReach.toLocaleString('fr-FR')}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Likes</span>
            <span className="kpi-value">{overview.totalLikes.toLocaleString('fr-FR')}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Commentaires</span>
            <span className="kpi-value">{overview.totalComments.toLocaleString('fr-FR')}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Partages</span>
            <span className="kpi-value">{overview.totalShares.toLocaleString('fr-FR')}</span>
          </div>
          <div className="kpi-card">
            <span className="kpi-label">Engagement global</span>
            <span className="kpi-value">{overview.overallEngagementRate.toFixed(2)}%</span>
          </div>
        </div>
      ) : null}

      <div className="grid-2" style={{ marginBottom: '1rem' }}>
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Performance par campagne</h2>
            <select
              style={{ width: 'auto', maxWidth: 240 }}
              onChange={(e) => void selectCampaign(e.target.value)}
            >
              {campaigns.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          {selectedCampaignPerf ? (
            <>
              <div style={{ display: 'flex', gap: '0.6rem', alignItems: 'center', marginBottom: '0.75rem' }}>
                <strong>{selectedCampaignPerf.campaignName}</strong>
                <StatusBadge value={selectedCampaignPerf.status} />
              </div>
              <div
                className="kpi-grid"
                style={{ gridTemplateColumns: 'repeat(3, minmax(0, 1fr))', marginBottom: '0.75rem' }}
              >
                <div className="kpi-card">
                  <span className="kpi-label">Publies / Planifies</span>
                  <span className="kpi-value" style={{ fontSize: '1.25rem' }}>
                    {selectedCampaignPerf.publishedCount} / {selectedCampaignPerf.scheduledCount}
                  </span>
                </div>
                <div className="kpi-card">
                  <span className="kpi-label">Portee</span>
                  <span className="kpi-value" style={{ fontSize: '1.25rem' }}>
                    {selectedCampaignPerf.totalReach.toLocaleString('fr-FR')}
                  </span>
                </div>
                <div className="kpi-card">
                  <span className="kpi-label">Engagement</span>
                  <span className="kpi-value" style={{ fontSize: '1.25rem' }}>
                    {selectedCampaignPerf.overallEngagementRate.toFixed(2)}%
                  </span>
                </div>
              </div>

              {selectedCampaignPerf.platformBreakdown.length > 0 ? (
                <div className="table-wrap" style={{ border: 'none' }}>
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Reseau</th>
                        <th>Posts</th>
                        <th>Portee</th>
                        <th>Engagement</th>
                      </tr>
                    </thead>
                    <tbody>
                      {selectedCampaignPerf.platformBreakdown.map((pb) => (
                        <tr key={pb.platform}>
                          <td>
                            <StatusBadge value={pb.platform} />
                          </td>
                          <td className="tabular">
                            {pb.publicationsCount} ({pb.publishedCount})
                          </td>
                          <td className="tabular">{pb.totalReach.toLocaleString('fr-FR')}</td>
                          <td className="tabular">{pb.engagementRate.toFixed(2)}%</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : null}
            </>
          ) : (
            <p className="muted">Selectionnez une campagne pour inspecter ses KPIs agreges.</p>
          )}
        </div>

        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Relever / Editer des metriques d&apos;une publication</h2>
          </div>

          <div className="field" style={{ marginBottom: '0.9rem' }}>
            <label htmlFor="pm-pub">Publication cible</label>
            <select
              id="pm-pub"
              value={selectedPubId ?? ''}
              onChange={(e) => void selectPublication(e.target.value)}
            >
              <option value="">Choisir une publication...</option>
              {publications.map((pub) => (
                <option key={pub.id} value={pub.id}>
                  #{pub.id} — {pub.contentTitle} ({pub.platform} / {pub.status})
                </option>
              ))}
            </select>
          </div>

          {selectedPubId ? (
            <form onSubmit={handleSaveMetric}>
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="pm-reach">Reach (Portee)</label>
                  <input
                    id="pm-reach"
                    type="number"
                    min="0"
                    value={reach}
                    onChange={(e) => setReach(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="pm-likes">Likes</label>
                  <input
                    id="pm-likes"
                    type="number"
                    min="0"
                    value={likes}
                    onChange={(e) => setLikes(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="pm-comments">Commentaires</label>
                  <input
                    id="pm-comments"
                    type="number"
                    min="0"
                    value={comments}
                    onChange={(e) => setComments(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="pm-shares">Partages</label>
                  <input
                    id="pm-shares"
                    type="number"
                    min="0"
                    value={shares}
                    onChange={(e) => setShares(e.target.value)}
                  />
                </div>
              </div>

              <div className="banner-info" style={{ marginTop: '0.8rem' }}>
                Apercu du taux d&apos;engagement : <strong>{previewEngagement.toFixed(2)}%</strong>{' '}
                <span className="muted">
                  ((likes + comments + shares) / reach &times; 100 ; 0% si reach = 0)
                </span>
              </div>

              <div style={{ marginTop: '0.85rem', display: 'flex', justifyContent: 'flex-end', gap: '0.5rem' }}>
                {editingMetric ? (
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={() => {
                      setEditingMetric(null);
                      setReach('0');
                      setLikes('0');
                      setComments('0');
                      setShares('0');
                    }}
                  >
                    Annuler edition
                  </button>
                ) : null}
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {editingMetric ? 'Mettre a jour le releve' : 'Enregistrer le releve'}
                </button>
              </div>
            </form>
          ) : null}
        </div>
      </div>

      {selectedPubId ? (
        <div className="card">
          <div className="card-header">
            <h2 className="card-title">Historique des releves (Publication #{selectedPubId})</h2>
          </div>
          {pubMetrics.length === 0 ? (
            <p className="muted">Aucun releve enregistre pour cette publication.</p>
          ) : (
            <div className="table-wrap" style={{ border: 'none' }}>
              <table className="data-table">
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Source</th>
                    <th>Reach</th>
                    <th>Likes</th>
                    <th>Commentaires</th>
                    <th>Partages</th>
                    <th>Engagement</th>
                    <th>Enregistre le</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {pubMetrics.map((m) => (
                    <tr key={m.id}>
                      <td className="tabular">{m.id}</td>
                      <td>
                        <StatusBadge value={m.dataSource} />
                      </td>
                      <td className="tabular">{m.reach.toLocaleString('fr-FR')}</td>
                      <td className="tabular">{m.likes.toLocaleString('fr-FR')}</td>
                      <td className="tabular">{m.comments.toLocaleString('fr-FR')}</td>
                      <td className="tabular">{m.shares.toLocaleString('fr-FR')}</td>
                      <td className="tabular">
                        <strong>{m.engagementRate.toFixed(2)}%</strong>
                      </td>
                      <td className="tabular muted">{m.recordedAt}</td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => {
                              setEditingMetric(m);
                              setReach(String(m.reach));
                              setLikes(String(m.likes));
                              setComments(String(m.comments));
                              setShares(String(m.shares));
                            }}
                          >
                            Editer
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => setDeleteTarget(m)}
                          >
                            Supprimer
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      ) : null}

      <ConfirmDialog
        open={deleteTarget !== null}
        title="Supprimer le releve KPI"
        message={`Confirmer la suppression du releve #${deleteTarget?.id ?? ''} ?`}
        confirmLabel="Supprimer"
        busy={saving}
        onConfirm={() => void handleDeleteMetric()}
        onCancel={() => setDeleteTarget(null)}
      />
    </AppShell>
  );
}
