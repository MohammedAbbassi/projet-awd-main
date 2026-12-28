"use client";

import * as React from "react";
import Link from "next/link";
import useSWR from "swr";
import { toast } from "sonner";
import {
  ArrowUpRight,
  Funnel,
  Megaphone,
  Plus,
  Search,
  TriangleAlert,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Panel, TableShell, Td, Th } from "@/components/app/panel";
import { Button } from "@/components/ui/button";
import { Field, FormError, Input, Textarea } from "@/components/ui/field";
import { SelectField } from "@/components/ui/select";
import { Dialog, DialogContent, DialogFooter } from "@/components/ui/dialog";
import { StatusBadge, Chip } from "@/components/ui/badge";
import { EmptyState, ErrorState, Pagination, TableSkeleton } from "@/components/ui/states";
import { apiFetch, fetcher, messageFrom, qs } from "@/lib/api";
import { useActiveStore } from "@/lib/use-store";
import { formatCurrency, formatDate, formatNumber } from "@/lib/utils";
import type {
  Campaign,
  CampaignStatus,
  MarketingOverview,
  SpringPage,
} from "@/lib/types";

const STATUS_OPTIONS = [
  { value: "ALL", label: "Tous les statuts" },
  { value: "DRAFT", label: "Brouillon" },
  { value: "ACTIVE", label: "Active" },
  { value: "PAUSED", label: "En pause" },
  { value: "COMPLETED", label: "Terminée" },
  { value: "CANCELLED", label: "Annulée" },
];

const CHANNEL_OPTIONS = [
  { value: "ALL", label: "Tous les canaux" },
  { value: "Instagram", label: "Instagram" },
  { value: "Facebook", label: "Facebook" },
  { value: "TikTok", label: "TikTok" },
  { value: "LinkedIn", label: "LinkedIn" },
  { value: "Multicanal", label: "Multicanal" },
];

interface CampaignForm {
  name: string;
  channel: string;
  objective: string;
  budget: string;
  startDate: string;
  endDate: string;
  status: CampaignStatus;
}

const EMPTY_FORM: CampaignForm = {
  name: "",
  channel: "Instagram",
  objective: "",
  budget: "",
  startDate: "",
  endDate: "",
  status: "DRAFT",
};

