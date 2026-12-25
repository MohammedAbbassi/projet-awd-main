'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { useParams } from 'next/navigation';
import { AppShell } from '@/components/AppShell';
import { StatusBadge } from '@/components/StatusBadge';
import { extractApiError, normalizeLocalDateTimeInput } from '@/lib/api-error';
import { marketingApi } from '@/lib/marketing-api';
import { useToast } from '@/lib/toast-context';
import {
  CAMPAIGN_STATUSES,
  CONTENT_TYPES,
  SOCIAL_PLATFORMS,
  type CampaignPerformanceResponse,
  type CampaignResponse,
  type CampaignStatus,
  type ContentResponse,
  type ContentType,
  type PublicationResponse,
  type SocialAccountResponse,
  type SocialPlatform,
} from '@/types/marketing';

export default function CampaignDetailPage() {
  const params = useParams<{ id: string }>();
  const toast = useToast();
  const campaignId = Number(params.id);

  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [campaign, setCampaign] = useState<CampaignResponse | null>(null);
  const [performance, setPerformance] = useState<CampaignPerformanceResponse | null>(null);
  const [contents, setContents] = useState<ContentResponse[]>([]);
  const [posts, setPosts] = useState<PublicationResponse[]>([]);
  const [accounts, setAccounts] = useState<SocialAccountResponse[]>([]);

  const [ctTitle, setCtTitle] = useState('');
  const [ctType, setCtType] = useState<ContentType>('POST');
  const [ctUrl, setCtUrl] = useState('');
  const [ctDesc, setCtDesc] = useState('');

  const [postMode, setPostMode] = useState<'uml' | 'quick'>('uml');
  const [pContentId, setPContentId] = useState('');
  const [pAccountId, setPAccountId] = useState('');
  const [pDate, setPDate] = useState('');
  const [pCaption, setPCaption] = useState('');
  const [pPlatform, setPPlatform] = useState<SocialPlatform>('INSTAGRAM');
  const [pTitle, setPTitle] = useState('');
  const [pText, setPText] = useState('');

  const loadAll = useCallback(async () => {
    if (!Number.isFinite(campaignId) || campaignId <= 0) {
      setLoading(false);
      return;
    }
    setLoading(true);
    try {
      const [camp, perf, cts, psts, accs] = await Promise.all([
        marketingApi.getCampaignById(campaignId),
        marketingApi.getCampaignPerformance(campaignId).catch(() => null),
        marketingApi.getCampaignContents(campaignId).catch(() => []),
        marketingApi.getCampaignPosts(campaignId).catch(() => []),
        marketingApi.getSocialAccounts({ connected: true }).catch(() => []),
      ]);
      setCampaign(camp);
      setPerformance(perf);
      setContents(cts);
      setPosts(psts);
      setAccounts(accs);
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    } finally {
      setLoading(false);
    }
  }, [campaignId, toast]);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void loadAll();
    }, 0);
    return () => window.clearTimeout(timer);
  }, [loadAll]);

  const handleStatusChange = async (nextStatus: CampaignStatus) => {
    if (!campaign || nextStatus === campaign.status) return;
    try {
      const updated = await marketingApi.updateCampaignStatus(campaign.id, nextStatus);
      setCampaign(updated);
      toast.success('Statut mis a jour', updated.status);
      await loadAll();
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    }
  };

  const handleAddContent = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!campaign || !ctTitle.trim()) return;
    setBusy(true);
    try {
      const created = await marketingApi.createContent(campaign.id, {
        title: ctTitle.trim(),
        contentType: ctType,
        mediaUrl: ctUrl.trim() || null,
        description: ctDesc.trim() || null,
      });
      toast.success('Contenu ajoute', created.title);
      setCtTitle('');
      setCtUrl('');
      setCtDesc('');
      await loadAll();
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message, parsed.validationErrors);
    } finally {
      setBusy(false);
    }
  };

  const handleSchedulePost = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!campaign) return;
    const dt = normalizeLocalDateTimeInput(pDate);
    if (!dt) {
      toast.error('Date requise', 'Selectionnez une date de planification.');
      return;
    }

    const payload =
      postMode === 'uml'
        ? {
            contentId: pContentId ? Number(pContentId) : null,
            socialAccountId: pAccountId ? Number(pAccountId) : null,
            scheduledDate: dt,
            caption: pCaption.trim() || null,
          }
        : {
            platform: pPlatform,
            title: pTitle.trim() || null,
            content: pText.trim() || null,
            contentType: 'POST' as ContentType,
            publishAt: dt,
            caption: pCaption.trim() || null,
          };

    setBusy(true);
    try {
      const pub = await marketingApi.scheduleUnderCampaign(campaign.id, payload);
      toast.success('Publication planifiee', `${pub.platform} — ${pub.scheduledDate}`);
      setPTitle('');
      setPText('');
      setPCaption('');
      await loadAll();
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message, parsed.validationErrors);
    } finally {
      setBusy(false);
    }
  };

  const handlePublishNow = async (post: PublicationResponse) => {
    setBusy(true);
    try {
      const res = await marketingApi.publishPublication(post.id);
      if (res.status === 'PUBLISHED') {
        toast.success('Publication diffusee', `ID externe: ${res.externalPostId ?? 'local'}`);
      } else {
        toast.warning(`Statut: ${res.status}`, res.failureReason ?? 'Verifier le connecteur social');
      }
      await loadAll();
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <AppShell>
      <div className="page-header">
        <div>
          <Link href="/campaigns" className="muted">
            &larr; Retour aux campagnes
          </Link>
          {campaign ? (
            <>
              <h1 className="page-title">{campaign.name}</h1>
              <p className="page-subtitle">
                Canal {campaign.channel} &bull; Proprietaire : {campaign.ownerEmail} &bull;
                Budget : {Number(campaign.budget).toFixed(2)} DT
              </p>
            </>
          ) : null}
        </div>
        {campaign ? (
          <div className="page-actions">
            <StatusBadge value={campaign.status} />
            <select
              style={{ width: 'auto' }}
              value={campaign.status}
              disabled={campaign.status === 'COMPLETED' || campaign.status === 'CANCELLED'}
              onChange={(e) => void handleStatusChange(e.target.value as CampaignStatus)}
            >
              {CAMPAIGN_STATUSES.map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>
          </div>
        ) : null}
      </div>

      {loading ? (
        <div className="card">Chargement de la campagne...</div>
      ) : !campaign ? (
        <div className="banner-error">Campagne introuvable ou inaccessible.</div>
      ) : (
        <>
          {performance ? (
            <div className="kpi-grid">
              <div className="kpi-card">
                <span className="kpi-label">Publications totales</span>
                <span className="kpi-value">{performance.totalPublications}</span>
                <span className="kpi-hint">
                  {performance.publishedCount} publiees &bull; {performance.scheduledCount}{' '}
                  planifiees
                </span>
              </div>
              <div className="kpi-card">
                <span className="kpi-label">Echecs / Annulees</span>
                <span className="kpi-value">
                  {performance.failedCount + performance.cancelledCount}
                </span>
                <span className="kpi-hint">
                  {performance.failedCount} echec(s) &bull; {performance.cancelledCount} annulee(s)
                </span>
              </div>
              <div className="kpi-card">
                <span className="kpi-label">Portee totale</span>
                <span className="kpi-value">{performance.totalReach.toLocaleString('fr-FR')}</span>
                <span className="kpi-hint">
                  {performance.totalLikes} likes &bull; {performance.totalShares} partages
                </span>
              </div>
              <div className="kpi-card">
                <span className="kpi-label">Engagement global</span>
                <span className="kpi-value">{performance.overallEngagementRate.toFixed(2)}%</span>
                <span className="kpi-hint">{performance.totalComments} commentaire(s)</span>
              </div>
            </div>
          ) : null}

          <div className="grid-2" style={{ marginBottom: '1rem' }}>
            <div className="card">
              <div className="card-header">
                <h2 className="card-title">Ajouter un contenu a cette campagne</h2>
              </div>
              <form onSubmit={handleAddContent}>
                <div className="form-grid">
                  <div className="field">
                    <label htmlFor="cd-title">Titre *</label>
                    <input
                      id="cd-title"
                      type="text"
                      value={ctTitle}
                      onChange={(e) => setCtTitle(e.target.value)}
                      required
                    />
                  </div>
                  <div className="field">
                    <label htmlFor="cd-type">Type</label>
                    <select
                      id="cd-type"
                      value={ctType}
                      onChange={(e) => setCtType(e.target.value as ContentType)}
                    >
                      {CONTENT_TYPES.map((t) => (
                        <option key={t} value={t}>
                          {t}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="field span-2">
                    <label htmlFor="cd-url">URL Media (http/https)</label>
                    <input
                      id="cd-url"
                      type="url"
                      value={ctUrl}
                      onChange={(e) => setCtUrl(e.target.value)}
                      placeholder="https://cdn.example.com/image.jpg"
                    />
                  </div>
                  <div className="field span-2">
                    <label htmlFor="cd-desc">Description</label>
                    <textarea
                      id="cd-desc"
                      rows={2}
                      value={ctDesc}
                      onChange={(e) => setCtDesc(e.target.value)}
                    />
                  </div>
                </div>
                <div style={{ marginTop: '0.75rem', display: 'flex', justifyContent: 'flex-end' }}>
                  <button type="submit" className="btn btn-primary" disabled={busy}>
                    Ajouter le contenu
                  </button>
                </div>
              </form>
            </div>

            <div className="card">
              <div className="card-header">
                <h2 className="card-title">Planifier une publication</h2>
                <div className="row-actions">
                  <button
                    type="button"
                    className={`btn btn-sm ${postMode === 'uml' ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setPostMode('uml')}
                  >
                    Contenu &amp; compte existants
                  </button>
                  <button
                    type="button"
                    className={`btn btn-sm ${postMode === 'quick' ? 'btn-primary' : 'btn-secondary'}`}
                    onClick={() => setPostMode('quick')}
                  >
                    Creation rapide
                  </button>
                </div>
              </div>

              <form onSubmit={handleSchedulePost}>
                <div className="form-grid">
                  {postMode === 'uml' ? (
                    <>
                      <div className="field">
                        <label htmlFor="pd-content">Contenu *</label>
                        <select
                          id="pd-content"
                          value={pContentId}
                          onChange={(e) => setPContentId(e.target.value)}
                        >
                          <option value="">Selectionner un contenu...</option>
                          {contents.map((item) => (
                            <option key={item.id} value={item.id}>
                              {item.title} ({item.contentType})
                            </option>
                          ))}
                        </select>
                      </div>
                      <div className="field">
                        <label htmlFor="pd-account">Compte social connecte *</label>
                        <select
                          id="pd-account"
                          value={pAccountId}
                          onChange={(e) => setPAccountId(e.target.value)}
                        >
                          <option value="">Selectionner un compte...</option>
                          {accounts.map((acc) => (
                            <option key={acc.id} value={acc.id}>
                              {acc.platform} — {acc.accountName}
                            </option>
                          ))}
                        </select>
                      </div>
                    </>
                  ) : (
                    <>
                      <div className="field">
                        <label htmlFor="pq-platform">Plateforme *</label>
                        <select
                          id="pq-platform"
                          value={pPlatform}
                          onChange={(e) => setPPlatform(e.target.value as SocialPlatform)}
                        >
                          {SOCIAL_PLATFORMS.map((p) => (
                            <option key={p} value={p}>
                              {p}
                            </option>
                          ))}
                        </select>
                      </div>
                      <div className="field">
                        <label htmlFor="pq-title">Titre (optionnel)</label>
                        <input
                          id="pq-title"
                          type="text"
                          value={pTitle}
                          onChange={(e) => setPTitle(e.target.value)}
                        />
                      </div>
                      <div className="field span-2">
                        <label htmlFor="pq-content">Texte du post *</label>
                        <textarea
                          id="pq-content"
                          rows={2}
                          value={pText}
                          onChange={(e) => setPText(e.target.value)}
                        />
                      </div>
                    </>
                  )}

                  <div className="field">
                    <label htmlFor="pd-date">Date de planification *</label>
                    <input
                      id="pd-date"
                      type="datetime-local"
                      value={pDate}
                      onChange={(e) => setPDate(e.target.value)}
                      required
                    />
                  </div>
                  <div className="field">
                    <label htmlFor="pd-caption">Legende (caption)</label>
                    <input
                      id="pd-caption"
                      type="text"
                      value={pCaption}
                      onChange={(e) => setPCaption(e.target.value)}
                    />
                  </div>
                </div>
                <div style={{ marginTop: '0.75rem', display: 'flex', justifyContent: 'flex-end' }}>
                  <button type="submit" className="btn btn-primary" disabled={busy}>
                    Planifier
                  </button>
                </div>
              </form>
            </div>
          </div>

          <div className="card" style={{ marginBottom: '1rem' }}>
            <div className="card-header">
              <h2 className="card-title">Contenus de la campagne ({contents.length})</h2>
            </div>
            {contents.length === 0 ? (
              <p className="muted">Aucun contenu pour cette campagne.</p>
            ) : (
              <div className="table-wrap" style={{ border: 'none' }}>
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Titre</th>
                      <th>Type</th>
                      <th>Description</th>
                      <th>Media</th>
                    </tr>
                  </thead>
                  <tbody>
                    {contents.map((ct) => (
                      <tr key={ct.id}>
                        <td>
                          <strong>{ct.title}</strong>
                        </td>
                        <td>
                          <StatusBadge value={ct.contentType} />
                        </td>
                        <td className="muted">{ct.description || '-'}</td>
                        <td>
                          {ct.mediaUrl ? (
                            <a href={ct.mediaUrl} target="_blank" rel="noopener noreferrer">
                              Lien media
                            </a>
                          ) : (
                            <span className="muted">-</span>
                          )}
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
              <h2 className="card-title">Publications associees ({posts.length})</h2>
            </div>
            {posts.length === 0 ? (
              <p className="muted">Aucune publication planifiee pour cette campagne.</p>
            ) : (
              <div className="table-wrap" style={{ border: 'none' }}>
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Contenu</th>
                      <th>Reseau</th>
                      <th>Planifiee</th>
                      <th>Statut</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {posts.map((post) => (
                      <tr key={post.id}>
                        <td>
                          <strong>{post.contentTitle}</strong>
                          {post.failureReason ? (
                            <div className="field-error">{post.failureReason}</div>
                          ) : null}
                        </td>
                        <td>
                          <StatusBadge value={post.platform} />{' '}
                          <span className="muted">{post.accountName}</span>
                        </td>
                        <td className="tabular">{post.scheduledDate}</td>
                        <td>
                          <StatusBadge value={post.status} />
                        </td>
                        <td>
                          <div className="row-actions">
                            {post.status === 'SCHEDULED' ||
                            post.status === 'FAILED' ||
                            post.status === 'DRAFT' ? (
                              <button
                                type="button"
                                className="btn btn-success btn-sm"
                                onClick={() => void handlePublishNow(post)}
                                disabled={busy}
                              >
                                Publier
                              </button>
                            ) : null}
                            <Link className="btn btn-secondary btn-sm" href="/publications">
                              Gerer
                            </Link>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </AppShell>
  );
}
