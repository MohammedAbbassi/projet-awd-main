"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import {
  ArrowUpRight,
  CircleCheck,
  Plus,
  Send,
  Sparkles,
  Trash,
  TriangleAlert,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Panel } from "@/components/app/panel";
import { Button } from "@/components/ui/button";
import { Field, FormError, Input, Textarea } from "@/components/ui/field";
import { SelectField } from "@/components/ui/select";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/states";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { Chip } from "@/components/ui/badge";
import { useAuth } from "@/lib/auth";
import { apiFetch, fetcher, messageFrom, qs } from "@/lib/api";
import { formatDateTime, titleCase } from "@/lib/utils";
import type {
  AiChatResponse,
  AiConversation,
  AiGenerateResponse,
  AiMessage,
  AiRecommendation,
  PromptType,
} from "@/lib/types";

const CHAT_TYPES: { value: PromptType; label: string }[] = [
  { value: "GENERAL_CHAT", label: "Discussion libre" },
  { value: "VALIDATE_IDEA", label: "Valider une idée" },
  { value: "MARKETING_STRATEGY", label: "Stratégie marketing" },
  { value: "KPI_INTERPRETATION", label: "Lire les KPI" },
  { value: "PRODUCT_COPYWRITING", label: "Fiche produit" },
];

const GENERATE_TYPES: { value: PromptType; label: string }[] = [
  { value: "GENERATE_BRAND_NAMES", label: "Noms de marque" },
  { value: "GENERATE_SLOGANS", label: "Slogans" },
  { value: "PRODUCT_COPYWRITING", label: "Fiche produit" },
  { value: "MARKETING_STRATEGY", label: "Stratégie marketing" },
  { value: "VALIDATE_IDEA", label: "Validation d'idée" },
  { value: "KPI_INTERPRETATION", label: "Lecture des KPI" },
];

const COUNTRIES = [
  { value: "Tunisie", label: "Tunisie" },
  { value: "Maroc", label: "Maroc" },
  { value: "Algérie", label: "Algérie" },
];

const TONES = [
  { value: "Professionnel", label: "Professionnel" },
  { value: "Créatif", label: "Créatif" },
  { value: "Vendeur", label: "Vendeur" },
];