export default function CampaignsPage() {
  const { store } = useActiveStore();
  const [status, setStatus] = React.useState("ALL");
  const [search, setSearch] = React.useState("");
  const [debouncedSearch, setDebouncedSearch] = React.useState("");
  const [page, setPage] = React.useState(0);
  const [open, setOpen] = React.useState(false);
  const [form, setForm] = React.useState<CampaignForm>(EMPTY_FORM);
  const [formError, setFormError] = React.useState<string | null>(null);
  const [submitting, setSubmitting] = React.useState(false);

  React.useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebouncedSearch(search.trim());
      setPage(0);
    }, 320);
    return () => window.clearTimeout(timer);
  }, [search]);

  React.useEffect(() => {
    setPage(0);
  }, [status, store?.id]);

  const list = useSWR<SpringPage<Campaign>>(
    `/api/v1/campaigns${qs({
      status: status === "ALL" ? undefined : status,
      storeId: store?.id,
      search: debouncedSearch || undefined,
      page,
      size: 10,
      sortBy: "updatedAt",
      direction: "desc",
    })}`,
    fetcher,
  );

  const overview = useSWR<MarketingOverview>("/api/v1/performance/overview", fetcher);

  function update<K extends keyof CampaignForm>(key: K, value: CampaignForm[K]) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function createCampaign() {
    if (!form.name.trim()) {
      setFormError("Le nom de la campagne est obligatoire.");
      return;
    }
    if (form.startDate && form.endDate && form.endDate < form.startDate) {
      setFormError("La date de fin doit suivre la date de début.");
      return;
    }
    setSubmitting(true);
    setFormError(null);
    try {
      await apiFetch<Campaign>("/api/v1/campaigns", {
        method: "POST",
        body: {
          storeId: store?.id ?? null,
          name: form.name.trim(),
          channel: form.channel || null,
          objective: form.objective.trim() || null,
          budget: form.budget ? Number(form.budget) : null,
          startDate: form.startDate || null,
          endDate: form.endDate || null,
          status: form.status,
        },
      });
      toast.success("Campagne créée", { description: form.name.trim() });
      setOpen(false);
      setForm(EMPTY_FORM);
      await list.mutate();
      await overview.mutate();
    } catch (error) {
      setFormError(messageFrom(error));
    } finally {
      setSubmitting(false);
    }
  }

  const campaigns = list.data?.content ?? [];
  const totalElements = list.data?.totalElements ?? 0;
  const totalPages = list.data?.totalPages ?? 0;

  return (
    <div>
      <PageHeader
        eyebrow="Marketing · campagnes"
        title="Campagnes."
        description="Chaque campagne relie un objectif, un budget, des contenus et des publications datées. Le statut pilote ce qui part."
        actions={
          <>
            <Button asChild variant="outline" size="sm">
              <Link href="/app/publications">
                Calendrier
                <ArrowUpRight className="size-3.5" strokeWidth={1.5} />
              </Link>
            </Button>
            <Button size="sm" onClick={() => setOpen(true)}>
              <Plus className="size-3.5" strokeWidth={1.5} />
              Nouvelle campagne
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Campagnes"
            value={overview.isLoading ? "—" : formatNumber(overview.data?.totalCampaigns ?? 0)}
            hint="toutes périodes"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Actives"
            value={overview.isLoading ? "—" : formatNumber(overview.data?.activeCampaigns ?? 0)}
            hint="en diffusion"
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Publications"
            value={overview.isLoading ? "—" : formatNumber(overview.data?.totalPublications ?? 0)}
            hint={`${formatNumber(overview.data?.scheduledPublications ?? 0)} planifiées`}
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Portée cumulée"
            value={
              overview.isLoading ? "—" : formatNumber(overview.data?.totalReach ?? 0)
            }
            hint={`${formatNumber(overview.data?.totalLikes ?? 0)} likes`}
            accent="clay"
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6">
        <Panel
          label="Registre"
          title="Toutes les campagnes"
          action={
            <span className="label">
              {formatNumber(totalElements)} entrée{totalElements === 1 ? "" : "s"}
            </span>
          }
          bodyClassName="p-0"
        >
          <div className="flex flex-col gap-3 border-b border-line p-4 sm:flex-row sm:items-end">
            <div className="relative flex-1">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 size-3.5 -translate-y-1/2 text-muted"
                strokeWidth={1.5}
              />
              <Input
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Rechercher par nom…"
                className="h-9 pl-9 text-[13px]"
                aria-label="Rechercher une campagne"
              />
            </div>
            <div className="flex items-center gap-2">
              <Funnel className="size-3.5 shrink-0 text-muted" strokeWidth={1.5} />
              <SelectField
                value={status}
                onValueChange={setStatus}
                options={STATUS_OPTIONS}
                className="h-9 w-[166px] text-[12px]"
                aria-label="Filtrer par statut"
              />
            </div>
            {store ? (
              <Chip tone="outline" className="h-9 self-end px-3">
                {store.name}
              </Chip>
            ) : null}
          </div>

          {list.error ? (
            <div className="p-4">
              <ErrorState message={messageFrom(list.error)} onRetry={() => list.mutate()} />
            </div>
          ) : list.isLoading ? (
            <TableSkeleton rows={6} columns={6} />
          ) : campaigns.length === 0 ? (
            <EmptyState
              className="border-0"
              icon={<Megaphone className="size-6" strokeWidth={1.25} />}
              title={debouncedSearch ? "Aucune campagne trouvée" : "Pas encore de campagne"}
              description={
                debouncedSearch
                  ? "Essayez un autre nom ou réinitialisez le filtre de statut."
                  : "Une campagne regroupe contenus, publications et portée. Commencez par lui donner un nom et un objectif."
              }
              action={
                <Button size="sm" onClick={() => setOpen(true)}>
                  <Plus className="size-3.5" strokeWidth={1.5} />
                  Créer une campagne
                </Button>
              }
            />
          ) : (
            <>
              <TableShell minWidth={880} className="border-0">
                <thead>
                  <tr>
                    <Th>Campagne</Th>
                    <Th>Canal</Th>
                    <Th>Statut</Th>
                    <Th>Fenêtre</Th>
                    <Th className="text-right">Budget</Th>
                    <Th className="text-right">Contenus</Th>
                    <Th className="text-right">Publications</Th>
                    <Th />
                  </tr>
                </thead>
                <tbody>
                  {campaigns.map((campaign) => (
                    <tr key={campaign.id}>
                      <Td>
                        <Link
                          href={`/app/campaigns/${campaign.id}`}
                          className="group block min-w-[180px]"
                        >
                          <span className="block text-[13px] font-medium text-ink group-hover:text-clay">
                            {campaign.name}
                          </span>
                          <span className="mt-0.5 block max-w-[260px] truncate text-[11px] text-muted">
                            {campaign.objective || "objectif non renseigné"}
                          </span>
                        </Link>
                      </Td>
                      <Td>
                        <span className="text-[12.5px] text-white/75">
                          {campaign.channel || "—"}
                        </span>
                      </Td>
                      <Td>
                        <StatusBadge status={campaign.status} />
                      </Td>
                      <Td>
                        <span className="num block text-[12.5px] text-white/90">
                          {formatDate(campaign.startDate)}
                        </span>
                        <span className="num block text-[11.5px] text-white/50">
                          → {formatDate(campaign.endDate)}
                        </span>
                      </Td>
                      <Td className="num text-right text-[12.5px] font-medium text-white/90">
                        {formatCurrency(campaign.budget)}
                      </Td>
                      <Td className="num text-right text-[12.5px] text-white/65">
                        {formatNumber(campaign.contentsCount)}
                      </Td>
                      <Td className="num text-right text-[12.5px] text-white/65">
                        {formatNumber(campaign.publicationsCount)}
                      </Td>
                      <Td>
                        <Link
                          href={`/app/campaigns/${campaign.id}`}
                          className="inline-flex size-7 items-center justify-center rounded-lg border border-line text-muted transition-colors hover:border-ink hover:text-ink"
                          aria-label={`Ouvrir ${campaign.name}`}
                        >
                          <ArrowUpRight className="size-3.5" strokeWidth={1.5} />
                        </Link>
                      </Td>
                    </tr>
                  ))}
                </tbody>
              </TableShell>
              <Pagination
                page={page}
                totalPages={totalPages}
                totalElements={totalElements}
                onPage={setPage}
                className="border-t border-line px-4"
              />
            </>
          )}
        </Panel>
      </div>

      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent
          title="Nouvelle campagne"
          description="Un nom, un objectif, une fenêtre. Le reste se remplit depuis la fiche."
        >
          <div className="space-y-5">
            <Field label="Nom" htmlFor="campaign-name" required>
              <Input
                id="campaign-name"
                value={form.name}
                onChange={(event) => update("name", event.target.value)}
                placeholder="Ramadan — Maison Safran"
                maxLength={200}
              />
            </Field>
            <div className="grid gap-5 sm:grid-cols-2">
              <Field label="Canal" htmlFor="campaign-channel">
                <SelectField
                  value={form.channel}
                  onValueChange={(value) => update("channel", value)}
                  options={CHANNEL_OPTIONS.filter((option) => option.value !== "ALL")}
                />
              </Field>
              <Field label="Statut" htmlFor="campaign-status">
                <SelectField
                  value={form.status}
                  onValueChange={(value) => update("status", value as CampaignStatus)}
                  options={STATUS_OPTIONS.filter((option) => option.value !== "ALL")}
                />
              </Field>
            </div>
            <Field label="Objectif" htmlFor="campaign-objective" hint="1000 caractères max">
              <Textarea
                id="campaign-objective"
                value={form.objective}
                onChange={(event) => update("objective", event.target.value)}
                placeholder="Installer la nouvelle collection avant le mois de Ramadan."
                maxLength={1000}
              />
            </Field>
            <div className="grid gap-5 sm:grid-cols-3">
              <Field label="Budget" htmlFor="campaign-budget" hint="TND">
                <Input
                  id="campaign-budget"
                  type="number"
                  min={0}
                  step="0.01"
                  value={form.budget}
                  onChange={(event) => update("budget", event.target.value)}
                  placeholder="0"
                  className="num"
                />
              </Field>
              <Field label="Début" htmlFor="campaign-start">
                <Input
                  id="campaign-start"
                  type="date"
                  value={form.startDate}
                  onChange={(event) => update("startDate", event.target.value)}
                  className="text-[13px]"
                />
              </Field>
              <Field label="Fin" htmlFor="campaign-end">
                <Input
                  id="campaign-end"
                  type="date"
                  value={form.endDate}
                  min={form.startDate || undefined}
                  onChange={(event) => update("endDate", event.target.value)}
                  className="text-[13px]"
                />
              </Field>
            </div>
            {store ? (
              <p className="flex items-center gap-2 text-[12px] text-white/60">
                <TriangleAlert className="size-3 text-saffron" strokeWidth={1.5} />
                Rattachement : {store.name}
              </p>
            ) : null}
            <FormError message={formError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setOpen(false)} disabled={submitting}>
                Annuler
              </Button>
              <Button onClick={createCampaign} loading={submitting}>
                Créer la campagne
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>
    </div>
  );
}
