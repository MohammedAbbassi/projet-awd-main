"use client";

import * as React from "react";
import Link from "next/link";
import useSWR from "swr";
import { toast } from "sonner";
import {
  CalendarDays,
  CircleX,
  Clock,
  Funnel,
  Plus,
  Send,
  Trash,
  TriangleAlert,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Panel, TableShell, Td, Th } from "@/components/app/panel";
import { Button } from "@/components/ui/button";
import { Field, FormError, Input, Textarea } from "@/components/ui/field";
import { SelectField } from "@/components/ui/select";
import { Dialog, DialogContent, DialogFooter } from "@/components/ui/dialog";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { StatusBadge, Chip } from "@/components/ui/badge";
import { EmptyState, ErrorState, Pagination, Skeleton, TableSkeleton } from "@/components/ui/states";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PlatformMark, platformLabel } from "@/components/ui/platform-mark";
import { apiFetch, fetcher, messageFrom, qs } from "@/lib/api";
import {
  formatCompact,
  formatDateTime,
  formatNumber,
  formatPercent,
  parseDate,
  toDateTimeInput,
  toLocalDateTimePayload,
} from "@/lib/utils";
import type {
  Campaign,
  MarketingContent,
  MarketingOverview,
  PagedResponse,
  PerformanceMetric,
  Publication,
  PublicationStatus,
  SocialAccount,
  SocialPlatform,
  SpringPage,
} from "@/lib/types";

const STATUS_OPTIONS = [
  { value: "ALL", label: "Tous les statuts" },
  { value: "DRAFT", label: "Brouillon" },
  { value: "SCHEDULED", label: "Planifiée" },
  { value: "PUBLISHED", label: "Publiée" },
  { value: "CANCELLED", label: "Annulée" },
  { value: "FAILED", label: "Échouée" },
];

const PLATFORM_OPTIONS = [
  { value: "ALL", label: "Tous les canaux" },
  { value: "INSTAGRAM", label: "Instagram" },
  { value: "FACEBOOK", label: "Facebook" },
  { value: "TIKTOK", label: "TikTok" },
  { value: "LINKEDIN", label: "LinkedIn" },
  { value: "YOUTUBE", label: "YouTube" },
  { value: "OTHER", label: "Autre" },
];

interface ScheduleForm {
  campaignId: string;
  contentId: string;
  socialAccountId: string;
  scheduledDate: string;
  caption: string;
}

const EMPTY_SCHEDULE: ScheduleForm = {
  campaignId: "",
  contentId: "",
  socialAccountId: "",
  scheduledDate: "",
  caption: "",
};

function dayKey(value: string | null): string {
  const date = parseDate(value);
  if (!date) return "sans date";
  return new Intl.DateTimeFormat("fr-FR", {
    weekday: "long",
    day: "numeric",
    month: "long",
    year: "numeric",
  }).format(date);
}

