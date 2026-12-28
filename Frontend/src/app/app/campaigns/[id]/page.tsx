"use client";

import * as React from "react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import useSWR from "swr";
import { toast } from "sonner";
import {
  ArrowLeft,
  ArrowUpRight,
  CalendarDays,
  CircleX,
  Megaphone,
  Pencil,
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
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/states";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PlatformMark, platformLabel } from "@/components/ui/platform-mark";
import { apiFetch, fetcher, messageFrom } from "@/lib/api";
import {
  formatCompact,
  formatCurrency,
  formatDate,
  formatDateTime,
  formatNumber,
  formatPercent,
  toDateInput,
  toDateTimeInput,
  toLocalDateTimePayload,
  titleCase,
} from "@/lib/utils";
import type {
  Campaign,
  CampaignPerformance,
  CampaignStatus,
  ContentType,
  MarketingContent,
  Publication,
  SocialAccount,
  SocialPlatform,
} from "@/lib/types";

const STATUS_OPTIONS = [
  { value: "DRAFT", label: "Brouillon" },
  { value: "ACTIVE", label: "Active" },
  { value: "PAUSED", label: "En pause" },
  { value: "COMPLETED", label: "Terminée" },
  { value: "CANCELLED", label: "Annulée" },
];

const CHANNEL_OPTIONS = [
  { value: "Instagram", label: "Instagram" },
  { value: "Facebook", label: "Facebook" },
  { value: "TikTok", label: "TikTok" },
  { value: "LinkedIn", label: "LinkedIn" },
  { value: "Multicanal", label: "Multicanal" },
];

const CONTENT_TYPES: { value: ContentType; label: string }[] = [
  { value: "POST", label: "Post" },
  { value: "IMAGE", label: "Image" },
  { value: "STORY", label: "Story" },
  { value: "REEL", label: "Reel" },
  { value: "VIDEO", label: "Vidéo" },
  { value: "CAROUSEL", label: "Carrousel" },
  { value: "ARTICLE", label: "Article" },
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

interface ContentForm {
  title: string;
  description: string;
  mediaUrl: string;
  contentType: ContentType;
}

const EMPTY_CONTENT: ContentForm = {
  title: "",
  description: "",
  mediaUrl: "",
  contentType: "POST",
};

export default function CampaignDetailPage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();
  const id = Number(params.id);

  const campaign = useSWR<Campaign>(Number.isFinite(id) ? `/api/v1/campaigns/${id}` : null, fetcher);
  const performance = useSWR<CampaignPerformance>(
    Number.isFinite(id) ? `/api/v1/campaigns/${id}/performance` : null,
    fetcher,
  );
  const contents = useSWR<MarketingContent[]>(
    Number.isFinite(id) ? `/api/v1/campaigns/${id}/contents` : null,
    fetcher,
  );
  const posts = useSWR<Publication[]>(
    Number.isFinite(id) ? `/api/v1/campaigns/${id}/posts` : null,
    fetcher,
  );
  const accounts = useSWR<SocialAccount[]>("/api/v1/social-accounts", fetcher);

  const [tab, setTab] = React.useState("apercu");
  const [editOpen, setEditOpen] = React.useState(false);
  const [campaignForm, setCampaignForm] = React.useState<CampaignForm | null>(null);
  const [savingCampaign, setSavingCampaign] = React.useState(false);
  const [campaignError, setCampaignError] = React.useState<string | null>(null);

  const [contentOpen, setContentOpen] = React.useState(false);
  const [editingContent, setEditingContent] = React.useState<MarketingContent | null>(null);
  const [contentForm, setContentForm] = React.useState<ContentForm>(EMPTY_CONTENT);
  const [savingContent, setSavingContent] = React.useState(false);
  const [contentError, setContentError] = React.useState<string | null>(null);
  const [deletingContent, setDeletingContent] = React.useState<MarketingContent | null>(null);

  const [scheduleOpen, setScheduleOpen] = React.useState(false);
  const [scheduleForm, setScheduleForm] = React.useState({
    contentId: "",
    socialAccountId: "",
    scheduledDate: "",
    caption: "",
  });
  const [scheduling, setScheduling] = React.useState(false);
  const [scheduleError, setScheduleError] = React.useState<string | null>(null);
  const [deletingPost, setDeletingPost] = React.useState<Publication | null>(null);
  const [actionKey, setActionKey] = React.useState<string | null>(null);
  const [deleteCampaignOpen, setDeleteCampaignOpen] = React.useState(false);

  React.useEffect(() => {
    const data = campaign.data;
    if (!data) return;
    setCampaignForm({
      name: data.name,
      channel: data.channel ?? "",
      objective: data.objective ?? "",
      budget: data.budget !== null && data.budget !== undefined ? String(data.budget) : "",
      startDate: toDateInput(data.startDate),
      endDate: toDateInput(data.endDate),
      status: data.status,
    });
  }, [campaign.data]);

  const connectedAccounts = (accounts.data ?? []).filter((account) => account.connected);

  async function refreshAll() {
    await Promise.all([
      campaign.mutate(),
      performance.mutate(),
      contents.mutate(),
      posts.mutate(),
    ]);
  }

  async function saveCampaign() {
    if (!campaignForm) return;
    if (!campaignForm.name.trim()) {
      setCampaignError("Le nom est obligatoire.");
      return;
    }
    if (
      campaignForm.startDate &&
      campaignForm.endDate &&
      campaignForm.endDate < campaignForm.startDate
    ) {
      setCampaignError("La date de fin doit suivre la date de début.");
      return;
    }
    setSavingCampaign(true);
    setCampaignError(null);
    try {
      await apiFetch<Campaign>(`/api/v1/campaigns/${id}`, {
        method: "PUT",
        body: {
          storeId: campaign.data?.storeId ?? null,
          name: campaignForm.name.trim(),
          channel: campaignForm.channel || null,
          objective: campaignForm.objective.trim() || null,
          budget: campaignForm.budget ? Number(campaignForm.budget) : null,
          startDate: campaignForm.startDate || null,
          endDate: campaignForm.endDate || null,
          status: campaignForm.status,
        },
      });
      toast.success("Campagne mise à jour.");
      setEditOpen(false);
      await refreshAll();
    } catch (error) {
      setCampaignError(messageFrom(error));
    } finally {
      setSavingCampaign(false);
    }
  }

  async function changeStatus(status: CampaignStatus) {
    setActionKey(`status-${status}`);
    try {
      await apiFetch<Campaign>(`/api/v1/campaigns/${id}/status`, {
        method: "PATCH",
        body: { status },
      });
      toast.success("Statut mis à jour", { description: titleCase(status) });
      await refreshAll();
    } catch (error) {
      toast.error("Statut non modifié", { description: messageFrom(error) });
    } finally {
      setActionKey(null);
    }
  }

  function openContentCreate() {
    setEditingContent(null);
    setContentForm(EMPTY_CONTENT);
    setContentError(null);
    setContentOpen(true);
  }

  function openContentEdit(content: MarketingContent) {
    setEditingContent(content);
    setContentForm({
      title: content.title,
      description: content.description ?? "",
      mediaUrl: content.mediaUrl ?? "",
      contentType: content.contentType ?? "POST",
    });
    setContentError(null);
    setContentOpen(true);
  }

  async function saveContent() {
    if (!contentForm.title.trim()) {
      setContentError("Le titre est obligatoire.");
      return;
    }
    if (contentForm.mediaUrl && !/^https?:\/\/\S+$/.test(contentForm.mediaUrl)) {
      setContentError("L'URL média doit commencer par http:// ou https://.");
      return;
    }
    setSavingContent(true);
    setContentError(null);
    try {
      const body = {
        title: contentForm.title.trim(),
        description: contentForm.description.trim() || null,
        mediaUrl: contentForm.mediaUrl.trim() || null,
        contentType: contentForm.contentType,
      };
      if (editingContent) {
        await apiFetch<MarketingContent>(`/api/v1/contents/${editingContent.id}`, {
          method: "PUT",
          body,
        });
        toast.success("Contenu mis à jour.");
      } else {
        await apiFetch<MarketingContent>(`/api/v1/campaigns/${id}/contents`, {
          method: "POST",
          body,
        });
        toast.success("Contenu ajouté.");
      }
      setContentOpen(false);
      await Promise.all([contents.mutate(), campaign.mutate()]);
    } catch (error) {
      setContentError(messageFrom(error));
    } finally {
      setSavingContent(false);
    }
  }

  async function removeContent() {
    if (!deletingContent) return;
    try {
      await apiFetch<void>(`/api/v1/contents/${deletingContent.id}`, { method: "DELETE" });
      toast.success("Contenu supprimé.");
      await Promise.all([contents.mutate(), campaign.mutate(), posts.mutate()]);
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    } finally {
      setDeletingContent(null);
    }
  }

  function openSchedule() {
    setScheduleForm({
      contentId: contents.data?.[0] ? String(contents.data[0].id) : "",
      socialAccountId: connectedAccounts[0] ? String(connectedAccounts[0].id) : "",
      scheduledDate: "",
      caption: "",
    });
    setScheduleError(null);
    setScheduleOpen(true);
  }

  async function schedulePost() {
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
    setScheduling(true);
    setScheduleError(null);
    try {
      await apiFetch<Publication>(`/api/v1/campaigns/${id}/posts`, {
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
      await Promise.all([posts.mutate(), campaign.mutate(), performance.mutate()]);
    } catch (error) {
      setScheduleError(messageFrom(error));
    } finally {
      setScheduling(false);
    }
  }

  async function publishPost(publication: Publication) {
    setActionKey(`publish-${publication.id}`);
    try {
      await apiFetch<Publication>(`/api/v1/publications/${publication.id}/publish`, {
        method: "POST",
      });
      toast.success("Publication envoyée.", { description: publication.contentTitle });
      await Promise.all([posts.mutate(), performance.mutate()]);
    } catch (error) {
      toast.error("Publication impossible", { description: messageFrom(error) });
    } finally {
      setActionKey(null);
    }
  }

  async function cancelPost(publication: Publication) {
    setActionKey(`cancel-${publication.id}`);
    try {
      await apiFetch<Publication>(`/api/v1/publications/${publication.id}/cancel`, {
        method: "PATCH",
      });
      toast.success("Publication annulée.");
      await Promise.all([posts.mutate(), performance.mutate()]);
    } catch (error) {
      toast.error("Annulation impossible", { description: messageFrom(error) });
    } finally {
      setActionKey(null);
    }
  }

  async function removePost() {
    if (!deletingPost) return;
    try {
      await apiFetch<void>(`/api/v1/publications/${deletingPost.id}`, { method: "DELETE" });
      toast.success("Publication supprimée.");
      await Promise.all([posts.mutate(), campaign.mutate(), performance.mutate()]);
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    } finally {
      setDeletingPost(null);
    }
  }

  async function removeCampaign() {
    try {
      await apiFetch<void>(`/api/v1/campaigns/${id}`, { method: "DELETE" });
      toast.success("Campagne supprimée.");
      router.replace("/app/campaigns");
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
      setDeleteCampaignOpen(false);
    }
  }

  if (campaign.isLoading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-24 w-full" />
        <div className="grid grid-cols-4 gap-px border border-line bg-line">
          {Array.from({ length: 4 }).map((_, index) => (
            <Skeleton key={index} className="h-28 w-full" />
          ))}
        </div>
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  if (campaign.error || !campaign.data) {
    return (
      <div className="space-y-6">
        <Link
          href="/app/campaigns"
          className="inline-flex items-center gap-2 text-[12px] font-medium text-muted transition-colors hover:text-ink"
        >
          <ArrowLeft className="size-3" strokeWidth={1.5} />
          Campagnes
        </Link>
        <ErrorState
          message={campaign.error ? messageFrom(campaign.error) : "Campagne introuvable."}
          onRetry={() => campaign.mutate()}
        />
      </div>
    );
  }

  const data = campaign.data;
  const perf = performance.data;
  const contentList = contents.data ?? [];
  const postList = posts.data ?? [];

  return (
    <div>
      <Link
        href="/app/campaigns"
        className="mb-5 inline-flex items-center gap-2 text-[12px] font-medium text-muted transition-colors hover:text-ink"
      >
        <ArrowLeft className="size-3" strokeWidth={1.5} />
        Campagnes
      </Link>

      <PageHeader
        eyebrow={`Campagne #${data.id}`}
        title={data.name}
        description={data.objective || "Aucun objectif renseigné pour cette campagne."}
        meta={
          <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
            <StatusBadge status={data.status} />
            <span className="text-[12.5px] text-white/65">
              Canal · {data.channel || "Multi"}
            </span>
            <span className="num text-[12.5px] text-white/65">
              {formatDate(data.startDate)} → {formatDate(data.endDate)}
            </span>
            <span className="num text-[12.5px] text-white/65">
              Budget · <span className="font-medium text-white/90">{formatCurrency(data.budget)}</span>
            </span>
            <span className="text-[12.5px] text-white/65">
              Propriétaire · {data.ownerEmail}
            </span>
          </div>
        }
        actions={
          <>
            <Button variant="outline" size="sm" onClick={() => setEditOpen(true)}>
              <Pencil className="size-3.5" strokeWidth={1.5} />
              Modifier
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
            value={perf ? formatNumber(perf.totalPublications) : "—"}
            hint={`${perf ? formatNumber(perf.publishedCount) : 0} publiées`}
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Portée"
            value={perf ? formatCompact(perf.totalReach) : "—"}
            hint={`${formatCompact(perf?.totalLikes ?? 0)} likes`}
            accent="clay"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Engagement"
            value={perf ? formatPercent(perf.overallEngagementRate) : "—"}
            hint={`${formatCompact(perf?.totalComments ?? 0)} commentaires`}
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Planifiées"
            value={perf ? formatNumber(perf.scheduledCount) : "—"}
            hint={`${formatNumber(perf?.cancelledCount ?? 0)} annulées`}
            accent={perf && perf.cancelledCount > 0 ? "vermilion" : "ink"}
          />
        </StatCell>
      </StatGrid>

      <Tabs value={tab} onValueChange={setTab} className="mt-8">
        <TabsList>
          <TabsTrigger value="apercu">Aperçu</TabsTrigger>
          <TabsTrigger value="contenus" count={contentList.length}>
            Contenus
          </TabsTrigger>
          <TabsTrigger value="publications" count={postList.length}>
            Publications
          </TabsTrigger>
          <TabsTrigger value="reglages">Réglages</TabsTrigger>
        </TabsList>

        <TabsContent value="apercu" className="pt-6">
          <div className="grid grid-cols-12 gap-6">
            <div className="col-span-12 xl:col-span-7">
              <Panel label="Répartition" title="Performance par canal" bodyClassName="p-4">
                {performance.error ? (
                  <ErrorState
                    message={messageFrom(performance.error)}
                    onRetry={() => performance.mutate()}
                  />
                ) : performance.isLoading ? (
                  <div className="space-y-3">
                    <Skeleton className="h-8 w-full" />
                    <Skeleton className="h-8 w-full" />
                  </div>
                ) : (perf?.platformBreakdown?.length ?? 0) === 0 ? (
                  <EmptyState
                    className="border-0"
                    title="Aucune donnée de performance"
                    description="Enregistrez des métriques sur une publication publiée pour alimenter ce panneau."
                  />
                ) : (
                  <div className="space-y-5">
                    {perf?.platformBreakdown.map((platform) => (
                      <div key={platform.platform}>
                        <div className="mb-2 flex items-center justify-between gap-3">
                          <PlatformMark platform={platform.platform} withLabel />
                          <span className="num text-[12px] text-white/60">
                            {formatCompact(platform.totalReach)} de portée ·{" "}
                            {formatPercent(platform.engagementRate)}
                          </span>
                        </div>
                        <div className="h-1 w-full bg-bone-2">
                          <div
                            className="h-full bg-clay transition-[width] duration-700"
                            style={{
                              width: `${
                                perf.totalReach > 0
                                  ? Math.max(
                                      1,
                                      (platform.totalReach / perf.totalReach) * 100,
                                    )
                                  : 0
                              }%`,
                            }}
                          />
                        </div>
                        <div className="mt-2 flex gap-4 text-[12px] tabular-nums text-white/55">
                          <span>{formatNumber(platform.publicationsCount)} publications</span>
                          <span>{formatNumber(platform.totalLikes)} likes</span>
                          <span>{formatNumber(platform.totalComments)} commentaires</span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </Panel>
            </div>

            <div className="col-span-12 space-y-6 xl:col-span-5">
              <Panel
                label="Prochaines"
                title="Publications à venir"
                bodyClassName="p-0"
                action={
                  <Button variant="ghost" size="sm" onClick={() => setTab("publications")}>
                    Tout voir
                  </Button>
                }
              >
                {postList.length === 0 ? (
                  <EmptyState
                    className="border-0"
                    icon={<CalendarDays className="size-6" strokeWidth={1.25} />}
                    title="Rien de planifié"
                    description="Ajoutez un contenu, puis planifiez-le sur un compte connecté."
                    action={
                      <Button size="sm" onClick={openSchedule}>
                        Planifier
                      </Button>
                    }
                  />
                ) : (
                  <ul className="divide-y divide-line">
                    {postList.slice(0, 4).map((publication) => (
                      <li key={publication.id} className="flex items-start gap-3 px-4 py-3">
                        <PlatformMark platform={publication.platform} />
                        <div className="min-w-0 flex-1">
                          <p className="truncate text-[12.5px] text-ink">
                            {publication.contentTitle}
                          </p>
                          <p className="num mt-0.5 text-[11.5px] text-white/55">
                            {formatDateTime(publication.scheduledDate)}
                          </p>
                        </div>
                        <StatusBadge status={publication.status} />
                      </li>
                    ))}
                  </ul>
                )}
              </Panel>

              <Panel label="Statut" title="Piloter la campagne" bodyClassName="p-4">
                <p className="mb-3 text-[12px] leading-relaxed text-muted">
                  Le statut contrôle la visibilité de la campagne dans le registre. Une
                  campagne annulée reste consultable.
                </p>
                <div className="grid grid-cols-2 gap-2">
                  {STATUS_OPTIONS.map((option) => (
                    <Button
                      key={option.value}
                      variant={data.status === option.value ? "solid" : "outline"}
                      size="sm"
                      loading={actionKey === `status-${option.value}`}
                      disabled={data.status === option.value}
                      onClick={() => changeStatus(option.value as CampaignStatus)}
                    >
                      {option.label}
                    </Button>
                  ))}
                </div>
              </Panel>
            </div>
          </div>
        </TabsContent>

        <TabsContent value="contenus" className="pt-6">
          <Panel
            label="Bibliothèque"
            title="Contenus de la campagne"
            bodyClassName="p-0"
            action={
              <Button size="sm" onClick={openContentCreate}>
                <Plus className="size-3.5" strokeWidth={1.5} />
                Nouveau contenu
              </Button>
            }
          >
            {contents.error ? (
              <div className="p-4">
                <ErrorState message={messageFrom(contents.error)} onRetry={() => contents.mutate()} />
              </div>
            ) : contents.isLoading ? (
              <div className="space-y-2 p-4">
                <Skeleton className="h-12 w-full" />
                <Skeleton className="h-12 w-full" />
              </div>
            ) : contentList.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Megaphone className="size-6" strokeWidth={1.25} />}
                title="Aucun contenu"
                description="Un contenu porte un titre, une description, un visuel et un type. Il peut ensuite être planifié plusieurs fois."
                action={
                  <Button size="sm" onClick={openContentCreate}>
                    Ajouter un contenu
                  </Button>
                }
              />
            ) : (
              <TableShell minWidth={720} className="border-0">
                <thead>
                  <tr>
                    <Th>Titre</Th>
                    <Th>Type</Th>
                    <Th>Visuel</Th>
                    <Th>Créé</Th>
                    <Th />
                  </tr>
                </thead>
                <tbody>
                  {contentList.map((content) => (
                    <tr key={content.id}>
                      <Td>
                        <span className="block max-w-[320px] truncate text-[13px] text-ink">
                          {content.title}
                        </span>
                        <span className="block max-w-[320px] truncate text-[11px] text-muted">
                          {content.description || "sans description"}
                        </span>
                      </Td>
                      <Td>
                        <Chip tone="outline">{titleCase(content.contentType ?? "POST")}</Chip>
                      </Td>
                      <Td>
                        {content.mediaUrl ? (
                          <a
                            href={content.mediaUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-flex items-center gap-1 text-[12px] font-medium text-clay hover:underline"
                          >
                            Ouvrir
                            <ArrowUpRight className="size-3" strokeWidth={1.5} />
                          </a>
                        ) : (
                          <span className="text-[12px] text-muted">—</span>
                        )}
                      </Td>
                      <Td className="num text-[12px] text-muted">
                        {formatDate(content.createdAt)}
                      </Td>
                      <Td>
                        <div className="flex items-center justify-end gap-1">
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={() => openContentEdit(content)}
                          >
                            <Pencil className="size-3.5" strokeWidth={1.5} />
                          </Button>
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={() => setDeletingContent(content)}
                            aria-label={`Supprimer ${content.title}`}
                          >
                            <Trash className="size-3.5 text-vermilion" strokeWidth={1.5} />
                          </Button>
                        </div>
                      </Td>
                    </tr>
                  ))}
                </tbody>
              </TableShell>
            )}
          </Panel>
        </TabsContent>

        <TabsContent value="publications" className="pt-6">
          <Panel
            label="Calendrier"
            title="Publications de la campagne"
            bodyClassName="p-0"
            action={
              <Button size="sm" onClick={openSchedule} disabled={contentList.length === 0}>
                <Plus className="size-3.5" strokeWidth={1.5} />
                Planifier
              </Button>
            }
          >
            {posts.error ? (
              <div className="p-4">
                <ErrorState message={messageFrom(posts.error)} onRetry={() => posts.mutate()} />
              </div>
            ) : posts.isLoading ? (
              <div className="space-y-2 p-4">
                <Skeleton className="h-12 w-full" />
                <Skeleton className="h-12 w-full" />
              </div>
            ) : postList.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<CalendarDays className="size-6" strokeWidth={1.25} />}
                title="Aucune publication"
                description={
                  contentList.length === 0
                    ? "Ajoutez d'abord un contenu à la campagne."
                    : "Choisissez un contenu et un compte social pour fixer une date d'envoi."
                }
                action={
                  contentList.length > 0 ? (
                    <Button size="sm" onClick={openSchedule}>
                      Planifier une publication
                    </Button>
                  ) : (
                    <Button size="sm" variant="outline" onClick={() => setTab("contenus")}>
                      Créer un contenu
                    </Button>
                  )
                }
              />
            ) : (
              <TableShell minWidth={860} className="border-0">
                <thead>
                  <tr>
                    <Th>Date</Th>
                    <Th>Contenu</Th>
                    <Th>Canal</Th>
                    <Th>Compte</Th>
                    <Th>Statut</Th>
                    <Th />
                  </tr>
                </thead>
                <tbody>
                  {postList.map((publication) => (
                    <tr key={publication.id}>
                      <Td className="num whitespace-nowrap text-[12px] text-ink">
                        {formatDateTime(publication.scheduledDate)}
                      </Td>
                      <Td>
                        <span className="block max-w-[240px] truncate text-[12.5px] text-ink">
                          {publication.contentTitle}
                        </span>
                        <span className="block text-[11.5px] text-white/55">
                          {publication.caption ? "Légende définie" : "Sans légende"}
                        </span>
                      </Td>
                      <Td>
                        <PlatformMark platform={publication.platform} withLabel />
                      </Td>
                      <Td className="text-[12px] text-muted">{publication.accountName}</Td>
                      <Td>
                        <StatusBadge status={publication.status} />
                      </Td>
                      <Td>
                        <div className="flex items-center justify-end gap-1">
                          {publication.status !== "PUBLISHED" &&
                          publication.status !== "CANCELLED" ? (
                            <>
                              <Button
                                variant="outline"
                                size="sm"
                                loading={actionKey === `publish-${publication.id}`}
                                onClick={() => publishPost(publication)}
                              >
                                <Send className="size-3.5" strokeWidth={1.5} />
                                Publier
                              </Button>
                              <Button
                                variant="ghost"
                                size="sm"
                                loading={actionKey === `cancel-${publication.id}`}
                                onClick={() => cancelPost(publication)}
                                aria-label="Annuler la publication"
                              >
                                <CircleX className="size-3.5 text-vermilion" strokeWidth={1.5} />
                              </Button>
                            </>
                          ) : null}
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={() => setDeletingPost(publication)}
                            aria-label="Supprimer la publication"
                          >
                            <Trash className="size-3.5 text-vermilion" strokeWidth={1.5} />
                          </Button>
                        </div>
                      </Td>
                    </tr>
                  ))}
                </tbody>
              </TableShell>
            )}
          </Panel>
        </TabsContent>

        <TabsContent value="reglages" className="pt-6">
          <div className="grid grid-cols-12 gap-6">
            <div className="col-span-12 xl:col-span-8">
              <Panel label="Identité" title="Modifier la campagne" bodyClassName="p-5">
                {campaignForm ? (
                  <div className="space-y-5">
                    <Field label="Nom" htmlFor="detail-name" required>
                      <Input
                        id="detail-name"
                        value={campaignForm.name}
                        onChange={(event) =>
                          setCampaignForm({ ...campaignForm, name: event.target.value })
                        }
                        maxLength={200}
                      />
                    </Field>
                    <div className="grid gap-5 sm:grid-cols-2">
                      <Field label="Canal" htmlFor="detail-channel">
                        <SelectField
                          value={campaignForm.channel}
                          onValueChange={(value) =>
                            setCampaignForm({ ...campaignForm, channel: value })
                          }
                          options={CHANNEL_OPTIONS}
                        />
                      </Field>
                      <Field label="Statut" htmlFor="detail-status">
                        <SelectField
                          value={campaignForm.status}
                          onValueChange={(value) =>
                            setCampaignForm({
                              ...campaignForm,
                              status: value as CampaignStatus,
                            })
                          }
                          options={STATUS_OPTIONS}
                        />
                      </Field>
                    </div>
                    <Field label="Objectif" htmlFor="detail-objective">
                      <Textarea
                        id="detail-objective"
                        value={campaignForm.objective}
                        onChange={(event) =>
                          setCampaignForm({ ...campaignForm, objective: event.target.value })
                        }
                        maxLength={1000}
                      />
                    </Field>
                    <div className="grid gap-5 sm:grid-cols-3">
                      <Field label="Budget" htmlFor="detail-budget" hint="TND">
                        <Input
                          id="detail-budget"
                          type="number"
                          min={0}
                          step="0.01"
                          value={campaignForm.budget}
                          onChange={(event) =>
                            setCampaignForm({ ...campaignForm, budget: event.target.value })
                          }
                          className="num"
                        />
                      </Field>
                      <Field label="Début" htmlFor="detail-start">
                        <Input
                          id="detail-start"
                          type="date"
                          value={campaignForm.startDate}
                          onChange={(event) =>
                            setCampaignForm({ ...campaignForm, startDate: event.target.value })
                          }
                          className="font-sans text-[13px]"
                        />
                      </Field>
                      <Field label="Fin" htmlFor="detail-end">
                        <Input
                          id="detail-end"
                          type="date"
                          value={campaignForm.endDate}
                          min={campaignForm.startDate || undefined}
                          onChange={(event) =>
                            setCampaignForm({ ...campaignForm, endDate: event.target.value })
                          }
                          className="font-sans text-[13px]"
                        />
                      </Field>
                    </div>
                    <FormError message={campaignError} />
                    <div className="flex justify-end gap-2 border-t border-line pt-4">
                      <Button
                        variant="ghost"
                        onClick={() => {
                          setCampaignForm(null);
                          setCampaignError(null);
                        }}
                      >
                        Réinitialiser
                      </Button>
                      <Button onClick={saveCampaign} loading={savingCampaign}>
                        Enregistrer
                      </Button>
                    </div>
                  </div>
                ) : (
                  <Skeleton className="h-64 w-full" />
                )}
              </Panel>
            </div>

            <div className="col-span-12 space-y-6 xl:col-span-4">
              <Panel label="Métadonnées" title="Traçabilité" bodyClassName="p-4">
                <dl className="space-y-3 text-[12px]">
                  {[
                    { label: "Identifiant", value: `#${data.id}` },
                    { label: "Boutique", value: data.storeId ? `#${data.storeId}` : "non rattachée" },
                    { label: "Propriétaire", value: data.ownerEmail },
                    { label: "Créée", value: formatDate(data.createdAt) },
                    { label: "Mise à jour", value: formatDate(data.updatedAt) },
                  ].map((row) => (
                    <div key={row.label} className="flex justify-between gap-3 border-b border-line pb-2.5 last:border-0 last:pb-0">
                      <dt className="text-muted">{row.label}</dt>
                      <dd className="text-right text-ink">{row.value}</dd>
                    </div>
                  ))}
                </dl>
              </Panel>

              <Panel label="Zone sensible" title="Supprimer la campagne" bodyClassName="p-4">
                <p className="text-[12px] leading-relaxed text-muted">
                  La suppression retire la campagne du registre. Les contenus et
                  publications liés ne sont plus accessibles depuis cette fiche.
                </p>
                <Button
                  variant="danger"
                  className="mt-4 w-full"
                  onClick={() => setDeleteCampaignOpen(true)}
                >
                  <Trash className="size-3.5" strokeWidth={1.5} />
                  Supprimer la campagne
                </Button>
              </Panel>
            </div>
          </div>
        </TabsContent>
      </Tabs>

      <Dialog open={editOpen} onOpenChange={setEditOpen}>
        <DialogContent
          title="Modifier la campagne"
          description="Les changements sont écrits immédiatement dans le service marketing."
        >
          {campaignForm ? (
            <div className="space-y-5">
              <Field label="Nom" htmlFor="modal-name" required>
                <Input
                  id="modal-name"
                  value={campaignForm.name}
                  onChange={(event) =>
                    setCampaignForm({ ...campaignForm, name: event.target.value })
                  }
                  maxLength={200}
                />
              </Field>
              <div className="grid gap-5 sm:grid-cols-2">
                <Field label="Canal" htmlFor="modal-channel">
                  <SelectField
                    value={campaignForm.channel}
                    onValueChange={(value) =>
                      setCampaignForm({ ...campaignForm, channel: value })
                    }
                    options={CHANNEL_OPTIONS}
                  />
                </Field>
                <Field label="Statut" htmlFor="modal-status">
                  <SelectField
                    value={campaignForm.status}
                    onValueChange={(value) =>
                      setCampaignForm({ ...campaignForm, status: value as CampaignStatus })
                    }
                    options={STATUS_OPTIONS}
                  />
                </Field>
              </div>
              <Field label="Objectif" htmlFor="modal-objective">
                <Textarea
                  id="modal-objective"
                  value={campaignForm.objective}
                  onChange={(event) =>
                    setCampaignForm({ ...campaignForm, objective: event.target.value })
                  }
                  maxLength={1000}
                />
              </Field>
              <div className="grid gap-5 sm:grid-cols-3">
                <Field label="Budget" htmlFor="modal-budget" hint="TND">
                  <Input
                    id="modal-budget"
                    type="number"
                    min={0}
                    step="0.01"
                    value={campaignForm.budget}
                    onChange={(event) =>
                      setCampaignForm({ ...campaignForm, budget: event.target.value })
                    }
                    className="num"
                  />
                </Field>
                <Field label="Début" htmlFor="modal-start">
                  <Input
                    id="modal-start"
                    type="date"
                    value={campaignForm.startDate}
                    onChange={(event) =>
                      setCampaignForm({ ...campaignForm, startDate: event.target.value })
                    }
                  />
                </Field>
                <Field label="Fin" htmlFor="modal-end">
                  <Input
                    id="modal-end"
                    type="date"
                    value={campaignForm.endDate}
                    min={campaignForm.startDate || undefined}
                    onChange={(event) =>
                      setCampaignForm({ ...campaignForm, endDate: event.target.value })
                    }
                  />
                </Field>
              </div>
              <FormError message={campaignError} />
              <DialogFooter>
                <Button variant="ghost" onClick={() => setEditOpen(false)} disabled={savingCampaign}>
                  Annuler
                </Button>
                <Button onClick={saveCampaign} loading={savingCampaign}>
                  Enregistrer
                </Button>
              </DialogFooter>
            </div>
          ) : null}
        </DialogContent>
      </Dialog>

      <Dialog open={contentOpen} onOpenChange={setContentOpen}>
        <DialogContent
          title={editingContent ? "Modifier le contenu" : "Nouveau contenu"}
          description="Titre, description, visuel et type. Tout est optionnel sauf le titre."
        >
          <div className="space-y-5">
            <Field label="Titre" htmlFor="content-title" required>
              <Input
                id="content-title"
                value={contentForm.title}
                onChange={(event) =>
                  setContentForm({ ...contentForm, title: event.target.value })
                }
                placeholder="Rituel du matin"
                maxLength={200}
              />
            </Field>
            <Field label="Description" htmlFor="content-description">
              <Textarea
                id="content-description"
                value={contentForm.description}
                onChange={(event) =>
                  setContentForm({ ...contentForm, description: event.target.value })
                }
                placeholder="Le geste, la matière, la lumière."
                maxLength={2000}
              />
            </Field>
            <div className="grid gap-5 sm:grid-cols-2">
              <Field label="Type" htmlFor="content-type">
                <SelectField
                  value={contentForm.contentType}
                  onValueChange={(value) =>
                    setContentForm({ ...contentForm, contentType: value as ContentType })
                  }
                  options={CONTENT_TYPES}
                />
              </Field>
              <Field label="Visuel" htmlFor="content-media" hint="URL http(s)">
                <Input
                  id="content-media"
                  value={contentForm.mediaUrl}
                  onChange={(event) =>
                    setContentForm({ ...contentForm, mediaUrl: event.target.value })
                  }
                  placeholder="https://…"
                  maxLength={1000}
                />
              </Field>
            </div>
            <FormError message={contentError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setContentOpen(false)} disabled={savingContent}>
                Annuler
              </Button>
              <Button onClick={saveContent} loading={savingContent}>
                {editingContent ? "Enregistrer" : "Ajouter"}
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <Dialog open={scheduleOpen} onOpenChange={setScheduleOpen}>
        <DialogContent
          title="Planifier une publication"
          description="Le contenu part sur le compte social choisi à la date fixée."
        >
          <div className="space-y-5">
            <Field label="Contenu" htmlFor="schedule-content" required>
              <SelectField
                value={scheduleForm.contentId}
                onValueChange={(value) =>
                  setScheduleForm({ ...scheduleForm, contentId: value })
                }
                options={contentList.map((content) => ({
                  value: String(content.id),
                  label: content.title,
                }))}
                placeholder="Choisir un contenu"
              />
            </Field>
            <Field label="Compte social" htmlFor="schedule-account" required>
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
            <Field label="Date et heure" htmlFor="schedule-date" required>
              <Input
                id="schedule-date"
                type="datetime-local"
                value={scheduleForm.scheduledDate}
                onChange={(event) =>
                  setScheduleForm({ ...scheduleForm, scheduledDate: event.target.value })
                }
                className="font-sans text-[13px]"
              />
            </Field>
            <Field label="Légende" htmlFor="schedule-caption" hint="optionnel">
              <Textarea
                id="schedule-caption"
                value={scheduleForm.caption}
                onChange={(event) =>
                  setScheduleForm({ ...scheduleForm, caption: event.target.value })
                }
                placeholder="Texte accompagnant la publication."
                maxLength={2000}
              />
            </Field>
            <FormError message={scheduleError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setScheduleOpen(false)} disabled={scheduling}>
                Annuler
              </Button>
              <Button
                onClick={schedulePost}
                loading={scheduling}
                disabled={connectedAccounts.length === 0 || contentList.length === 0}
              >
                Planifier
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deletingContent)}
        onOpenChange={(value) => {
          if (!value) setDeletingContent(null);
        }}
        title="Supprimer ce contenu ?"
        description={`« ${deletingContent?.title ?? ""} » ne sera plus disponible pour planification.`}
        confirmLabel="Supprimer"
        onConfirm={removeContent}
      />

      <ConfirmDialog
        open={Boolean(deletingPost)}
        onOpenChange={(value) => {
          if (!value) setDeletingPost(null);
        }}
        title="Supprimer cette publication ?"
        description={`La publication du ${formatDateTime(deletingPost?.scheduledDate ?? null)} sera retirée du calendrier.`}
        confirmLabel="Supprimer"
        onConfirm={removePost}
      />

      <ConfirmDialog
        open={deleteCampaignOpen}
        onOpenChange={setDeleteCampaignOpen}
        title="Supprimer la campagne ?"
        description={`« ${data.name} » sera retirée du registre. Cette action est définitive.`}
        confirmLabel="Supprimer la campagne"
        onConfirm={removeCampaign}
      />
    </div>
  );
}
