'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { AppShell } from '@/components/AppShell';
import { ConfirmDialog } from '@/components/ConfirmDialog';
import { StatusBadge } from '@/components/StatusBadge';
import {
  extractApiError,
  normalizeLocalDateTimeInput,
  toDateTimeLocalValue,
} from '@/lib/api-error';
import { marketingApi } from '@/lib/marketing-api';
import { useToast } from '@/lib/toast-context';
import {
  CONTENT_TYPES,
  PUBLICATION_STATUSES,
  SOCIAL_PLATFORMS,
  type CampaignResponse,
  type ContentResponse,
  type ContentType,
  type PageResponse,
  type PublicationResponse,
  type PublicationStatus,
  type SocialAccountResponse,
  type SocialPlatform,
} from '@/types/marketing';

export default function PublicationsPage() {
  const toast = useToast();
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [pageData, setPageData] = useState<PageResponse<PublicationResponse> | null>(null);
  const [campaigns, setCampaigns] = useState<CampaignResponse[]>([]);
  const [contents, setContents] = useState<ContentResponse[]>([]);
  const [accounts, setAccounts] = useState<SocialAccountResponse[]>([]);
  const [page, setPage] = useState(0);

  const [campaignFilter, setCampaignFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState<PublicationStatus | ''>('');
  const [platformFilter, setPlatformFilter] = useState<SocialPlatform | ''>('');
  const [fromFilter, setFromFilter] = useState('');
  const [toFilter, setToFilter] = useState('');

  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [scheduleMode, setScheduleMode] = useState<'uml' | 'quick'>('uml');
  const [sCampId, setSCampId] = useState('');
  const [sContentId, setSContentId] = useState('');
  const [sAccountId, setSAccountId] = useState('');
  const [sDate, setSDate] = useState('');
  const [sCaption, setSCaption] = useState('');
  const [sPlatform, setSPlatform] = useState<SocialPlatform>('INSTAGRAM');
  const [sType, setSType] = useState<ContentType>('POST');
  const [sTitle, setSTitle] = useState('');
  const [sAccountName, setSAccountName] = useState('');
  const [sText, setSText] = useState('');
  const [sMediaUrl, setSMediaUrl] = useState('');

  const [rescheduleTarget, setRescheduleTarget] = useState<PublicationResponse | null>(null);
  const [rDate, setRDate] = useState('');
  const [rAccountId, setRAccountId] = useState('');
  const [rCaption, setRCaption] = useState('');

  const [metricsTarget, setMetricsTarget] = useState<PublicationResponse | null>(null);
  const [mReach, setMReach] = useState('0');
  const [mLikes, setMLikes] = useState('0');
  const [mComments, setMComments] = useState('0');
  const [mShares, setMShares] = useState('0');

  const [deleteTarget, setDeleteTarget] = useState<PublicationResponse | null>(null);

  const loadLookups = useCallback(async () => {
    const [cRes, ctRes, aRes] = await Promise.all([
      marketingApi.getCampaigns({ page: 0, size: 100, sortBy: 'name', direction: 'asc' }).catch(() => null),
      marketingApi.getContents({ page: 0, size: 100, sortBy: 'createdAt', direction: 'desc' }).catch(() => null),
      marketingApi.getSocialAccounts({}).catch(() => []),
    ]);
    if (cRes) setCampaigns(cRes.content);
    if (ctRes) setContents(ctRes.content);
    setAccounts(aRes);
  }, []);

  const loadPublications = useCallback(
    async (targetPage = page) => {
      setLoading(true);
      try {
        const cid = campaignFilter ? Number(campaignFilter) : null;
        const res = await marketingApi.getPublications({
          campaignId: cid && Number.isFinite(cid) ? cid : null,
          status: statusFilter,
          platform: platformFilter,
          from: fromFilter,
          to: toFilter,
          sortBy: 'scheduledDate',
          direction: 'asc',
          page: targetPage,
          size: 10,
        });
        setPageData(res);
      } catch (err) {
        const parsed = extractApiError(err);
        toast.error(parsed.title, parsed.message);
      } finally {
        setLoading(false);
      }
    },
    [campaignFilter, fromFilter, page, platformFilter, statusFilter, toFilter, toast]
  );

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void loadLookups();
      void loadPublications(0);
    }, 0);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const openScheduleModal = () => {
    setSCampId(campaigns[0] ? String(campaigns[0].id) : '');
    setSContentId('');
    setSAccountId('');
    setSDate('');
    setSCaption('');
    setSPlatform('INSTAGRAM');
    setSType('POST');
    setSTitle('');
    setSAccountName('');
    setSText('');
    setSMediaUrl('');
    setScheduleOpen(true);
  };

  const filteredContents = sCampId
    ? contents.filter((c) => c.campaignId === Number(sCampId))
    : contents;

  const handleScheduleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const dt = normalizeLocalDateTimeInput(sDate);
    if (!sCampId || !dt) {
      toast.error('Champs requis', 'Selectionnez une campagne et une date de planification.');
      return;
    }

    const payload =
      scheduleMode === 'uml'
        ? {
            campaignId: Number(sCampId),
            contentId: sContentId ? Number(sContentId) : null,
            socialAccountId: sAccountId ? Number(sAccountId) : null,
            scheduledDate: dt,
            caption: sCaption.trim() || null,
          }
        : {
            campaignId: Number(sCampId),
            title: sTitle.trim() || null,
            content: sText.trim() || null,
            mediaUrl: sMediaUrl.trim() || null,
            contentType: sType,
            platform: sPlatform,
            accountName: sAccountName.trim() || null,
            publishAt: dt,
            caption: sCaption.trim() || null,
          };

    setBusy(true);
    try {
      const pub = await marketingApi.schedulePublication(payload);
      toast.success('Publication planifiee', `${pub.platform} (${pub.status})`);
      setScheduleOpen(false);
      await loadLookups();
      await loadPublications(page);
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
      const updated = await marketingApi.publishPublication(post.id);
      if (updated.status === 'PUBLISHED') {
        toast.success('Publication diffusee', `ID: ${updated.externalPostId ?? 'ok'}`);
      } else {
        toast.warning(`Statut ${updated.status}`, updated.failureReason ?? 'Echec connecteur social');
      }
      await loadPublications(page);
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    } finally {
      setBusy(false);
    }
  };

  const handleCancelPost = async (post: PublicationResponse) => {
    setBusy(true);
    try {
      await marketingApi.cancelPublication(post.id);
      toast.info('Publication annulee', post.contentTitle);
      await loadPublications(page);
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    } finally {
      setBusy(false);
    }
  };

  const handleRescheduleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!rescheduleTarget) return;
    setBusy(true);
    try {
      const updated = await marketingApi.updatePublication(rescheduleTarget.id, {
        scheduledDate: normalizeLocalDateTimeInput(rDate),
        socialAccountId: rAccountId ? Number(rAccountId) : null,
        caption: rCaption.trim() || null,
      });
      toast.success('Publication replanifiee', updated.scheduledDate);
      setRescheduleTarget(null);
      await loadPublications(page);
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    } finally {
      setBusy(false);
    }
  };

  const handleMetricsSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!metricsTarget) return;
    setBusy(true);
    try {
      const saved = await marketingApi.recordMetrics(metricsTarget.id, {
        reach: Number(mReach || 0),
        likes: Number(mLikes || 0),
        comments: Number(mComments || 0),
        shares: Number(mShares || 0),
      });
      toast.success('Metriques enregistrees', `Engagement: ${saved.engagementRate}%`);
      setMetricsTarget(null);
      await loadPublications(page);
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message, parsed.validationErrors);
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setBusy(true);
    try {
      await marketingApi.deletePublication(deleteTarget.id);
      toast.success('Publication supprimee', `#${deleteTarget.id}`);
      setDeleteTarget(null);
      await loadPublications(page);
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
      setDeleteTarget(null);
    } finally {
      setBusy(false);
    }
  };

  const canMutate = (st: PublicationStatus) =>
    st !== 'PUBLISHED' && st !== 'PUBLISHING' && st !== 'CANCELLED';

  return (
    <AppShell>
      <div className="page-header">
        <div>
          <h1 className="page-title">Calendrier Editorial &amp; Publications</h1>
          <p className="page-subtitle">
            Planification, verrouillage atomique PUBLISHING anti-doublons, diffusion immediate et suivi des echecs.
          </p>
        </div>
        <div className="page-actions">
          <button type="button" className="btn btn-primary" onClick={openScheduleModal}>
            + Planifier une publication
          </button>
        </div>
      </div>

      <form
        className="toolbar"
        onSubmit={(e) => {
          e.preventDefault();
          setPage(0);
          void loadPublications(0);
        }}
      >
        <div className="field">
          <label htmlFor="pf-camp">Campagne</label>
          <select
            id="pf-camp"
            value={campaignFilter}
            onChange={(e) => setCampaignFilter(e.target.value)}
          >
            <option value="">Toutes</option>
            {campaigns.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="pf-status">Statut</label>
          <select
            id="pf-status"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as PublicationStatus | '')}
          >
            <option value="">Tous</option>
            {PUBLICATION_STATUSES.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="pf-plat">Plateforme</label>
          <select
            id="pf-plat"
            value={platformFilter}
            onChange={(e) => setPlatformFilter(e.target.value as SocialPlatform | '')}
          >
            <option value="">Toutes</option>
            {SOCIAL_PLATFORMS.map((p) => (
              <option key={p} value={p}>
                {p}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="pf-from">Du</label>
          <input
            id="pf-from"
            type="datetime-local"
            value={fromFilter}
            onChange={(e) => setFromFilter(e.target.value)}
          />
        </div>
        <div className="field">
          <label htmlFor="pf-to">Au</label>
          <input
            id="pf-to"
            type="datetime-local"
            value={toFilter}
            onChange={(e) => setToFilter(e.target.value)}
          />
        </div>
        <button type="submit" className="btn btn-primary">
          Filtrer
        </button>
      </form>

      {loading ? (
        <div className="card">Chargement du calendrier...</div>
      ) : pageData && pageData.content.length === 0 ? (
        <div className="empty-state">Aucune publication planifiee pour cette selection.</div>
      ) : pageData ? (
        <>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Contenu &amp; Campagne</th>
                  <th>Reseau social</th>
                  <th>Planification</th>
                  <th>Statut &amp; Tentatives</th>
                  <th>Derniers KPIs</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {pageData.content.map((post) => (
                  <tr key={post.id}>
                    <td className="tabular">{post.id}</td>
                    <td>
                      <strong>{post.contentTitle}</strong>
                      <div className="muted">
                        Campagne:{' '}
                        <Link href={`/campaigns/${post.campaignId}`}>{post.campaignName}</Link>
                      </div>
                      {post.caption ? <div className="muted">{post.caption}</div> : null}
                      {post.failureReason ? (
                        <div className="field-error">{post.failureReason}</div>
                      ) : null}
                    </td>
                    <td>
                      <StatusBadge value={post.platform} />
                      <div className="muted">{post.accountName}</div>
                    </td>
                    <td className="tabular">
                      <div>{post.scheduledDate}</div>
                      {post.publishedAt ? (
                        <div className="muted">Publie: {post.publishedAt}</div>
                      ) : null}
                    </td>
                    <td>
                      <StatusBadge value={post.status} />
                      <div className="muted tabular">{post.attemptCount} essai(s)</div>
                    </td>
                    <td className="tabular">
                      {post.latestMetrics ? (
                        <>
                          <div>{post.latestMetrics.reach.toLocaleString('fr-FR')} portee</div>
                          <div className="muted">
                            {post.latestMetrics.engagementRate.toFixed(2)}% eng.
                          </div>
                        </>
                      ) : (
                        <span className="muted">-</span>
                      )}
                    </td>
                    <td>
                      <div className="row-actions">
                        {post.status === 'DRAFT' ||
                        post.status === 'SCHEDULED' ||
                        post.status === 'FAILED' ? (
                          <button
                            type="button"
                            className="btn btn-success btn-sm"
                            onClick={() => void handlePublishNow(post)}
                            disabled={busy}
                          >
                            Publier
                          </button>
                        ) : null}
                        {canMutate(post.status) ? (
                          <>
                            <button
                              type="button"
                              className="btn btn-secondary btn-sm"
                              onClick={() => {
                                setRescheduleTarget(post);
                                setRDate(toDateTimeLocalValue(post.scheduledDate));
                                setRAccountId(String(post.socialAccountId));
                                setRCaption(post.caption ?? '');
                              }}
                            >
                              Modifier
                            </button>
                            <button
                              type="button"
                              className="btn btn-warning btn-sm"
                              onClick={() => void handleCancelPost(post)}
                              disabled={busy}
                            >
                              Annuler
                            </button>
                          </>
                        ) : null}
                        {post.status !== 'CANCELLED' ? (
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() => {
                              setMetricsTarget(post);
                              setMReach(String(post.latestMetrics?.reach ?? 0));
                              setMLikes(String(post.latestMetrics?.likes ?? 0));
                              setMComments(String(post.latestMetrics?.comments ?? 0));
                              setMShares(String(post.latestMetrics?.shares ?? 0));
                            }}
                          >
                            + KPI
                          </button>
                        ) : null}
                        {post.status !== 'PUBLISHING' ? (
                          <button
                            type="button"
                            className="btn btn-danger btn-sm"
                            onClick={() => setDeleteTarget(post)}
                          >
                            Supprimer
                          </button>
                        ) : null}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div className="pagination-bar">
            <span>
              Page {pageData.page + 1} / {pageData.totalPages || 1} ({pageData.totalElements}{' '}
              publication(s))
            </span>
            <div className="row-actions">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={pageData.first}
                onClick={() => {
                  const next = pageData.page - 1;
                  setPage(next);
                  void loadPublications(next);
                }}
              >
                Precedent
              </button>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={pageData.last || pageData.empty}
                onClick={() => {
                  const next = pageData.page + 1;
                  setPage(next);
                  void loadPublications(next);
                }}
              >
                Suivant
              </button>
            </div>
          </div>
        </>
      ) : null}

      {scheduleOpen ? (
        <div className="modal-backdrop" onClick={() => setScheduleOpen(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h2>Planifier une publication</h2>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setScheduleOpen(false)}
              >
                &times;
              </button>
            </div>
            <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '1rem' }}>
              <button
                type="button"
                className={`btn btn-sm ${scheduleMode === 'uml' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setScheduleMode('uml')}
              >
                References UML (contenu + compte)
              </button>
              <button
                type="button"
                className={`btn btn-sm ${scheduleMode === 'quick' ? 'btn-primary' : 'btn-secondary'}`}
                onClick={() => setScheduleMode('quick')}
              >
                Creation rapide (texte + plateforme)
              </button>
            </div>

            <form onSubmit={handleScheduleSubmit}>
              <div className="form-grid">
                <div className="field span-2">
                  <label htmlFor="sp-camp">Campagne *</label>
                  <select
                    id="sp-camp"
                    value={sCampId}
                    onChange={(e) => setSCampId(e.target.value)}
                    required
                  >
                    {campaigns.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name} ({c.status})
                      </option>
                    ))}
                  </select>
                </div>

                {scheduleMode === 'uml' ? (
                  <>
                    <div className="field">
                      <label htmlFor="sp-content">Contenu existant *</label>
                      <select
                        id="sp-content"
                        value={sContentId}
                        onChange={(e) => setSContentId(e.target.value)}
                      >
                        <option value="">Choisir un contenu...</option>
                        {filteredContents.map((ct) => (
                          <option key={ct.id} value={ct.id}>
                            {ct.title} ({ct.contentType})
                          </option>
                        ))}
                      </select>
                    </div>
                    <div className="field">
                      <label htmlFor="sp-acc">Compte social connecte *</label>
                      <select
                        id="sp-acc"
                        value={sAccountId}
                        onChange={(e) => setSAccountId(e.target.value)}
                      >
                        <option value="">Choisir un compte...</option>
                        {accounts.map((acc) => (
                          <option key={acc.id} value={acc.id} disabled={!acc.connected}>
                            {acc.platform} — {acc.accountName}{' '}
                            {acc.connected ? '' : '(deconnecte)'}
                          </option>
                        ))}
                      </select>
                    </div>
                  </>
                ) : (
                  <>
                    <div className="field">
                      <label htmlFor="sp-plat">Plateforme *</label>
                      <select
                        id="sp-plat"
                        value={sPlatform}
                        onChange={(e) => setSPlatform(e.target.value as SocialPlatform)}
                      >
                        {SOCIAL_PLATFORMS.map((p) => (
                          <option key={p} value={p}>
                            {p}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div className="field">
                      <label htmlFor="sp-type">Type de contenu</label>
                      <select
                        id="sp-type"
                        value={sType}
                        onChange={(e) => setSType(e.target.value as ContentType)}
                      >
                        {CONTENT_TYPES.map((t) => (
                          <option key={t} value={t}>
                            {t}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div className="field">
                      <label htmlFor="sp-title">Titre</label>
                      <input
                        id="sp-title"
                        type="text"
                        value={sTitle}
                        onChange={(e) => setSTitle(e.target.value)}
                      />
                    </div>
                    <div className="field">
                      <label htmlFor="sp-accname">Nom compte cible (optionnel)</label>
                      <input
                        id="sp-accname"
                        type="text"
                        value={sAccountName}
                        onChange={(e) => setSAccountName(e.target.value)}
                      />
                    </div>
                    <div className="field span-2">
                      <label htmlFor="sp-text">Contenu du post *</label>
                      <textarea
                        id="sp-text"
                        rows={2}
                        value={sText}
                        onChange={(e) => setSText(e.target.value)}
                      />
                    </div>
                    <div className="field span-2">
                      <label htmlFor="sp-media">URL Media (http/https)</label>
                      <input
                        id="sp-media"
                        type="url"
                        value={sMediaUrl}
                        onChange={(e) => setSMediaUrl(e.target.value)}
                      />
                    </div>
                  </>
                )}

                <div className="field">
                  <label htmlFor="sp-date">Date planifiee *</label>
                  <input
                    id="sp-date"
                    type="datetime-local"
                    value={sDate}
                    onChange={(e) => setSDate(e.target.value)}
                    required
                  />
                </div>
                <div className="field">
                  <label htmlFor="sp-cap">Legende</label>
                  <input
                    id="sp-cap"
                    type="text"
                    value={sCaption}
                    onChange={(e) => setSCaption(e.target.value)}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setScheduleOpen(false)}
                >
                  Annuler
                </button>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  Planifier
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}

      {rescheduleTarget ? (
        <div className="modal-backdrop" onClick={() => setRescheduleTarget(null)}>
          <div
            className="modal-panel"
            style={{ width: 'min(500px, 100%)' }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="modal-header">
              <h2>Modifier la publication #{rescheduleTarget.id}</h2>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setRescheduleTarget(null)}
              >
                &times;
              </button>
            </div>
            <form onSubmit={handleRescheduleSubmit}>
              <div className="form-grid">
                <div className="field span-2">
                  <label htmlFor="r-date">Nouvelle date *</label>
                  <input
                    id="r-date"
                    type="datetime-local"
                    value={rDate}
                    onChange={(e) => setRDate(e.target.value)}
                    required
                  />
                </div>
                <div className="field span-2">
                  <label htmlFor="r-acc">Compte social</label>
                  <select
                    id="r-acc"
                    value={rAccountId}
                    onChange={(e) => setRAccountId(e.target.value)}
                  >
                    {accounts.map((acc) => (
                      <option key={acc.id} value={acc.id}>
                        {acc.platform} — {acc.accountName}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field span-2">
                  <label htmlFor="r-cap">Legende</label>
                  <textarea
                    id="r-cap"
                    rows={2}
                    value={rCaption}
                    onChange={(e) => setRCaption(e.target.value)}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setRescheduleTarget(null)}
                >
                  Annuler
                </button>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  Mettre a jour
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}

      {metricsTarget ? (
        <div className="modal-backdrop" onClick={() => setMetricsTarget(null)}>
          <div
            className="modal-panel"
            style={{ width: 'min(460px, 100%)' }}
            onClick={(e) => e.stopPropagation()}
          >
            <div className="modal-header">
              <h2>
                Metriques pour #{metricsTarget.id} ({metricsTarget.platform})
              </h2>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setMetricsTarget(null)}
              >
                &times;
              </button>
            </div>
            <form onSubmit={handleMetricsSubmit}>
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="mk-reach">Reach (Portee)</label>
                  <input
                    id="mk-reach"
                    type="number"
                    min="0"
                    value={mReach}
                    onChange={(e) => setMReach(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="mk-likes">Likes</label>
                  <input
                    id="mk-likes"
                    type="number"
                    min="0"
                    value={mLikes}
                    onChange={(e) => setMLikes(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="mk-comments">Commentaires</label>
                  <input
                    id="mk-comments"
                    type="number"
                    min="0"
                    value={mComments}
                    onChange={(e) => setMComments(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="mk-shares">Partages</label>
                  <input
                    id="mk-shares"
                    type="number"
                    min="0"
                    value={mShares}
                    onChange={(e) => setMShares(e.target.value)}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setMetricsTarget(null)}
                >
                  Annuler
                </button>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  Enregistrer KPI
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}

      <ConfirmDialog
        open={deleteTarget !== null}
        title="Supprimer la publication"
        message={`Confirmer la suppression de la publication #${deleteTarget?.id ?? ''} ?`}
        confirmLabel="Supprimer"
        busy={busy}
        onConfirm={() => void handleDelete()}
        onCancel={() => setDeleteTarget(null)}
      />
    </AppShell>
  );
}
