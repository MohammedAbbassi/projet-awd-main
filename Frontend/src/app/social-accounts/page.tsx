'use client';

import React, { useCallback, useEffect, useState } from 'react';
import { AppShell } from '@/components/AppShell';
import { ConfirmDialog } from '@/components/ConfirmDialog';
import { StatusBadge } from '@/components/StatusBadge';
import { extractApiError } from '@/lib/api-error';
import { marketingApi } from '@/lib/marketing-api';
import { useToast } from '@/lib/toast-context';
import {
  SOCIAL_PLATFORMS,
  type SocialAccountResponse,
  type SocialPlatform,
} from '@/types/marketing';

export default function SocialAccountsPage() {
  const toast = useToast();
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [accounts, setAccounts] = useState<SocialAccountResponse[]>([]);

  const [platformFilter, setPlatformFilter] = useState<SocialPlatform | ''>('');
  const [connectedFilter, setConnectedFilter] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<SocialAccountResponse | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<SocialAccountResponse | null>(null);

  const [formPlatform, setFormPlatform] = useState<SocialPlatform>('INSTAGRAM');
  const [formStoreId, setFormStoreId] = useState('');
  const [formName, setFormName] = useState('');
  const [formHandle, setFormHandle] = useState('');
  const [formError, setFormError] = useState<string | null>(null);

  const loadAccounts = useCallback(async () => {
    setLoading(true);
    try {
      const connected =
        connectedFilter === 'true' ? true : connectedFilter === 'false' ? false : null;
      const list = await marketingApi.getSocialAccounts({ platform: platformFilter, connected });
      setAccounts(list);
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    } finally {
      setLoading(false);
    }
  }, [connectedFilter, platformFilter, toast]);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void loadAccounts();
    }, 0);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const openCreateModal = () => {
    setEditing(null);
    setFormPlatform('INSTAGRAM');
    setFormStoreId('');
    setFormName('');
    setFormHandle('');
    setFormError(null);
    setModalOpen(true);
  };

  const openEditModal = (acc: SocialAccountResponse) => {
    setEditing(acc);
    setFormPlatform(acc.platform);
    setFormStoreId(acc.storeId ? String(acc.storeId) : '');
    setFormName(acc.accountName);
    setFormHandle(acc.accountHandle ?? '');
    setFormError(null);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formName.trim()) {
      setFormError('Le nom du compte est obligatoire.');
      return;
    }
    setSaving(true);
    setFormError(null);
    try {
      const payload = {
        storeId: formStoreId.trim() ? Number(formStoreId) : null,
        platform: formPlatform,
        accountName: formName.trim(),
        accountHandle: formHandle.trim() || null,
      };
      const saved = editing
        ? await marketingApi.updateSocialAccount(editing.id, payload)
        : await marketingApi.connectSocialAccount(payload);
      toast.success(
        editing ? 'Compte mis a jour' : 'Compte social connecte',
        `${saved.platform} — ${saved.accountName}`
      );
      setModalOpen(false);
      await loadAccounts();
    } catch (err) {
      const parsed = extractApiError(err);
      setFormError(parsed.message);
      toast.error(parsed.title, parsed.message, parsed.validationErrors);
    } finally {
      setSaving(false);
    }
  };

  const handleToggleConnection = async (acc: SocialAccountResponse) => {
    try {
      const updated = acc.connected
        ? await marketingApi.disconnectSocialAccount(acc.id)
        : await marketingApi.reconnectSocialAccount(acc.id);
      toast.info(
        updated.connected ? 'Compte reconnecte' : 'Compte deconnecte',
        updated.accountName
      );
      await loadAccounts();
    } catch (err) {
      const parsed = extractApiError(err);
      toast.error(parsed.title, parsed.message);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setSaving(true);
    try {
      await marketingApi.deleteSocialAccount(deleteTarget.id);
      toast.success('Compte supprime', deleteTarget.accountName);
      setDeleteTarget(null);
      await loadAccounts();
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
          <h1 className="page-title">Comptes Reseaux Sociaux</h1>
          <p className="page-subtitle">
            Canaux connectes pour la diffusion multicanal (contrainte d&apos;unicite par proprietaire / plateforme / nom).
          </p>
        </div>
        <div className="page-actions">
          <button type="button" className="btn btn-primary" onClick={openCreateModal}>
            + Connecter un compte
          </button>
        </div>
      </div>

      <form
        className="toolbar"
        onSubmit={(e) => {
          e.preventDefault();
          void loadAccounts();
        }}
      >
        <div className="field">
          <label htmlFor="sa-plat">Plateforme</label>
          <select
            id="sa-plat"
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
          <label htmlFor="sa-conn">Etat de connexion</label>
          <select
            id="sa-conn"
            value={connectedFilter}
            onChange={(e) => setConnectedFilter(e.target.value)}
          >
            <option value="">Tous</option>
            <option value="true">Connectes uniquement</option>
            <option value="false">Deconnectes uniquement</option>
          </select>
        </div>
        <button type="submit" className="btn btn-primary">
          Appliquer
        </button>
      </form>

      {loading ? (
        <div className="card">Chargement des comptes sociaux...</div>
      ) : accounts.length === 0 ? (
        <div className="empty-state">Aucun compte social enregistre.</div>
      ) : (
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>#</th>
                <th>Plateforme</th>
                <th>Nom du compte</th>
                <th>Handle</th>
                <th>Proprietaire / Store</th>
                <th>Statut</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {accounts.map((acc) => (
                <tr key={acc.id}>
                  <td className="tabular">{acc.id}</td>
                  <td>
                    <StatusBadge value={acc.platform} />
                  </td>
                  <td>
                    <strong>{acc.accountName}</strong>
                  </td>
                  <td className="muted">{acc.accountHandle || '-'}</td>
                  <td className="muted">
                    {acc.ownerEmail} {acc.storeId ? `• Store #${acc.storeId}` : ''}
                  </td>
                  <td>
                    <StatusBadge value={acc.connected ? 'CONNECTED' : 'DISCONNECTED'} />
                  </td>
                  <td>
                    <div className="row-actions">
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => openEditModal(acc)}
                      >
                        Editer
                      </button>
                      <button
                        type="button"
                        className={`btn btn-sm ${acc.connected ? 'btn-warning' : 'btn-success'}`}
                        onClick={() => void handleToggleConnection(acc)}
                      >
                        {acc.connected ? 'Deconnecter' : 'Reconnecter'}
                      </button>
                      <button
                        type="button"
                        className="btn btn-danger btn-sm"
                        onClick={() => setDeleteTarget(acc)}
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

      {modalOpen ? (
        <div className="modal-backdrop" onClick={() => setModalOpen(false)}>
          <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <h2>{editing ? 'Modifier le compte social' : 'Connecter un compte social'}</h2>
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
                  <label htmlFor="a-plat">Plateforme *</label>
                  <select
                    id="a-plat"
                    value={formPlatform}
                    onChange={(e) => setFormPlatform(e.target.value as SocialPlatform)}
                  >
                    {SOCIAL_PLATFORMS.map((p) => (
                      <option key={p} value={p}>
                        {p}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="a-store">Store ID (optionnel)</label>
                  <input
                    id="a-store"
                    type="number"
                    min="1"
                    value={formStoreId}
                    onChange={(e) => setFormStoreId(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="a-name">Nom du compte *</label>
                  <input
                    id="a-name"
                    type="text"
                    value={formName}
                    onChange={(e) => setFormName(e.target.value)}
                    placeholder="Ex: Tijara360 Officiel"
                    maxLength={120}
                    required
                  />
                </div>
                <div className="field">
                  <label htmlFor="a-handle">Handle (@...)</label>
                  <input
                    id="a-handle"
                    type="text"
                    value={formHandle}
                    onChange={(e) => setFormHandle(e.target.value)}
                    placeholder="@tijara360"
                    maxLength={120}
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
        title="Supprimer le compte social"
        message={`Supprimer le compte ${deleteTarget?.accountName ?? ''} ? (Deconnectez-le plutot si des publications y sont liees.)`}
        confirmLabel="Supprimer"
        busy={saving}
        onConfirm={() => void handleDelete()}
        onCancel={() => setDeleteTarget(null)}
      />
    </AppShell>
  );
}
