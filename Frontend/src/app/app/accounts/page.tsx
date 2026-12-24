"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import {
  CircleCheck,
  Link2,
  Link2Off,
  Plus,
  Trash,
  TriangleAlert,
  Users,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Panel } from "@/components/app/panel";
import { Button } from "@/components/ui/button";
import { Field, FormError, Input } from "@/components/ui/field";
import { SelectField } from "@/components/ui/select";
import { Dialog, DialogContent, DialogFooter } from "@/components/ui/dialog";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Chip } from "@/components/ui/badge";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/states";
import { PlatformMark, platformLabel } from "@/components/ui/platform-mark";
import { useActiveStore } from "@/lib/use-store";
import { apiFetch, fetcher, messageFrom } from "@/lib/api";
import { formatDate, formatNumber } from "@/lib/utils";
import type { SocialAccount, SocialPlatform } from "@/lib/types";

const PLATFORMS: { value: SocialPlatform; label: string }[] = [
  { value: "INSTAGRAM", label: "Instagram" },
  { value: "FACEBOOK", label: "Facebook" },
  { value: "TIKTOK", label: "TikTok" },
  { value: "LINKEDIN", label: "LinkedIn" },
  { value: "YOUTUBE", label: "YouTube" },
  { value: "OTHER", label: "Autre" },
];