export default function PublicationsPage() {
  const [status, setStatus] = React.useState("ALL");
  const [platform, setPlatform] = React.useState("ALL");
  const [campaignId, setCampaignId] = React.useState("ALL");
  const [from, setFrom] = React.useState("");
  const [to, setTo] = React.useState("");
  const [page, setPage] = React.useState(0);
  const [view, setView] = React.useState("tableau");

  const [scheduleOpen, setScheduleOpen] = React.useState(false);
  const [scheduleForm, setScheduleForm] = React.useState<ScheduleForm>(EMPTY_SCHEDULE);
  const [savingSchedule, setSavingSchedule] = React.useState(false);
  const [scheduleError, setScheduleError] = React.useState<string | null>(null);

  const [reschedule, setReschedule] = React.useState<Publication | null>(null);
  const [rescheduleForm, setRescheduleForm] = React.useState({
    scheduledDate: "",
    socialAccountId: "",
    caption: "",
  });
  const [savingReschedule, setSavingReschedule] = React.useState(false);
  const [rescheduleError, setRescheduleError] = React.useState<string | null>(null);

  const [metricsFor, setMetricsFor] = React.useState<Publication | null>(null);
  const [metricForm, setMetricForm] = React.useState({
    reach: "",
    likes: "",
    comments: "",
    shares: "",
  });
  const [savingMetric, setSavingMetric] = React.useState(false);
  const [metricError, setMetricError] = React.useState<string | null>(null);

  const [deleting, setDeleting] = React.useState<Publication | null>(null);
  const [actionKey, setActionKey] = React.useState<string | null>(null);

  React.useEffect(() => {
    setPage(0);
  }, [status, platform, campaignId, from, to]);

  const list = useSWR<PagedResponse<Publication>>(
    `/api/v1/publications${qs({
      status: status === "ALL" ? undefined : status,
      platform: platform === "ALL" ? undefined : platform,
      campaignId: campaignId === "ALL" ? undefined : campaignId,
      from: from ? `${from}T00:00:00` : undefined,
      to: to ? `${to}T23:59:59` : undefined,
      page,
      size: 12,
      sortBy: "scheduledDate",
      direction: "asc",
    })}`,
    fetcher,
  );

  const campaigns = useSWR<SpringPage<Campaign>>(
    "/api/v1/campaigns?page=0&size=100&sortBy=name&direction=asc",
    fetcher,
  );
  const accounts = useSWR<SocialAccount[]>("/api/v1/social-accounts", fetcher);
  const overview = useSWR<MarketingOverview>("/api/v1/performance/overview", fetcher);

  const scheduleContents = useSWR<MarketingContent[]>(
    scheduleForm.campaignId
      ? `/api/v1/campaigns/${scheduleForm.campaignId}/contents`
      : null,
    fetcher,
  );

  const metrics = useSWR<PerformanceMetric[]>(
    metricsFor ? `/api/v1/publications/${metricsFor.id}/metrics` : null,
    fetcher,
  );

  const connectedAccounts = (accounts.data ?? []).filter((account) => account.connected);
  const publications = list.data?.content ?? [];
  const campaignOptions = (campaigns.data?.content ?? []).map((campaign) => ({
    value: String(campaign.id),
    label: campaign.name,
  }));

  const agenda = React.useMemo(() => {
    const groups = new Map<string, Publication[]>();
    for (const publication of publications) {
      const key = dayKey(publication.scheduledDate);
      const bucket = groups.get(key);
      if (bucket) bucket.push(publication);
      else groups.set(key, [publication]);
    }
    return Array.from(groups.entries());
  }, [publications]);

  function openSchedule() {
    setScheduleForm({
      ...EMPTY_SCHEDULE,
      campaignId: campaignId !== "ALL" ? campaignId : "",
      socialAccountId: connectedAccounts[0] ? String(connectedAccounts[0].id) : "",
    });
    setScheduleError(null);
    setScheduleOpen(true);
  }

  async function createPublication() {
    if (!scheduleForm.contentId) {
      setScheduleError("Choisissez un contenu.");
      return;
    }
    if (!scheduleForm.socialAccountId) {
      setScheduleError("Choisissez un compte social connecté.");
      return;
    }
    if (!scheduleForm.scheduledDate) {
      setScheduleError("Choisissez une date et une heure.");
      return;
    }
    setSavingSchedule(true);
    setScheduleError(null);
    try {
      await apiFetch<Publication>("/api/v1/publications", {
        method: "POST",
        body: {
          contentId: Number(scheduleForm.contentId),
          socialAccountId: Number(scheduleForm.socialAccountId),
          scheduledDate: toLocalDateTimePayload(scheduleForm.scheduledDate),
          caption: scheduleForm.caption.trim() || null,
        },
      });
      toast.success("Publication planifiée.");
      setScheduleOpen(false);
      await Promise.all([list.mutate(), overview.mutate()]);
    } catch (error) {
      setScheduleError(messageFrom(error));
    } finally {
      setSavingSchedule(false);
    }
  }

  function openReschedule(publication: Publication) {
    setReschedule(publication);
    setRescheduleForm({
      scheduledDate: toDateTimeInput(publication.scheduledDate),
      socialAccountId: String(publication.socialAccountId),
      caption: publication.caption ?? "",
    });
    setRescheduleError(null);
  }

  async function saveReschedule() {
    if (!reschedule) return;
    if (!rescheduleForm.scheduledDate) {
      setRescheduleError("Choisissez une date et une heure.");
      return;
    }
    setSavingReschedule(true);
    setRescheduleError(null);
    try {
      await apiFetch<Publication>(`/api/v1/publications/${reschedule.id}`, {
        method: "PUT",
        body: {
          scheduledDate: toLocalDateTimePayload(rescheduleForm.scheduledDate),
          socialAccountId: rescheduleForm.socialAccountId
            ? Number(rescheduleForm.socialAccountId)
            : null,
          caption: rescheduleForm.caption.trim() || null,
        },
      });
      toast.success("Publication replanifiée.");
      setReschedule(null);
      await list.mutate();
    } catch (error) {
      setRescheduleError(messageFrom(error));
    } finally {
      setSavingReschedule(false);
    }
  }

  async function publish(publication: Publication) {
    setActionKey(`publish-${publication.id}`);
    try {
      await apiFetch<Publication>(`/api/v1/publications/${publication.id}/publish`, {
        method: "POST",
      });
      toast.success("Publication envoyée.", { description: publication.contentTitle });
      await Promise.all([list.mutate(), overview.mutate()]);
    } catch (error) {
      toast.error("Publication impossible", { description: messageFrom(error) });
    } finally {
      setActionKey(null);
    }
  }

  async function cancel(publication: Publication) {
    setActionKey(`cancel-${publication.id}`);
    try {
      await apiFetch<Publication>(`/api/v1/publications/${publication.id}/cancel`, {
        method: "PATCH",
      });
      toast.success("Publication annulée.");
      await Promise.all([list.mutate(), overview.mutate()]);
    } catch (error) {
      toast.error("Annulation impossible", { description: messageFrom(error) });
    } finally {
      setActionKey(null);
    }
  }

  async function remove() {
    if (!deleting) return;
    try {
      await apiFetch<void>(`/api/v1/publications/${deleting.id}`, { method: "DELETE" });
      toast.success("Publication supprimée.");
      await Promise.all([list.mutate(), overview.mutate()]);
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    } finally {
      setDeleting(null);
    }
  }

  function openMetrics(publication: Publication) {
    setMetricsFor(publication);
    setMetricForm({ reach: "", likes: "", comments: "", shares: "" });
    setMetricError(null);
  }

  async function saveMetric() {
    if (!metricsFor) return;
    const payload = {
      reach: Number(metricForm.reach || 0),
      likes: Number(metricForm.likes || 0),
      comments: Number(metricForm.comments || 0),
      shares: Number(metricForm.shares || 0),
    };
    if ([payload.reach, payload.likes, payload.comments, payload.shares].some((value) => value < 0)) {
      setMetricError("Les valeurs doivent être positives ou nulles.");
      return;
    }
    setSavingMetric(true);
    setMetricError(null);
    try {
      await apiFetch<PerformanceMetric>(`/api/v1/publications/${metricsFor.id}/metrics`, {
        method: "POST",
        body: payload,
      });
      toast.success("Métriques enregistrées.");
      setMetricForm({ reach: "", likes: "", comments: "", shares: "" });
      await Promise.all([metrics.mutate(), list.mutate(), overview.mutate()]);
    } catch (error) {
      setMetricError(messageFrom(error));
    } finally {
      setSavingMetric(false);
    }
  }

  return (
    <div>
      <PageHeader
        eyebrow="Marketing · calendrier"
        title="Calendrier éditorial."
        description="Chaque publication porte une date, un compte et un contenu. Les métriques reviennent par canal et alimentent la performance de la campagne."
        actions={
          <>
            <Button asChild variant="outline" size="sm">
              <Link href="/app/campaigns">Campagnes</Link>
            </Button>
            <Button size="sm" onClick={openSchedule}>
              <Plus className="size-3.5" strokeWidth={1.5} />
              Planifier
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Publications"
            value={overview.isLoading ? "—" : formatNumber(overview.data?.totalPublications ?? 0)}
            hint="toutes campagnes"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Planifiées"
            value={
              overview.isLoading ? "—" : formatNumber(overview.data?.scheduledPublications ?? 0)
            }
            hint="en attente d'envoi"
            accent="saffron"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Publiées"
            value={
              overview.isLoading ? "—" : formatNumber(overview.data?.publishedPublications ?? 0)
            }
            hint="diffusées"
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Portée"
            value={overview.isLoading ? "—" : formatCompact(overview.data?.totalReach ?? 0)}
            hint={`${formatPercent(overview.data?.overallEngagementRate ?? 0)} d'engagement`}
            accent="clay"
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6">
        <Panel label="Filtres" title="Vue du calendrier" bodyClassName="p-0">
          <div className="grid gap-3 border-b border-line p-4 sm:grid-cols-2 lg:grid-cols-5">
            <SelectField
              value={campaignId}
              onValueChange={setCampaignId}
              options={[{ value: "ALL", label: "Toutes les campagnes" }, ...campaignOptions]}
              className="h-9 text-[12px]"
              aria-label="Filtrer par campagne"
            />
            <SelectField
              value={status}
              onValueChange={setStatus}
              options={STATUS_OPTIONS}
              className="h-9 text-[12px]"
              aria-label="Filtrer par statut"
            />
            <SelectField
              value={platform}
              onValueChange={setPlatform}
              options={PLATFORM_OPTIONS}
              className="h-9 text-[12px]"
              aria-label="Filtrer par canal"
            />
            <Input
              type="date"
              value={from}
              onChange={(event) => setFrom(event.target.value)}
              className="h-9 text-[13px]"
              aria-label="À partir du"
            />
            <Input
              type="date"
              value={to}
              min={from || undefined}
              onChange={(event) => setTo(event.target.value)}
              className="h-9 text-[13px]"
              aria-label="Jusqu'au"
            />
          </div>

          <Tabs value={view} onValueChange={setView} className="px-4 pt-4">
            <div className="flex flex-wrap items-center justify-between gap-4">
              <TabsList>
                <TabsTrigger value="tableau">Tableau</TabsTrigger>
                <TabsTrigger value="agenda">Agenda</TabsTrigger>
              </TabsList>
              <button
                type="button"
                onClick={() => {
                  setStatus("ALL");
                  setPlatform("ALL");
                  setCampaignId("ALL");
                  setFrom("");
                  setTo("");
                }}
                className="inline-flex items-center gap-2 text-[12px] font-medium text-muted transition-colors hover:text-ink"
              >
                <Funnel className="size-3" strokeWidth={1.5} />
                Réinitialiser
              </button>
            </div>

            <TabsContent value="tableau" className="pb-0">
              {list.error ? (
                <div className="py-4">
                  <ErrorState message={messageFrom(list.error)} onRetry={() => list.mutate()} />
                </div>
              ) : list.isLoading ? (
                <div className="-mx-4">
                  <TableSkeleton rows={6} columns={6} />
                </div>
              ) : publications.length === 0 ? (
                <EmptyState
                  className="my-6 border-0"
                  icon={<CalendarDays className="size-6" strokeWidth={1.25} />}
                  title="Aucune publication"
                  description="Planifiez un contenu sur un compte connecté, ou élargissez les filtres."
                  action={
                    <Button size="sm" onClick={openSchedule}>
                      Planifier une publication
                    </Button>
                  }
                />
              ) : (
                <div className="-mx-4">
                  <TableShell minWidth={980} className="border-0 border-t border-line">
                    <thead>
                      <tr>
                        <Th>Date</Th>
                        <Th>Contenu</Th>
                        <Th>Campagne</Th>
                        <Th>Canal</Th>
                        <Th>Statut</Th>
                        <Th className="text-right">Portée</Th>
                        <Th />
                      </tr>
                    </thead>
                    <tbody>
                      {publications.map((publication) => (
                        <tr key={publication.id}>
                          <Td className="num whitespace-nowrap text-[12px] text-ink">
                            {formatDateTime(publication.scheduledDate)}
                          </Td>
                          <Td>
                            <span className="block max-w-[240px] truncate text-[12.5px] text-ink">
                              {publication.contentTitle}
                            </span>
                            <button
                              type="button"
                              onClick={() => openMetrics(publication)}
                              className="mt-0.5 text-[11.5px] font-medium text-clay hover:underline"
                            >
                              {publication.latestMetrics
                                ? "Métriques · mettre à jour"
                                : "Métriques · saisir"}
                            </button>
                          </Td>
                          <Td>
                            <Link
                              href={`/app/campaigns/${publication.campaignId}`}
                              className="block max-w-[180px] truncate text-[12px] text-ink/75 hover:text-clay"
                            >
                              {publication.campaignName}
                            </Link>
                          </Td>
                          <Td>
                            <div className="flex items-center gap-2">
                              <PlatformMark platform={publication.platform} />
                              <span className="max-w-[140px] truncate font-sans text-[12px] text-white/65">
                                {publication.accountName}
                              </span>
                            </div>
                          </Td>
                          <Td>
                            <StatusBadge status={publication.status} />
                          </Td>
                          <Td className="num text-right text-[12.5px] font-medium text-ink">
                            {formatCompact(publication.latestMetrics?.reach ?? 0)}
                          </Td>
                          <Td>
                            <div className="flex items-center justify-end gap-1">
                              <Button
                                variant="ghost"
                                size="sm"
                                onClick={() => openReschedule(publication)}
                                aria-label="Replanifier"
                              >
                                <Clock className="size-3.5" strokeWidth={1.5} />
                              </Button>
                              {publication.status !== "PUBLISHED" &&
                              publication.status !== "CANCELLED" ? (
                                <>
                                  <Button
                                    variant="outline"
                                    size="sm"
                                    loading={actionKey === `publish-${publication.id}`}
                                    onClick={() => publish(publication)}
                                  >
                                    <Send className="size-3.5" strokeWidth={1.5} />
                                    Publier
                                  </Button>
                                  <Button
                                    variant="ghost"
                                    size="sm"
                                    loading={actionKey === `cancel-${publication.id}`}
                                    onClick={() => cancel(publication)}
                                    aria-label="Annuler"
                                  >
                                    <CircleX className="size-3.5 text-vermilion" strokeWidth={1.5} />
                                  </Button>
                                </>
                              ) : null}
                              <Button
                                variant="ghost"
                                size="sm"
                                onClick={() => setDeleting(publication)}
                                aria-label="Supprimer"
                              >
                                <Trash className="size-3.5 text-vermilion" strokeWidth={1.5} />
                              </Button>
                            </div>
                          </Td>
                        </tr>
                      ))}
                    </tbody>
                  </TableShell>
                  <Pagination
                    page={page}
                    totalPages={list.data?.totalPages ?? 0}
                    totalElements={list.data?.totalElements ?? 0}
                    onPage={setPage}
                  />
                </div>
              )}
            </TabsContent>

            <TabsContent value="agenda">
              {list.error ? (
                <div className="py-4">
                  <ErrorState message={messageFrom(list.error)} onRetry={() => list.mutate()} />
                </div>
              ) : list.isLoading ? (
                <div className="space-y-2 py-4">
                  <Skeleton className="h-24 w-full" />
                  <Skeleton className="h-24 w-full" />
                </div>
              ) : agenda.length === 0 ? (
                <EmptyState
                  className="my-6 border-0"
                  icon={<CalendarDays className="size-6" strokeWidth={1.25} />}
                  title="Agenda vide"
                  description="Les publications planifiées s'empilent ici par journée."
                />
              ) : (
                <div className="py-2">
                  {agenda.map(([day, items]) => (
                    <section key={day} className="border-b border-line py-5 last:border-0">
                      <div className="mb-3 flex items-center justify-between gap-3">
                        <h3 className="font-display text-xl capitalize text-ink">{day}</h3>
                        <Chip tone="outline">
                          {items.length} publication{items.length > 1 ? "s" : ""}
                        </Chip>
                      </div>
                      <ul className="space-y-2">
                        {items.map((publication) => (
                          <li
                            key={publication.id}
                            className="flex flex-col gap-3 rounded-xl border border-white/[0.08] bg-white/[0.03] px-4 py-3 sm:flex-row sm:items-center"
                          >
                            <span className="num w-14 shrink-0 text-[12.5px] font-medium text-clay">
                              {publication.scheduledDate
                                ? new Intl.DateTimeFormat("fr-FR", {
                                    hour: "2-digit",
                                    minute: "2-digit",
                                  }).format(new Date(publication.scheduledDate))
                                : "—"}
                            </span>
                            <PlatformMark platform={publication.platform} />
                            <div className="min-w-0 flex-1">
                              <p className="truncate text-[13px] text-ink">
                                {publication.contentTitle}
                              </p>
                              <p className="truncate font-sans text-[12px] text-white/55">
                                {publication.campaignName} · {publication.accountName}
                              </p>
                            </div>
                            <StatusBadge status={publication.status} />
                            <div className="flex items-center gap-1">
                              <Button
                                variant="ghost"
                                size="sm"
                                onClick={() => openMetrics(publication)}
                              >
                                Métriques
                              </Button>
                              <Button
                                variant="ghost"
                                size="sm"
                                onClick={() => openReschedule(publication)}
                                aria-label="Replanifier"
                              >
                                <Clock className="size-3.5" strokeWidth={1.5} />
                              </Button>
                            </div>
                          </li>
                        ))}
                      </ul>
                    </section>
                  ))}
                  <Pagination
                    page={page}
                    totalPages={list.data?.totalPages ?? 0}
                    totalElements={list.data?.totalElements ?? 0}
                    onPage={setPage}
                  />
                </div>
              )}
            </TabsContent>
          </Tabs>
        </Panel>
      </div>

      <Dialog open={scheduleOpen} onOpenChange={setScheduleOpen}>
        <DialogContent
          title="Planifier une publication"
          description="Choisissez la campagne, le contenu, le compte et l'heure d'envoi."
        >
          <div className="space-y-5">
            <Field label="Campagne" htmlFor="pub-campaign" required>
              <SelectField
                value={scheduleForm.campaignId}
                onValueChange={(value) =>
                  setScheduleForm({
                    ...scheduleForm,
                    campaignId: value,
                    contentId: "",
                  })
                }
                options={campaignOptions}
                placeholder="Choisir une campagne"
              />
            </Field>
            <Field label="Contenu" htmlFor="pub-content" required>
              {!scheduleForm.campaignId ? (
                <p className="border border-line px-3 py-2.5 text-[12px] text-muted">
                  Sélectionnez d&apos;abord une campagne.
                </p>
              ) : scheduleContents.isLoading ? (
                <Skeleton className="h-10 w-full" />
              ) : (scheduleContents.data?.length ?? 0) === 0 ? (
                <p className="border border-saffron/40 bg-saffron/[0.07] px-3 py-2.5 text-[12px] leading-relaxed text-ink">
                  Cette campagne n&apos;a pas encore de contenu.{" "}
                  <Link
                    href={`/app/campaigns/${scheduleForm.campaignId}`}
                    className="underline underline-offset-2"
                  >
                    Ajoutez-en un
                  </Link>
                  .
                </p>
              ) : (
                <SelectField
                  value={scheduleForm.contentId}
                  onValueChange={(value) =>
                    setScheduleForm({ ...scheduleForm, contentId: value })
                  }
                  options={scheduleContents.data!.map((content) => ({
                    value: String(content.id),
                    label: content.title,
                  }))}
                  placeholder="Choisir un contenu"
                />
              )}
            </Field>
            <Field label="Compte social" htmlFor="pub-account" required>
              {connectedAccounts.length === 0 ? (
                <div className="flex items-start gap-2 border border-saffron/40 bg-saffron/[0.07] px-3 py-2.5 text-[12px] leading-relaxed text-ink">
                  <TriangleAlert className="mt-0.5 size-3.5 shrink-0 text-saffron" strokeWidth={1.5} />
                  <span>
                    Aucun compte connecté.{" "}
                    <Link href="/app/accounts" className="underline underline-offset-2">
                      Connecter un canal
                    </Link>
                    .
                  </span>
                </div>
              ) : (
                <SelectField
                  value={scheduleForm.socialAccountId}
                  onValueChange={(value) =>
                    setScheduleForm({ ...scheduleForm, socialAccountId: value })
                  }
                  options={connectedAccounts.map((account) => ({
                    value: String(account.id),
                    label: `${platformLabel(account.platform)} · ${account.accountName}`,
                  }))}
                  placeholder="Choisir un compte"
                />
              )}
            </Field>
            <Field label="Date et heure" htmlFor="pub-date" required>
              <Input
                id="pub-date"
                type="datetime-local"
                value={scheduleForm.scheduledDate}
                onChange={(event) =>
                  setScheduleForm({ ...scheduleForm, scheduledDate: event.target.value })
                }
                className="text-[13px]"
              />
            </Field>
            <Field label="Légende" htmlFor="pub-caption" hint="optionnel">
              <Textarea
                id="pub-caption"
                value={scheduleForm.caption}
                onChange={(event) =>
                  setScheduleForm({ ...scheduleForm, caption: event.target.value })
                }
                maxLength={2000}
              />
            </Field>
            <FormError message={scheduleError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setScheduleOpen(false)} disabled={savingSchedule}>
                Annuler
              </Button>
              <Button
                onClick={createPublication}
                loading={savingSchedule}
                disabled={connectedAccounts.length === 0}
              >
                Planifier
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(reschedule)}
        onOpenChange={(value) => {
          if (!value) setReschedule(null);
        }}
      >
        <DialogContent
          title="Replanifier"
          description={reschedule?.contentTitle ?? "Publication"}
        >
          <div className="space-y-5">
            <Field label="Date et heure" htmlFor="replan-date" required>
              <Input
                id="replan-date"
                type="datetime-local"
                value={rescheduleForm.scheduledDate}
                onChange={(event) =>
                  setRescheduleForm({ ...rescheduleForm, scheduledDate: event.target.value })
                }
                className="text-[13px]"
              />
            </Field>
            <Field label="Compte social" htmlFor="replan-account">
              <SelectField
                value={rescheduleForm.socialAccountId}
                onValueChange={(value) =>
                  setRescheduleForm({ ...rescheduleForm, socialAccountId: value })
                }
                options={connectedAccounts.map((account) => ({
                  value: String(account.id),
                  label: `${platformLabel(account.platform)} · ${account.accountName}`,
                }))}
                placeholder="Conserver le compte"
              />
            </Field>
            <Field label="Légende" htmlFor="replan-caption">
              <Textarea
                id="replan-caption"
                value={rescheduleForm.caption}
                onChange={(event) =>
                  setRescheduleForm({ ...rescheduleForm, caption: event.target.value })
                }
                maxLength={2000}
              />
            </Field>
            <FormError message={rescheduleError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setReschedule(null)} disabled={savingReschedule}>
                Annuler
              </Button>
              <Button onClick={saveReschedule} loading={savingReschedule}>
                Enregistrer
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(metricsFor)}
        onOpenChange={(value) => {
          if (!value) setMetricsFor(null);
        }}
      >
        <DialogContent
          title="Métriques de publication"
          description={metricsFor ? `${metricsFor.contentTitle} · ${platformLabel(metricsFor.platform)}` : ""}
        >
          <div className="space-y-5">
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {[
                { key: "reach" as const, label: "Portée" },
                { key: "likes" as const, label: "Likes" },
                { key: "comments" as const, label: "Commentaires" },
                { key: "shares" as const, label: "Partages" },
              ].map((field) => (
                <Field key={field.key} label={field.label} htmlFor={`metric-${field.key}`}>
                  <Input
                    id={`metric-${field.key}`}
                    type="number"
                    min={0}
                    value={metricForm[field.key]}
                    onChange={(event) =>
                      setMetricForm({ ...metricForm, [field.key]: event.target.value })
                    }
                    placeholder="0"
                    className="num text-[13px]"
                  />
                </Field>
              ))}
            </div>
            <FormError message={metricError} />
            <Button onClick={saveMetric} loading={savingMetric} className="w-full">
              Enregistrer le relevé
            </Button>

            <div className="border-t border-line pt-4">
              <p className="label mb-2">Historique</p>
              {metrics.isLoading ? (
                <Skeleton className="h-16 w-full" />
              ) : (metrics.data?.length ?? 0) === 0 ? (
                <p className="text-[12px] text-muted">Aucun relevé pour cette publication.</p>
              ) : (
                <ul className="max-h-48 space-y-2 overflow-y-auto">
                  {metrics.data!.map((metric) => (
                    <li
                      key={metric.id}
                      className="flex items-center justify-between gap-3 border border-line px-3 py-2"
                    >
                      <span className="num text-[11.5px] text-white/55">
                        {formatDateTime(metric.recordedAt)}
                      </span>
                      <span className="num text-[12px] text-ink">
                        {formatCompact(metric.reach)} · {formatCompact(metric.likes)} ·{" "}
                        {formatCompact(metric.comments)} · {formatCompact(metric.shares)}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </div>
          </div>
        </DialogContent>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deleting)}
        onOpenChange={(value) => {
          if (!value) setDeleting(null);
        }}
        title="Supprimer la publication ?"
        description={`« ${deleting?.contentTitle ?? ""} » sera retirée du calendrier.`}
        confirmLabel="Supprimer"
        onConfirm={remove}
      />
    </div>
  );
}