export default function CopilotPage() {
  const { profile, session } = useAuth();
  const email = profile?.email ?? session?.email ?? "";
  const [tab, setTab] = React.useState("conversation");

  const [selected, setSelected] = React.useState<number | null>(null);
  const [draft, setDraft] = React.useState("");
  const [promptType, setPromptType] = React.useState<PromptType>("GENERAL_CHAT");
  const [pending, setPending] = React.useState<string | null>(null);
  const [sending, setSending] = React.useState(false);
  const [chatError, setChatError] = React.useState<string | null>(null);
  const [deletingConversation, setDeletingConversation] =
    React.useState<AiConversation | null>(null);
  const scrollRef = React.useRef<HTMLDivElement>(null);

  const conversations = useSWR<AiConversation[]>(
    email ? `/api/ai/conversations${qs({ userEmail: email })}` : null,
    fetcher,
  );
  const messages = useSWR<AiMessage[]>(
    selected ? `/api/ai/conversations/${selected}/messages` : null,
    fetcher,
  );
  const recommendations = useSWR<AiRecommendation[]>("/api/ai/recommendations", fetcher);

  const [generateForm, setGenerateForm] = React.useState({
    taskType: "GENERATE_BRAND_NAMES" as PromptType,
    topic: "",
    targetCountry: "Tunisie",
    tone: "Professionnel",
    context: "",
  });
  const [generating, setGenerating] = React.useState(false);
  const [generateError, setGenerateError] = React.useState<string | null>(null);
  const [generated, setGenerated] = React.useState<AiGenerateResponse | null>(null);
  const [applyBusy, setApplyBusy] = React.useState<number | null>(null);

  React.useEffect(() => {
    if (!selected && conversations.data && conversations.data.length > 0) {
      setSelected(conversations.data[0].id);
    }
  }, [conversations.data, selected]);

  React.useEffect(() => {
    const node = scrollRef.current;
    if (!node) return;
    node.scrollTop = node.scrollHeight;
  }, [messages.data, pending]);

  async function sendMessage(text: string) {
    const content = text.trim();
    if (!content || sending) return;
    setSending(true);
    setChatError(null);
    setPending(content);
    setDraft("");
    try {
      const response = await apiFetch<AiChatResponse>("/api/ai/chat", {
        method: "POST",
        body: {
          conversationId: selected,
          userEmail: email || null,
          message: content,
          promptType,
        },
      });
      if (!selected) setSelected(response.conversationId);
      await Promise.all([messages.mutate(), conversations.mutate()]);
    } catch (error) {
      setChatError(messageFrom(error));
      setDraft(content);
    } finally {
      setPending(null);
      setSending(false);
    }
  }

  async function removeConversation() {
    if (!deletingConversation) return;
    try {
      await apiFetch<void>(`/api/ai/conversations/${deletingConversation.id}`, {
        method: "DELETE",
      });
      toast.success("Discussion supprimée.");
      if (selected === deletingConversation.id) setSelected(null);
      await conversations.mutate();
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    } finally {
      setDeletingConversation(null);
    }
  }

  async function generate() {
    if (!generateForm.topic.trim()) {
      setGenerateError("Le sujet est obligatoire.");
      return;
    }
    setGenerating(true);
    setGenerateError(null);
    setGenerated(null);
    try {
      const response = await apiFetch<AiGenerateResponse>("/api/ai/generate", {
        method: "POST",
        body: {
          taskType: generateForm.taskType,
          topic: generateForm.topic.trim(),
          targetCountry: generateForm.targetCountry || null,
          tone: generateForm.tone || null,
          additionalContext: generateForm.context.trim()
            ? { contexte: generateForm.context.trim() }
            : undefined,
        },
      });
      setGenerated(response);
      toast.success("Génération terminée.", {
        description: titleCase(response.taskType),
      });
    } catch (error) {
      setGenerateError(messageFrom(error));
    } finally {
      setGenerating(false);
    }
  }

  async function applyRecommendation(recommendation: AiRecommendation) {
    setApplyBusy(recommendation.id);
    try {
      await apiFetch<void>(`/api/ai/recommendations/${recommendation.id}/apply`, {
        method: "POST",
      });
      toast.success("Recommandation appliquée.");
      await recommendations.mutate();
    } catch (error) {
      toast.error("Application impossible", { description: messageFrom(error) });
    } finally {
      setApplyBusy(null);
    }
  }

  const conversationList = conversations.data ?? [];
  const messageList = messages.data ?? [];
  const openRecommendations = (recommendations.data ?? []).filter((item) => !item.applied);
  const appliedRecommendations = (recommendations.data ?? []).filter((item) => item.applied);

  return (
    <div>
      <PageHeader
        eyebrow="Copilote · assistant"
        title="Le copilote."
        description="Un assistant qui écrit avec le contexte de la boutique : noms, slogans, fiches produit, stratégie, lecture des chiffres. Chaque échange est conservé."
        actions={
          <Chip tone="outline" className="h-8">
            <span aria-hidden className="size-1.5 rounded-full bg-sage" />
            {email || "session locale"}
          </Chip>
        }
      />

      <Tabs value={tab} onValueChange={setTab}>
        <TabsList>
          <TabsTrigger value="conversation" count={conversationList.length}>
            Conversation
          </TabsTrigger>
          <TabsTrigger value="generer">Générer</TabsTrigger>
          <TabsTrigger value="recommandations" count={openRecommendations.length}>
            Recommandations
          </TabsTrigger>
        </TabsList>

        <TabsContent value="conversation" className="pt-6">
          <div className="grid grid-cols-12 gap-6">
            <div className="col-span-12 lg:col-span-4 xl:col-span-3">
              <Panel
                label="Fils"
                title="Discussions"
                bodyClassName="p-0"
                action={
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => {
                      setSelected(null);
                      setDraft("");
                      setChatError(null);
                    }}
                  >
                    <Plus className="size-3.5" strokeWidth={1.5} />
                    Nouveau
                  </Button>
                }
              >
                {conversations.error ? (
                  <div className="p-4">
                    <ErrorState
                      message={messageFrom(conversations.error)}
                      onRetry={() => conversations.mutate()}
                    />
                  </div>
                ) : conversations.isLoading ? (
                  <div className="space-y-2 p-4">
                    <Skeleton className="h-12 w-full" />
                    <Skeleton className="h-12 w-full" />
                  </div>
                ) : conversationList.length === 0 ? (
                  <EmptyState
                    className="border-0"
                    icon={<Sparkles className="size-6" strokeWidth={1.25} />}
                    title="Aucun fil"
                    description="Le premier message ouvre une discussion."
                  />
                ) : (
                  <ul className="max-h-[520px] divide-y divide-line overflow-y-auto">
                    {conversationList.map((conversation) => {
                      const active = selected === conversation.id;
                      return (
                        <li key={conversation.id}>
                          <div
                            className={`group flex items-start gap-2 px-3 py-3 transition-colors ${
                              active ? "bg-bone-2" : "hover:bg-bone-2/50"
                            }`}
                          >
                            <button
                              type="button"
                              onClick={() => setSelected(conversation.id)}
                              className="min-w-0 flex-1 text-left"
                            >
                              <span className="block truncate text-[12.5px] text-ink">
                                {conversation.title}
                              </span>
                              <span className="num mt-0.5 block text-[11.5px] text-white/55">
                                {formatDateTime(conversation.updatedAt)}
                              </span>
                            </button>
                            <button
                              type="button"
                              onClick={() => setDeletingConversation(conversation)}
                              aria-label="Supprimer la discussion"
                              className="mt-0.5 text-muted opacity-0 transition-opacity hover:text-vermilion group-hover:opacity-100"
                            >
                              <Trash className="size-3.5" strokeWidth={1.5} />
                            </button>
                          </div>
                        </li>
                      );
                    })}
                  </ul>
                )}
              </Panel>
            </div>

            <div className="col-span-12 lg:col-span-8 xl:col-span-9">
              <Panel
                label={selected ? `Fil #${selected}` : "Nouveau fil"}
                title="Conversation"
                bodyClassName="flex min-h-[560px] flex-col"
                action={
                  <SelectField
                    value={promptType}
                    onValueChange={(value) => setPromptType(value as PromptType)}
                    options={CHAT_TYPES}
                    className="h-8 w-[176px] text-[11px]"
                    aria-label="Type de demande"
                  />
                }
              >
                <div
                  ref={scrollRef}
                  className="max-h-[480px] flex-1 space-y-4 overflow-y-auto p-4"
                >
                  {messages.isLoading && selected ? (
                    <div className="space-y-3">
                      <Skeleton className="h-16 w-3/4" />
                      <Skeleton className="ml-auto h-12 w-1/2" />
                    </div>
                  ) : messageList.length === 0 && !pending ? (
                    <div className="flex h-full flex-col items-center justify-center gap-4 py-16 text-center">
                      <Sparkles className="size-7 text-clay" strokeWidth={1.25} />
                      <div>
                        <p className="font-display text-2xl leading-none">
                          Le copilote attend une question.
                        </p>
                        <p className="mx-auto mt-2 max-w-md text-[12.5px] leading-relaxed text-muted">
                          « Trouve un nom pour une marque de céramique utilitaire »,
                          « écris la fiche d&apos;un tissu de Kairouan », « lis mes KPI du
                          mois ».
                        </p>
                      </div>
                      <div className="flex flex-wrap justify-center gap-2">
                        {[
                          "Trois noms pour une marque de céramique",
                          "Écris un slogan pour une boutique de safran",
                          "Comment lire mon panier moyen ?",
                        ].map((suggestion) => (
                          <button
                            key={suggestion}
                            type="button"
                            onClick={() => sendMessage(suggestion)}
                            className="border border-line px-2.5 py-1.5 text-[11px] text-muted transition-colors hover:border-ink hover:text-ink"
                          >
                            {suggestion}
                          </button>
                        ))}
                      </div>
                    </div>
                  ) : (
                    <>
                      {messageList.map((message) => (
                        <MessageBubble key={message.id} message={message} />
                      ))}
                      {pending ? (
                        <>
                          <div className="ml-auto max-w-[78%] border border-ink bg-ink px-3.5 py-2.5 text-[12.5px] leading-relaxed text-bone">
                            {pending}
                          </div>
                          <div className="flex items-center gap-2 text-[12px] text-white/60">
                            <span className="size-1 animate-pulse bg-clay" />
                            Le copilote rédige
                          </div>
                        </>
                      ) : null}
                    </>
                  )}
                </div>

                <div className="border-t border-line p-4">
                  <FormError message={chatError} />
                  <form
                    onSubmit={(event) => {
                      event.preventDefault();
                      sendMessage(draft);
                    }}
                    className="mt-2 flex items-end gap-2"
                  >
                    <Textarea
                      value={draft}
                      onChange={(event) => setDraft(event.target.value)}
                      onKeyDown={(event) => {
                        if (event.key === "Enter" && !event.shiftKey) {
                          event.preventDefault();
                          sendMessage(draft);
                        }
                      }}
                      placeholder="Écrivez au copilote… (Entrée envoie, Maj+Entrée saute une ligne)"
                      className="min-h-[52px] flex-1 resize-none text-[13px]"
                      maxLength={4000}
                    />
                    <Button
                      type="submit"
                      size="lg"
                      loading={sending}
                      disabled={!draft.trim()}
                      className="h-[52px] px-4"
                    >
                      <Send className="size-4" strokeWidth={1.5} />
                    </Button>
                  </form>
                  <p className="mt-2 text-[11.5px] text-white/50">
                    Modèle assistant · conservation des fils par email
                  </p>
                </div>
              </Panel>
            </div>
          </div>
        </TabsContent>

        <TabsContent value="generer" className="pt-6">
          <div className="grid grid-cols-12 gap-6">
            <div className="col-span-12 xl:col-span-5">
              <Panel label="Génération" title="Cadrer la demande" bodyClassName="p-5">
                <div className="space-y-5">
                  <Field label="Tâche" htmlFor="generate-task">
                    <SelectField
                      value={generateForm.taskType}
                      onValueChange={(value) =>
                        setGenerateForm({ ...generateForm, taskType: value as PromptType })
                      }
                      options={GENERATE_TYPES}
                    />
                  </Field>
                  <Field label="Sujet" htmlFor="generate-topic" required>
                    <Input
                      id="generate-topic"
                      value={generateForm.topic}
                      onChange={(event) =>
                        setGenerateForm({ ...generateForm, topic: event.target.value })
                      }
                      placeholder="Céramique utilitaire, marché tunisien"
                      maxLength={400}
                    />
                  </Field>
                  <div className="grid gap-5 sm:grid-cols-2">
                    <Field label="Marché" htmlFor="generate-country">
                      <SelectField
                        value={generateForm.targetCountry}
                        onValueChange={(value) =>
                          setGenerateForm({ ...generateForm, targetCountry: value })
                        }
                        options={COUNTRIES}
                      />
                    </Field>
                    <Field label="Ton" htmlFor="generate-tone">
                      <SelectField
                        value={generateForm.tone}
                        onValueChange={(value) =>
                          setGenerateForm({ ...generateForm, tone: value })
                        }
                        options={TONES}
                      />
                    </Field>
                  </div>
                  <Field label="Contexte" htmlFor="generate-context" hint="optionnel">
                    <Textarea
                      id="generate-context"
                      value={generateForm.context}
                      onChange={(event) =>
                        setGenerateForm({ ...generateForm, context: event.target.value })
                      }
                      placeholder="Positionnement, clientèle, contraintes, mots à éviter…"
                    />
                  </Field>
                  <FormError message={generateError} />
                  <Button className="w-full" onClick={generate} loading={generating}>
                    <Sparkles className="size-3.5" strokeWidth={1.5} />
                    Générer
                  </Button>
                </div>
              </Panel>
            </div>

            <div className="col-span-12 xl:col-span-7">
              <Panel label="Sortie" title="Proposition" bodyClassName="p-5">
                {generating ? (
                  <div className="space-y-3">
                    <Skeleton className="h-4 w-2/3" />
                    <Skeleton className="h-4 w-full" />
                    <Skeleton className="h-4 w-5/6" />
                    <Skeleton className="h-24 w-full" />
                  </div>
                ) : !generated ? (
                  <EmptyState
                    className="border-0"
                    icon={<Sparkles className="size-6" strokeWidth={1.25} />}
                    title="Rien de généré"
                    description="Choisissez une tâche, donnez un sujet, et la proposition arrive ici avec ses variantes."
                  />
                ) : (
                  <div className="space-y-6">
                    <div>
                      <p className="label mb-2">Variantes · {generated.suggestions.length}</p>
                      <ul className="space-y-2">
                        {generated.suggestions.map((suggestion, index) => (
                          <li
                            key={`${suggestion}-${index}`}
                            className="flex items-start gap-3 border border-line px-3 py-2.5"
                          >
                            <span className="num text-[12px] font-medium text-clay">
                              {String(index + 1).padStart(2, "0")}
                            </span>
                            <span className="text-[13px] leading-relaxed text-ink">
                              {suggestion}
                            </span>
                          </li>
                        ))}
                      </ul>
                    </div>
                    <div>
                      <p className="label mb-2">Texte formaté</p>
                      <div className="whitespace-pre-wrap border border-line bg-bone-2/40 p-4 text-[13px] leading-relaxed text-ink">
                        {generated.formattedOutput}
                      </div>
                    </div>
                    <div className="flex flex-wrap items-center justify-between gap-3 border-t border-line pt-4">
                      <p className="text-[12px] text-white/55">
                        {titleCase(generated.taskType)} · {generated.topic}
                      </p>
                      <div className="flex gap-2">
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => {
                            navigator.clipboard
                              .writeText(generated.formattedOutput)
                              .then(() => toast.success("Texte copié."))
                              .catch(() => toast.error("Copie refusée par le navigateur."));
                          }}
                        >
                          Copier
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          onClick={() => {
                            setTab("conversation");
                            setDraft(
                              `${generated.topic} — ${generated.suggestions[0] ?? ""}`,
                            );
                          }}
                        >
                          Continuer en discussion
                          <ArrowUpRight className="size-3.5" strokeWidth={1.5} />
                        </Button>
                      </div>
                    </div>
                  </div>
                )}
              </Panel>
            </div>
          </div>
        </TabsContent>

        <TabsContent value="recommandations" className="pt-6">
          <div className="grid grid-cols-12 gap-6">
            <div className="col-span-12 xl:col-span-8">
              <Panel label="À traiter" title="Recommandations ouvertes" bodyClassName="p-0">
                {recommendations.error ? (
                  <div className="p-4">
                    <ErrorState
                      message={messageFrom(recommendations.error)}
                      onRetry={() => recommendations.mutate()}
                    />
                  </div>
                ) : recommendations.isLoading ? (
                  <div className="space-y-2 p-4">
                    <Skeleton className="h-20 w-full" />
                    <Skeleton className="h-20 w-full" />
                  </div>
                ) : openRecommendations.length === 0 ? (
                  <EmptyState
                    className="border-0"
                    icon={<CircleCheck className="size-6" strokeWidth={1.25} />}
                    title="Aucune recommandation ouverte"
                    description="Les suggestions produites par le service IA apparaîtront ici, classées par impact."
                  />
                ) : (
                  <ul className="divide-y divide-line">
                    {openRecommendations.map((recommendation) => (
                      <li key={recommendation.id} className="px-4 py-4">
                        <div className="flex flex-wrap items-start justify-between gap-3">
                          <div className="min-w-0 flex-1">
                            <div className="flex flex-wrap items-center gap-2">
                              <Chip tone="clay">{recommendation.category}</Chip>
                              <span className="num text-[11.5px] text-white/60">
                                Impact {recommendation.impactScore}/10
                              </span>
                            </div>
                            <p className="mt-2 text-[13.5px] font-medium text-ink">
                              {recommendation.title}
                            </p>
                            <p className="mt-1 max-w-2xl text-[12.5px] leading-relaxed text-muted">
                              {recommendation.recommendationText}
                            </p>
                          </div>
                          <Button
                            size="sm"
                            variant="outline"
                            loading={applyBusy === recommendation.id}
                            onClick={() => applyRecommendation(recommendation)}
                          >
                            Appliquer
                          </Button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </Panel>
            </div>

            <div className="col-span-12 space-y-6 xl:col-span-4">
              <Panel label="Historique" title="Déjà appliquées" bodyClassName="p-0">
                {appliedRecommendations.length === 0 ? (
                  <p className="px-4 py-5 text-[12px] text-muted">
                    Aucune recommandation appliquée pour le moment.
                  </p>
                ) : (
                  <ul className="divide-y divide-line">
                    {appliedRecommendations.map((recommendation) => (
                      <li key={recommendation.id} className="flex items-start gap-3 px-4 py-3">
                        <CircleCheck
                          className="mt-0.5 size-3.5 shrink-0 text-sage"
                          strokeWidth={1.5}
                        />
                        <div className="min-w-0">
                          <p className="truncate text-[12.5px] text-ink">
                            {recommendation.title}
                          </p>
                          <p className="num text-[11.5px] text-white/55">
                            {recommendation.category} ·{" "}
                            {formatDateTime(recommendation.createdAt)}
                          </p>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
              </Panel>

              <Panel label="Note" title="Comment ça marche" bodyClassName="p-4">
                <ul className="space-y-3 text-[12px] leading-relaxed text-muted">
                  <li className="flex gap-2">
                    <Sparkles className="mt-0.5 size-3.5 shrink-0 text-clay" strokeWidth={1.5} />
                    Le service IA conserve les fils par email et renvoie des suggestions
                    contextuelles.
                  </li>
                  <li className="flex gap-2">
                    <TriangleAlert className="mt-0.5 size-3.5 shrink-0 text-saffron" strokeWidth={1.5} />
                    Appliquer une recommandation la marque comme traitée. Le contenu reste
                    dans l&apos;historique.
                  </li>
                </ul>
              </Panel>
            </div>
          </div>
        </TabsContent>
      </Tabs>

      <ConfirmDialog
        open={Boolean(deletingConversation)}
        onOpenChange={(value) => {
          if (!value) setDeletingConversation(null);
        }}
        title="Supprimer la discussion ?"
        description={`« ${deletingConversation?.title ?? ""} » et ses messages seront retirés.`}
        confirmLabel="Supprimer"
        onConfirm={removeConversation}
      />
    </div>
  );
}

function MessageBubble({ message }: { message: AiMessage }) {
  const isUser = message.sender === "USER";
  const isSystem = message.sender === "SYSTEM";

  if (isSystem) {
    return (
      <div className="rounded-xl border border-saffron/30 bg-saffron/[0.06] px-3 py-2 text-center text-[12px] font-medium text-saffron">
        {message.content}
      </div>
    );
  }

  return (
    <div className={isUser ? "ml-auto max-w-[78%]" : "flex max-w-[86%] gap-3"}>
      {!isUser ? (
        <span className="mt-0.5 flex size-7 shrink-0 items-center justify-center border border-clay/40 text-clay">
          <Sparkles className="size-3.5" strokeWidth={1.5} />
        </span>
      ) : null}
      <div className={isUser ? "" : "min-w-0 flex-1"}>
        <div className="flex items-baseline justify-between gap-3">
          <span className="text-[11.5px] font-medium text-white/55">
            {isUser ? "Vous" : "Copilote"} · {titleCase(message.promptType)}
          </span>
          <span className="num text-[11.5px] text-white/45">
            {formatDateTime(message.createdAt)}
          </span>
        </div>
        <div
          className={
            isUser
              ? "mt-1 border border-ink bg-ink px-3.5 py-2.5 text-[12.5px] leading-relaxed text-bone"
              : "mt-1 whitespace-pre-wrap border border-line bg-bone-2/30 px-3.5 py-2.5 text-[12.5px] leading-relaxed text-ink"
          }
        >
          {message.content}
        </div>
      </div>
    </div>
  );
}