export default function AccountsPage() {
  const { store } = useActiveStore();
  const accounts = useSWR<SocialAccount[]>("/api/v1/social-accounts", fetcher);
  const [open, setOpen] = React.useState(false);
  const [form, setForm] = React.useState({
    platform: "INSTAGRAM" as SocialPlatform,
    accountName: "",
    accountHandle: "",
  });
  const [saving, setSaving] = React.useState(false);
  const [error, setError] = React.useState<string | null>(null);
  const [deleting, setDeleting] = React.useState<SocialAccount | null>(null);
  const [actionKey, setActionKey] = React.useState<string | null>(null);

  const list = accounts.data ?? [];
  const connected = list.filter((account) => account.connected);

  function openCreate(platform?: SocialPlatform) {
    setForm({
      platform: platform ?? "INSTAGRAM",
      accountName: "",
      accountHandle: "",
    });
    setError(null);
    setOpen(true);
  }

  async function createAccount() {
    if (!form.accountName.trim()) {
      setError("Le nom du compte est obligatoire.");
      return;
    }
    setSaving(true);
    setError(null);
    try {
      await apiFetch<SocialAccount>("/api/v1/social-accounts", {
        method: "POST",
        body: {
          storeId: store?.id ?? null,
          platform: form.platform,
          accountName: form.accountName.trim(),
          accountHandle: form.accountHandle.trim() || null,
        },
      });
      toast.success("Compte ajouté", { description: form.accountName.trim() });
      setOpen(false);
      await accounts.mutate();
    } catch (requestError) {
      setError(messageFrom(requestError));
    } finally {
      setSaving(false);
    }
  }

  async function toggle(account: SocialAccount) {
    const path = `/api/v1/social-accounts/${account.id}/${account.connected ? "disconnect" : "connect"}`;
    setActionKey(`${account.id}-${account.connected ? "off" : "on"}`);
    try {
      await apiFetch<SocialAccount>(path, { method: "PATCH" });
      toast.success(account.connected ? "Compte déconnecté." : "Compte connecté.");
      await accounts.mutate();
    } catch (requestError) {
      toast.error("Action impossible", { description: messageFrom(requestError) });
    } finally {
      setActionKey(null);
    }
  }

  async function remove() {
    if (!deleting) return;
    try {
      await apiFetch<void>(`/api/v1/social-accounts/${deleting.id}`, { method: "DELETE" });
      toast.success("Compte supprimé.");
      await accounts.mutate();
    } catch (requestError) {
      toast.error("Suppression impossible", { description: messageFrom(requestError) });
    } finally {
      setDeleting(null);
    }
  }

  return (
    <div>
      <PageHeader
        eyebrow="Marketing · canaux"
        title="Canaux sociaux."
        description="Un compte connecté reçoit les publications planifiées. Sans canal actif, le calendrier reste en brouillon."
        actions={
          <Button size="sm" onClick={() => openCreate()}>
            <Plus className="size-3.5" strokeWidth={1.5} />
            Ajouter un compte
          </Button>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Comptes"
            value={accounts.isLoading ? "—" : formatNumber(list.length)}
            hint="déclarés sur le poste"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Connectés"
            value={accounts.isLoading ? "—" : formatNumber(connected.length)}
            hint="prêts à publier"
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Canaux distincts"
            value={
              accounts.isLoading
                ? "—"
                : formatNumber(new Set(connected.map((account) => account.platform)).size)
            }
            hint="plateformes actives"
            accent="clay"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="En attente"
            value={
              accounts.isLoading ? "—" : formatNumber(list.length - connected.length)
            }
            hint="comptes non connectés"
            accent={list.length - connected.length > 0 ? "saffron" : "ink"}
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6 grid grid-cols-12 gap-6">
        <div className="col-span-12 xl:col-span-8">
          <Panel label="Répertoire" title="Comptes déclarés" bodyClassName="p-0">
            {accounts.error ? (
              <div className="p-4">
                <ErrorState message={messageFrom(accounts.error)} onRetry={() => accounts.mutate()} />
              </div>
            ) : accounts.isLoading ? (
              <div className="space-y-2 p-4">
                <Skeleton className="h-20 w-full" />
                <Skeleton className="h-20 w-full" />
                <Skeleton className="h-20 w-full" />
              </div>
            ) : list.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Users className="size-6" strokeWidth={1.25} />}
                title="Aucun canal"
                description="Ajoutez le compte Instagram, Facebook ou TikTok de la boutique pour commencer à planifier."
                action={
                  <Button size="sm" onClick={() => openCreate()}>
                    Ajouter un compte
                  </Button>
                }
              />
            ) : (
              <ul className="divide-y divide-line">
                {list.map((account) => (
                  <li
                    key={account.id}
                    className="flex flex-col gap-4 px-4 py-4 sm:flex-row sm:items-center"
                  >
                    <PlatformMark platform={account.platform} />
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <p className="text-[13.5px] font-medium text-ink">
                          {account.accountName}
                        </p>
                        <Chip tone={account.connected ? "clay" : "outline"}>
                          {account.connected ? "connecté" : "hors ligne"}
                        </Chip>
                      </div>
                      <p className="mt-0.5 flex flex-wrap items-center gap-x-1.5 gap-y-0.5 font-sans text-[12.5px] text-white/60">
                        <span>{platformLabel(account.platform)}</span>
                        {account.accountHandle ? (
                          <>
                            <span aria-hidden className="text-white/25">·</span>
                            <span className="text-white/75">{account.accountHandle}</span>
                          </>
                        ) : null}
                        {account.storeId ? (
                          <>
                            <span aria-hidden className="text-white/25">·</span>
                            <span>
                              {store && store.id === account.storeId
                                ? store.name
                                : `Boutique ${account.storeId}`}
                            </span>
                          </>
                        ) : null}
                      </p>
                      <p className="mt-1 text-[11.5px] text-muted">
                        {account.connected
                          ? `Connecté le ${formatDate(account.connectedAt)}`
                          : account.disconnectedAt
                            ? `Déconnecté le ${formatDate(account.disconnectedAt)}`
                            : `Propriétaire · ${account.ownerEmail}`}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <Button
                        variant={account.connected ? "outline" : "solid"}
                        size="sm"
                        loading={
                          actionKey === `${account.id}-${account.connected ? "off" : "on"}`
                        }
                        onClick={() => toggle(account)}
                      >
                        {account.connected ? (
                          <>
                            <Link2Off className="size-3.5" strokeWidth={1.5} />
                            Déconnecter
                          </>
                        ) : (
                          <>
                            <Link2 className="size-3.5" strokeWidth={1.5} />
                            Connecter
                          </>
                        )}
                      </Button>
                      <Button
                        variant="ghost"
                        size="sm"
                        onClick={() => setDeleting(account)}
                        aria-label={`Supprimer ${account.accountName}`}
                      >
                        <Trash className="size-3.5 text-vermilion" strokeWidth={1.5} />
                      </Button>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </Panel>
        </div>

        <div className="col-span-12 space-y-6 xl:col-span-4">
          <Panel label="Couverture" title="Présence par canal" bodyClassName="p-4">
            {accounts.isLoading ? (
              <Skeleton className="h-32 w-full" />
            ) : (
              <ul className="space-y-3">
                {PLATFORMS.map((platform) => {
                  const total = list.filter((account) => account.platform === platform.value);
                  const active = total.filter((account) => account.connected);
                  return (
                    <li key={platform.value} className="flex items-center justify-between gap-3">
                      <div className="flex items-center gap-2.5">
                        <PlatformMark platform={platform.value} />
                        <span className="text-[12.5px] text-ink">{platform.label}</span>
                      </div>
                      <div className="flex items-center gap-2">
                        <span className="font-sans text-[12px] tabular-nums text-white/55">
                          {active.length}/{total.length}
                        </span>
                        <span
                          className={`size-1.5 rounded-full ${
                            active.length > 0 ? "bg-sage" : "bg-line"
                          }`}
                        />
                      </div>
                    </li>
                  );
                })}
              </ul>
            )}
            <div className="mt-5 border-t border-line pt-4">
              <Button
                variant="outline"
                size="sm"
                className="w-full"
                onClick={() => openCreate()}
              >
                <Plus className="size-3.5" strokeWidth={1.5} />
                Déclarer un compte
              </Button>
            </div>
          </Panel>

          <Panel label="Rappel" title="Connexion et publication" bodyClassName="p-4">
            <ul className="space-y-3 text-[12px] leading-relaxed text-muted">
              <li className="flex gap-2">
                <CircleCheck className="mt-0.5 size-3.5 shrink-0 text-sage" strokeWidth={1.5} />
                Un compte connecté apparaît immédiatement dans les formulaires de
                planification.
              </li>
              <li className="flex gap-2">
                <TriangleAlert className="mt-0.5 size-3.5 shrink-0 text-saffron" strokeWidth={1.5} />
                Déconnecter un compte ne supprime pas les publications passées. Il bloque
                seulement les envois à venir.
              </li>
              <li className="flex gap-2">
                <Users className="mt-0.5 size-3.5 shrink-0 text-muted" strokeWidth={1.5} />
                Les comptes sont rattachés à la boutique active quand elle est définie.
              </li>
            </ul>
          </Panel>
        </div>
      </div>

      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent
          title="Ajouter un compte social"
          description="Le compte est déclaré dans le service marketing, puis connecté d'un geste."
        >
          <div className="space-y-5">
            <Field label="Plateforme" htmlFor="account-platform" required>
              <SelectField
                value={form.platform}
                onValueChange={(value) =>
                  setForm({ ...form, platform: value as SocialPlatform })
                }
                options={PLATFORMS}
              />
            </Field>
            <Field label="Nom du compte" htmlFor="account-name" required>
              <Input
                id="account-name"
                value={form.accountName}
                onChange={(event) => setForm({ ...form, accountName: event.target.value })}
                placeholder="Maison Safran"
                maxLength={120}
              />
            </Field>
            <Field label="Handle" htmlFor="account-handle" hint="optionnel">
              <Input
                id="account-handle"
                value={form.accountHandle}
                onChange={(event) => setForm({ ...form, accountHandle: event.target.value })}
                placeholder="@maison.safran"
                maxLength={120}
              />
            </Field>
            {store ? (
              <p className="font-sans text-[12px] text-white/60">
                Boutique : <span className="text-white/85">{store.name}</span>
              </p>
            ) : null}
            <FormError message={error} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setOpen(false)} disabled={saving}>
                Annuler
              </Button>
              <Button onClick={createAccount} loading={saving}>
                Ajouter
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleting)}
        onOpenChange={(value) => {
          if (!value) setDeleting(null);
        }}
        title="Supprimer ce compte ?"
        description={`« ${deleting?.accountName ?? ""} » sera retiré du répertoire. Les publications passées restent en historique.`}
        confirmLabel="Supprimer"
        onConfirm={remove}
      />
    </div>
  );
}
