'use client';

import React, { useCallback, useEffect, useState } from 'react';
import { AppShell } from '@/components/AppShell';
import { ConfirmDialog } from '@/components/ConfirmDialog';
import { StatusBadge } from '@/components/StatusBadge';
import { extractApiError } from '@/lib/api-error';
import { marketingApi } from '@/lib/marketing-api';
import { useToast } from '@/lib/toast-context';
import {
  CONTENT_TYPES,
  type CampaignResponse,
  type ContentResponse,
  type ContentType,
  type PageResponse,
} from '@/types/marketing';

export default function ContentsPage() {
  const toast = useToast();
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [pageData, setPageData] = useState<PageResponse<ContentResponse> | null>(null);
  const [campaigns, setCampaigns] = useState<CampaignResponse[]>([]);
  const [page, setPage] = useState(0);

  const [campaignFilter, setCampaignFilter] = useState('');
  const [typeFilter, setTypeFilter] = useState<ContentType | ''>('');
  const [search, setSearch] = useState('');
  const [sortBy, setSortBy] = useState('createdAt');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ContentResponse | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<ContentResponse | null>(null);

  const [formCampaignId, setFormCampaignId] = useState('');
  const [formTitle, setFormTitle] = useState('');
  const [formType, setFormType] = useState<ContentType>('POST');
  const [formMediaUrl, setFormMediaUrl] = useState('');
  const [formDescription, setFormDescription] = useState('');
  const [formError, setFormError] = useState<string | null>(null);

  const loadContents = useCallback(
    async (targetPage = page) => {
      setLoading(true);
      try {
        const cid = campaignFilter ? Number(campaignFilter) : null;
        const res = await marketingApi.getContents({
          campaignId: cid && Number.isFinite(cid) ? cid : null,
          contentType: typeFilter,
          search,
          sortBy,
          direction: 'desc',
          page: targetPage,
          size: 12,
        });
        setPageData(res);
      } catch (err) {
        const parsed = extractApiError(err);
        toast.error(parsed.title, parsed.message);
      } finally {
        setLoading(false);
      }
    },
    [campaignFilter, page, search, sortBy, toast, typeFilter]
  );

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void marketingApi
        .getCampaigns({ page: 0, size: 100, sortBy: 'name', direction: 'asc' })
        .then((res) => setCampaigns(res.content))
        .catch(() => undefined);
      void loadContents(0);
    }, 0);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const openCreateModal = () => {
    setEditing(null);
    setFormCampaignId(campaigns[0] ? String(campaigns[0].id) : '');
    setFormTitle('');
    setFormType('POST');
    setFormMediaUrl('');
    setFormDescription('');
    setFormError(null);
    setModalOpen(true);
  };

  const openEditModal = (item: ContentResponse) => {
    setEditing(item);
    setFormCampaignId(String(item.campaignId));
    setFormTitle(item.title);
    setFormType(item.contentType);
    setFormMediaUrl(item.mediaUrl ?? '');
    setFormDescription(item.description ?? '');
    setFormError(null);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formTitle.trim()) {
      setFormError('Le titre du contenu est obligatoire.');
      return;
    }
    if (formMediaUrl.trim() && !/^https?:\/\/\S+/.test(formMediaUrl.trim())) {
      setFormError('URL invalide : doit commencer par http:// ou https://');
      return;
    }
    if (!editing && !formCampaignId) {
      setFormError('Selectionnez une campagne cible.');
      return;
    }

    setSaving(true);
    setFormError(null);
    try {
      const payload = {
        title: formTitle.trim(),
        contentType: formType,
        mediaUrl: formMediaUrl.trim() || null,
        description: formDescription.trim() || null,
      };
      const saved = editing
        ? await marketingApi.editContent(editing.id, payload)
        : await marketingApi.createContent(Number(formCampaignId), payload);
      toast.success(
        editing ? 'Contenu mis a jour' : 'Contenu cree',
        `${saved.title} (${saved.contentType})`
      );
      setModalOpen(false);
      await loadContents(page);
    } catch (err) {
      const parsed = extractApiError(err);
      setFormError(parsed.message);
      toast.error(parsed.title, parsed.message, parsed.validationErrors);
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setSaving(true);
    try {
      await marketingApi.deleteContent(deleteTarget.id);
      toast.success('Contenu supprime', deleteTarget.title);
      setDeleteTarget(null);
      await loadContents(page);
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
          <h1 className="page-title">Bibliotheque de Contenus Marketing</h1>
          <p className="page-subtitle">
            Creation et edition des supports editoriaux (POST, IMAGE, STORY, REEL, VIDEO, CAROUSEL, ARTICLE).
          </p>
        </div>
        <div className="page-actions">
          <button type="button" className="btn btn-primary" onClick={openCreateModal}>
            + Nouveau contenu
          </button>
        </div>
      </div>

      <form
        className="toolbar"
        onSubmit={(e) => {
          e.preventDefault();
          setPage(0);
          void loadContents(0);
        }}
      >
        <div className="field grow">
          <label htmlFor="ct-search">Recherche</label>
          <input
            id="ct-search"
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Titre ou description..."
          />
        </div>
        <div className="field">
          <label htmlFor="ct-camp">Campagne</label>
          <select
            id="ct-camp"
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
          <label htmlFor="ct-type">Type</label>
          <select
            id="ct-type"
            value={typeFilter}
            onChange={(e) => setTypeFilter(e.target.value as ContentType | '')}
          >
            <option value="">Tous</option>
            {CONTENT_TYPES.map((t) => (
              <option key={t} value={t}>
                {t}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="ct-sort">Tri</label>
          <select id="ct-sort" value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
            <option value="createdAt">Date creation</option>
            <option value="title">Titre</option>
            <option value="contentType">Type</option>
          </select>
        </div>
        <button type="submit" className="btn btn-primary">
          Filtrer
        </button>
      </form>

      {loading ? (
        <div className="card">Chargement des contenus...</div>
      ) : pageData && pageData.content.length === 0 ? (
        <div className="empty-state">Aucun contenu trouve.</div>
      ) : pageData ? (
        <>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Titre &amp; Description</th>
                  <th>Campagne</th>
                  <th>Type</th>
                  <th>Media URL</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {pageData.content.map((item) => (
                  <tr key={item.id}>
                    <td className="tabular">{item.id}</td>
                    <td>
                      <strong>{item.title}</strong>
                      <div className="muted">{item.description || 'Aucune description'}</div>
                    </td>
                    <td>{item.campaignName}</td>
                    <td>
                      <StatusBadge value={item.contentType} />
                    </td>
                    <td>
                      {item.mediaUrl ? (
                        <a href={item.mediaUrl} target="_blank" rel="noopener noreferrer">
                          Ouvrir media
                        </a>
                      ) : (
                        <span className="muted">-</span>
                      )}
                    </td>
                    <td>
                      <div className="row-actions">
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEditModal(item)}
                        >
                          Editer
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => setDeleteTarget(item)}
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

          <div className="pagination-bar">
            <span>
              Page {pageData.page + 1} / {pageData.totalPages || 1} ({pageData.totalElements}{' '}
              contenus)
            </span>
            <div className="row-actions">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={pageData.first}
                onClick={() => {
                  const next = pageData.page - 1;
                  setPage(next);
                  void loadContents(next);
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
                  void loadContents(next);
                }}
              >
                Suivant
              </button>
            </div>
          </div>
        </>
      ) : null}

      {modalOpen ? (
        <div className="modal-backdrop" onClick={() => setModalOpen(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h2>{editing ? 'Modifier le contenu' : 'Creer un contenu marketing'}</h2>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
                onClick={() => setModalOpen(false)}
              >
                &times;
              </button>
            </div>
            <form onSubmit={handleSave}>
              {formError ? (
                <div className="banner-error" style={{ marginBottom: '0.8rem' }}>
                  {formError}
                </div>
              ) : null}
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="m-camp">Campagne cible *</label>
                  <select
                    id="m-camp"
                    value={formCampaignId}
                    disabled={editing !== null}
                    onChange={(e) => setFormCampaignId(e.target.value)}
                  >
                    {campaigns.map((c) => (
                      <option key={c.id} value={c.id}>
                        {c.name} ({c.status})
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="m-type">Type de contenu</label>
                  <select
                    id="m-type"
                    value={formType}
                    onChange={(e) => setFormType(e.target.value as ContentType)}
                  >
                    {CONTENT_TYPES.map((t) => (
                      <option key={t} value={t}>
                        {t}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field span-2">
                  <label htmlFor="m-title">Titre *</label>
                  <input
                    id="m-title"
                    type="text"
                    value={formTitle}
                    onChange={(e) => setFormTitle(e.target.value)}
                    maxLength={200}
                    required
                  />
                </div>
                <div className="field span-2">
                  <label htmlFor="m-url">URL Media (http:// ou https://)</label>
                  <input
                    id="m-url"
                    type="url"
                    value={formMediaUrl}
                    onChange={(e) => setFormMediaUrl(e.target.value)}
                    placeholder="https://cdn.tijara360.tn/..."
                  />
                </div>
                <div className="field span-2">
                  <label htmlFor="m-desc">Description</label>
                  <textarea
                    id="m-desc"
                    rows={3}
                    value={formDescription}
                    onChange={(e) => setFormDescription(e.target.value)}
                    maxLength={2000}
                  />
                </div>
              </div>
              <div className="modal-footer">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => setModalOpen(false)}
                >
                  Annuler
                </button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  Enregistrer
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}

      <ConfirmDialog
        open={deleteTarget !== null}
        title="Supprimer le contenu"
        message={`Supprimer le contenu ${deleteTarget?.title ?? ''} ? (Refuse en 409 si reference par des publications.)`}
        confirmLabel="Supprimer"
        busy={saving}
        onConfirm={() => void handleDelete()}
        onCancel={() => setDeleteTarget(null)}
      />
    </AppShell>
  );
}
