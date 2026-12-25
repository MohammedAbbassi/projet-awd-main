'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { AppShell } from '@/components/AppShell';
import { ConfirmDialog } from '@/components/ConfirmDialog';
import { StatusBadge } from '@/components/StatusBadge';
import { extractApiError } from '@/lib/api-error';
import { marketingApi } from '@/lib/marketing-api';
import { useToast } from '@/lib/toast-context';
import {
  CAMPAIGN_STATUSES,
  type CampaignRequest,
  type CampaignResponse,
  type CampaignStatus,
  type PageResponse,
} from '@/types/marketing';

export default function CampaignsPage() {
  const toast = useToast();
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [pageData, setPageData] = useState<PageResponse<CampaignResponse> | null>(null);

  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<CampaignStatus | ''>('');
  const [channelFilter, setChannelFilter] = useState('');
  const [storeIdFilter, setStoreIdFilter] = useState('');
  const [sortBy, setSortBy] = useState('createdAt');
  const [direction, setDirection] = useState<'asc' | 'desc'>('desc');
  const [page, setPage] = useState(0);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<CampaignResponse | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<CampaignResponse | null>(null);

  const [formStoreId, setFormStoreId] = useState('');
  const [formName, setFormName] = useState('');
  const [formChannel, setFormChannel] = useState('INSTAGRAM');
  const [formObjective, setFormObjective] = useState('');
  const [formBudget, setFormBudget] = useState('0');
  const [formStartDate, setFormStartDate] = useState('');
  const [formEndDate, setFormEndDate] = useState('');
  const [formStatus, setFormStatus] = useState<CampaignStatus>('DRAFT');
  const [formError, setFormError] = useState<string | null>(null);

  const loadCampaigns = useCallback(
    async (targetPage = page) => {
      setLoading(true);
      try {
        const parsedStore = storeIdFilter.trim() ? Number(storeIdFilter) : null;
        const res = await marketingApi.getCampaigns({
          search,
          status: statusFilter,
          channel: channelFilter,
          storeId: parsedStore && Number.isFinite(parsedStore) ? parsedStore : null,
          sortBy,
          direction,
          page: targetPage,
          size: 10,
        });
        setPageData(res);
      } catch (err) {
        const parsed = extractApiError(err);
        toast.error(parsed.title, parsed.message, parsed.validationErrors);
      } finally {
        setLoading(false);
      }
    },
    [channelFilter, direction, page, search, sortBy, statusFilter, storeIdFilter, toast]
  );

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void loadCampaigns(0);
    }, 0);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const openCreateModal = () => {
    setEditing(null);
    setFormStoreId('');
    setFormName('');
    setFormChannel('INSTAGRAM');
    setFormObjective('');
    setFormBudget('0');
    setFormStartDate('');
    setFormEndDate('');
    setFormStatus('DRAFT');
    setFormError(null);
    setModalOpen(true);
  };

  const openEditModal = (c: CampaignResponse) => {
    setEditing(c);
    setFormStoreId(c.storeId ? String(c.storeId) : '');
    setFormName(c.name);
    setFormChannel(c.channel);
    setFormObjective(c.objective ?? '');
    setFormBudget(String(c.budget ?? 0));
    setFormStartDate(c.startDate ?? '');
    setFormEndDate(c.endDate ?? '');
    setFormStatus(c.status);
    setFormError(null);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formName.trim()) {
      setFormError('Le nom de la campagne est obligatoire.');
      return;
    }
    if (formStartDate && formEndDate && formEndDate < formStartDate) {
      setFormError('La date de fin doit etre posterieure ou egale a la date de debut.');
      return;
    }
    const budgetNum = Number(formBudget || 0);
    if (budgetNum < 0) {
      setFormError('Le budget doit etre positif ou nul.');
      return;
    }

    const payload: CampaignRequest = {
      storeId: formStoreId.trim() ? Number(formStoreId) : null,
      name: formName.trim(),
      channel: formChannel.trim().toUpperCase() || 'OMNICHANNEL',
      objective: formObjective.trim() || null,
      budget: budgetNum,
      startDate: formStartDate || null,
      endDate: formEndDate || null,
      status: formStatus,
    };

    setSaving(true);
    setFormError(null);
    try {
      const saved = editing
        ? await marketingApi.updateCampaign(editing.id, payload)
        : await marketingApi.createCampaign(payload);
      toast.success(
        editing ? 'Campagne mise a jour' : 'Campagne creee',
        `${saved.name} (${saved.status})`
      );
      setModalOpen(false);
      await loadCampaigns(page);
    } catch (err) {
      const parsed = extractApiError(err);
      setFormError(parsed.message);
      toast.error(parsed.title, parsed.message, parsed.validationErrors);
    } finally {
      setSaving(false);
    }
  };

  const handleStatusChange = async (c: CampaignResponse, nextStatus: CampaignStatus) => {
    if (!nextStatus || nextStatus === c.status) return;
    try {
      const updated = await marketingApi.updateCampaignStatus(c.id, nextStatus);
      toast.success('Statut modifie', `${updated.name} -> ${updated.status}`);
      await loadCampaigns(page);
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setSaving(true);
    try {
      await marketingApi.deleteCampaign(deleteTarget.id);
      toast.success('Campagne supprimee', deleteTarget.name);
      setDeleteTarget(null);
      await loadCampaigns(page);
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
          <h1 className="page-title">Campagnes Marketing</h1>
          <p className="page-subtitle">
            Creation, filtrage, pagination serveur et transitions de cycle de vie (DRAFT &rarr; ACTIVE &rarr; PAUSED / COMPLETED / CANCELLED).
          </p>
        </div>
        <div className="page-actions">
          <button type="button" className="btn btn-primary" onClick={openCreateModal}>
            + Nouvelle campagne
          </button>
        </div>
      </div>

      <form
        className="toolbar"
        onSubmit={(e) => {
          e.preventDefault();
          setPage(0);
          void loadCampaigns(0);
        }}
      >
        <div className="field grow">
          <label htmlFor="f-search">Recherche (nom / objectif)</label>
          <input
            id="f-search"
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Ex: Sneakers, Promo..."
          />
        </div>
        <div className="field">
          <label htmlFor="f-status">Statut</label>
          <select
            id="f-status"
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as CampaignStatus | '')}
          >
            <option value="">Tous</option>
            {CAMPAIGN_STATUSES.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="f-channel">Canal</label>
          <input
            id="f-channel"
            type="text"
            value={channelFilter}
            onChange={(e) => setChannelFilter(e.target.value)}
            placeholder="INSTAGRAM, FACEBOOK..."
          />
        </div>
        <div className="field" style={{ minWidth: 110 }}>
          <label htmlFor="f-store">Store ID</label>
          <input
            id="f-store"
            type="text"
            value={storeIdFilter}
            onChange={(e) => setStoreIdFilter(e.target.value)}
            placeholder="Ex: 1"
          />
        </div>
        <div className="field">
          <label htmlFor="f-sort">Tri</label>
          <select id="f-sort" value={sortBy} onChange={(e) => setSortBy(e.target.value)}>
            <option value="createdAt">Date creation</option>
            <option value="updatedAt">Mise a jour</option>
            <option value="name">Nom</option>
            <option value="budget">Budget</option>
            <option value="status">Statut</option>
            <option value="startDate">Date debut</option>
          </select>
        </div>
        <div className="field" style={{ minWidth: 105 }}>
          <label htmlFor="f-dir">Ordre</label>
          <select
            id="f-dir"
            value={direction}
            onChange={(e) => setDirection(e.target.value as 'asc' | 'desc')}
          >
            <option value="desc">Descendant</option>
            <option value="asc">Ascendant</option>
          </select>
        </div>
        <div className="row-actions">
          <button type="submit" className="btn btn-primary">
            Filtrer
          </button>
          <button
            type="button"
            className="btn btn-secondary"
            onClick={() => {
              setSearch('');
              setStatusFilter('');
              setChannelFilter('');
              setStoreIdFilter('');
              setSortBy('createdAt');
              setDirection('desc');
              setPage(0);
              void marketingApi.getCampaigns({ page: 0, size: 10 }).then(setPageData);
            }}
          >
            Reinitialiser
          </button>
        </div>
      </form>

      {loading ? (
        <div className="card">Chargement des campagnes...</div>
      ) : pageData && pageData.content.length === 0 ? (
        <div className="empty-state">Aucune campagne ne correspond aux filtres actuels.</div>
      ) : pageData ? (
        <>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>#</th>
                  <th>Campagne</th>
                  <th>Canal</th>
                  <th>Budget</th>
                  <th>Periode</th>
                  <th>Statut</th>
                  <th>Contenus / Posts</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {pageData.content.map((c) => (
                  <tr key={c.id}>
                    <td className="tabular">{c.id}</td>
                    <td>
                      <Link href={`/campaigns/${c.id}`}>
                        <strong>{c.name}</strong>
                      </Link>
                      <div className="muted">{c.objective || 'Sans objectif'}</div>
                      <div className="muted">
                        Vendeur : {c.ownerEmail} {c.storeId ? `• Store #${c.storeId}` : ''}
                      </div>
                    </td>
                    <td>{c.channel}</td>
                    <td className="tabular">{Number(c.budget).toFixed(2)} DT</td>
                    <td className="tabular muted">
                      {c.startDate || '-'} &rarr; {c.endDate || '-'}
                    </td>
                    <td>
                      <StatusBadge value={c.status} />
                    </td>
                    <td className="tabular">
                      {c.contentsCount} / {c.publicationsCount}
                    </td>
                    <td>
                      <div className="row-actions">
                        <Link className="btn btn-secondary btn-sm" href={`/campaigns/${c.id}`}>
                          Details
                        </Link>
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          onClick={() => openEditModal(c)}
                        >
                          Editer
                        </button>
                        <select
                          style={{ width: 'auto', padding: '0.28rem 0.45rem', fontSize: '0.78rem' }}
                          disabled={c.status === 'COMPLETED' || c.status === 'CANCELLED'}
                          value={c.status}
                          onChange={(e) =>
                            void handleStatusChange(c, e.target.value as CampaignStatus)
                          }
                          aria-label="Changer le statut"
                        >
                          {CAMPAIGN_STATUSES.map((s) => (
                            <option key={s} value={s}>
                              {s}
                            </option>
                          ))}
                        </select>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => setDeleteTarget(c)}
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
              Page {pageData.page + 1} sur {pageData.totalPages || 1} ({pageData.totalElements}{' '}
              campagne(s))
            </span>
            <div className="row-actions">
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                disabled={pageData.first}
                onClick={() => {
                  const next = pageData.page - 1;
                  setPage(next);
                  void loadCampaigns(next);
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
                  void loadCampaigns(next);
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
              <h2>{editing ? 'Modifier la campagne' : 'Nouvelle campagne marketing'}</h2>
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
                <div className="field span-2">
                  <label htmlFor="c-name">Nom de la campagne *</label>
                  <input
                    id="c-name"
                    type="text"
                    value={formName}
                    onChange={(e) => setFormName(e.target.value)}
                    maxLength={200}
                    required
                  />
                </div>
                <div className="field">
                  <label htmlFor="c-channel">Canal *</label>
                  <select
                    id="c-channel"
                    value={formChannel}
                    onChange={(e) => setFormChannel(e.target.value)}
                  >
                    <option value="INSTAGRAM">INSTAGRAM</option>
                    <option value="FACEBOOK">FACEBOOK</option>
                    <option value="TIKTOK">TIKTOK</option>
                    <option value="LINKEDIN">LINKEDIN</option>
                    <option value="YOUTUBE">YOUTUBE</option>
                    <option value="OMNICHANNEL">OMNICHANNEL</option>
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="c-status">Statut</label>
                  <select
                    id="c-status"
                    value={formStatus}
                    onChange={(e) => setFormStatus(e.target.value as CampaignStatus)}
                  >
                    {CAMPAIGN_STATUSES.map((s) => (
                      <option key={s} value={s}>
                        {s}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="c-budget">Budget (DT)</label>
                  <input
                    id="c-budget"
                    type="number"
                    min="0"
                    step="0.01"
                    value={formBudget}
                    onChange={(e) => setFormBudget(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="c-store">Boutique (storeId optionnel)</label>
                  <input
                    id="c-store"
                    type="number"
                    min="1"
                    value={formStoreId}
                    onChange={(e) => setFormStoreId(e.target.value)}
                    placeholder="Ex: 1"
                  />
                </div>
                <div className="field">
                  <label htmlFor="c-start">Date de debut</label>
                  <input
                    id="c-start"
                    type="date"
                    value={formStartDate}
                    onChange={(e) => setFormStartDate(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="c-end">Date de fin</label>
                  <input
                    id="c-end"
                    type="date"
                    value={formEndDate}
                    onChange={(e) => setFormEndDate(e.target.value)}
                  />
                </div>
                <div className="field span-2">
                  <label htmlFor="c-obj">Objectif</label>
                  <textarea
                    id="c-obj"
                    rows={3}
                    value={formObjective}
                    onChange={(e) => setFormObjective(e.target.value)}
                    maxLength={1000}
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
                  {saving ? 'Enregistrement...' : 'Enregistrer'}
                </button>
              </div>
            </form>
          </div>
        </div>
      ) : null}

      <ConfirmDialog
        open={deleteTarget !== null}
        title="Supprimer la campagne"
        message={`Confirmer la suppression de la campagne ${deleteTarget?.name ?? ''} ? (Refusee en 409 si des publications y sont rattachees.)`}
        confirmLabel="Supprimer"
        busy={saving}
        onConfirm={() => void handleDelete()}
        onCancel={() => setDeleteTarget(null)}
      />
    </AppShell>
  );
}
