"use client";

import * as React from "react";
import useSWR from "swr";
import { BookOpen, RefreshCw, ShieldCheck, Users } from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Panel } from "@/components/app/panel";
import { Button } from "@/components/ui/button";
import { Chip } from "@/components/ui/badge";
import { Input } from "@/components/ui/field";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/states";
import { API_URL, fetcher, messageFrom } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import {
  audienceLabel,
  hasRole,
  ROLE_ADMIN,
  ROLE_SELLER,
  ROLE_USER,
  workspaceLabel,
} from "@/lib/roles";
import { formatDate, initials } from "@/lib/utils";
import type { UserProfile } from "@/lib/types";

const SWAGGER_URL = `${API_URL}/swagger-ui.html`;

function roleTone(role: string): "clay" | "ink" | "outline" {
  if (role === ROLE_ADMIN) return "clay";
  if (role === ROLE_SELLER) return "ink";
  return "outline";
}

export default function AdminPage() {
  const { session, profile } = useAuth();
  const roles = profile?.roles ?? session?.roles ?? [];
  const users = useSWR<UserProfile[]>("/api/v1/users", fetcher);
  const [query, setQuery] = React.useState("");

  const list = users.data ?? [];
  const filtered = React.useMemo(() => {
    const normalized = query.trim().toLowerCase();
    if (!normalized) return list;
    return list.filter((user) =>
      `${user.email} ${user.firstName ?? ""} ${user.lastName ?? ""} ${user.roles.join(" ")}`
        .toLowerCase()
        .includes(normalized),
    );
  }, [list, query]);

  const admins = list.filter((user) => hasRole(user.roles, ROLE_ADMIN)).length;
  const sellers = list.filter((user) => hasRole(user.roles, ROLE_SELLER)).length;
  const beginners = list.filter(
    (user) => hasRole(user.roles, ROLE_USER) && !hasRole(user.roles, ROLE_ADMIN),
  ).length;

  return (
    <div>
      <PageHeader
        eyebrow="Backoffice · Administration"
        title="Utilisateurs & rôles."
        description={`Espace ${workspaceLabel(roles)} — supervision des comptes, des rôles RBAC et de la documentation OpenAPI.`}
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              onClick={() => users.mutate()}
              loading={users.isValidating && !users.isLoading}
            >
              <RefreshCw className="size-3.5" strokeWidth={1.5} />
              Rafraîchir
            </Button>
            <Button asChild size="sm">
              <a href={SWAGGER_URL} target="_blank" rel="noreferrer">
                <BookOpen className="size-3.5" strokeWidth={1.5} />
                Swagger UI
              </a>
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Comptes"
            value={users.isLoading ? "-" : list.length}
            hint="utilisateurs enregistrés"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Administrateurs"
            value={users.isLoading ? "-" : admins}
            hint="backoffice · rôle ROLE_ADMIN"
            accent="clay"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Vendeurs"
            value={users.isLoading ? "-" : sellers}
            hint="frontoffice · rôle ROLE_SELLER"
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Débutants"
            value={users.isLoading ? "-" : beginners}
            hint="frontoffice · rôle ROLE_USER"
            accent="saffron"
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6 grid grid-cols-12 gap-6">
        <div className="col-span-12 xl:col-span-8">
          <Panel
            label="RBAC"
            title="Comptes de la plateforme"
            action={
              <Input
                value={query}
                onChange={(event) => setQuery(event.target.value)}
                placeholder="Rechercher un compte..."
                className="h-8 w-[200px] text-[12px]"
                aria-label="Rechercher un utilisateur"
              />
            }
            bodyClassName="p-4"
          >
            {users.error ? (
              <ErrorState message={messageFrom(users.error)} onRetry={() => users.mutate()} />
            ) : users.isLoading ? (
              <div className="space-y-3">
                <Skeleton className="h-10 w-full" />
                <Skeleton className="h-10 w-full" />
                <Skeleton className="h-10 w-full" />
              </div>
            ) : filtered.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Users className="size-6" strokeWidth={1.25} />}
                title="Aucun compte"
                description="Aucun utilisateur ne correspond à cette recherche."
              />
            ) : (
              <ul className="divide-y divide-line">
                {filtered.map((user) => {
                  const name = `${user.firstName ?? ""} ${user.lastName ?? ""}`.trim();
                  return (
                    <li
                      key={user.id}
                      className="flex flex-wrap items-center justify-between gap-3 py-3"
                    >
                      <div className="flex min-w-0 items-center gap-3">
                        <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-[#008060] text-[11px] font-semibold text-white">
                          {initials(name || user.email)}
                        </span>
                        <div className="min-w-0">
                          <p className="truncate text-[13px] font-medium text-ink">
                            {name || user.email.split("@")[0]}
                          </p>
                          <p className="truncate text-[11.5px] text-muted">
                            {user.email} · #{user.id} ·{" "}
                            {user.createdAt ? formatDate(user.createdAt) : "date inconnue"}
                          </p>
                        </div>
                      </div>
                      <div className="flex flex-wrap items-center gap-1.5">
                        <Chip tone="outline">{workspaceLabel(user.roles)}</Chip>
                        {user.roles.map((role) => (
                          <Chip key={role} tone={roleTone(role)}>
                            {role.replace(/^ROLE_/, "")}
                          </Chip>
                        ))}
                        <Chip tone={user.enabled ? "clay" : "outline"}>
                          {user.enabled ? "Actif" : "Désactivé"}
                        </Chip>
                      </div>
                    </li>
                  );
                })}
              </ul>
            )}
          </Panel>
        </div>

        <div className="col-span-12 space-y-6 xl:col-span-4">
          <Panel label="Accès" title="Niveaux d'habilitation" bodyClassName="p-4">
            <ul className="space-y-3">
              {[
                {
                  role: ROLE_ADMIN,
                  label: audienceLabel([ROLE_ADMIN]),
                  detail:
                    "Backoffice : administration des comptes, CRUD analytique complet (rapports, tableaux de bord, KPI), accès à Swagger.",
                },
                {
                  role: ROLE_SELLER,
                  label: audienceLabel([ROLE_SELLER]),
                  detail:
                    "Frontoffice vendeur : boutique, campagnes, commandes, stocks, génération de rapports analytiques.",
                },
                {
                  role: ROLE_USER,
                  label: audienceLabel([ROLE_USER]),
                  detail:
                    "Frontoffice débutant : startup, marque, assistant et lecture des tableaux de bord analytiques.",
                },
              ].map((row) => (
                <li key={row.role} className="border border-line px-3.5 py-3">
                  <div className="flex items-center gap-2">
                    <ShieldCheck className="size-4 text-sage" strokeWidth={1.5} />
                    <span className="text-[12.5px] font-semibold text-ink">{row.label}</span>
                    <span className="num ml-auto text-[10.5px] uppercase tracking-[0.06em] text-muted">
                      {row.role}
                    </span>
                  </div>
                  <p className="mt-1.5 text-[11.5px] leading-relaxed text-muted">{row.detail}</p>
                </li>
              ))}
            </ul>
          </Panel>

          <Panel label="OpenAPI" title="Documentation API" bodyClassName="p-4">
            <p className="text-[12px] leading-relaxed text-muted">
              La gateway agrège les 8 services sous une seule Swagger UI. Sélectionnez le
              service dans le sélecteur <span className="font-medium text-ink">Explore</span>{" "}
              puis autorisez le bearer JWT pour tester les endpoints.
            </p>
            <ul className="mt-3 space-y-2 text-[12px]">
              {[
                { label: "Swagger UI agrégée", href: SWAGGER_URL },
                { label: "Identity API docs", href: `${API_URL}/v3/api-docs/identity` },
                { label: "Analytics API docs", href: `${API_URL}/v3/api-docs/analytics` },
              ].map((link) => (
                <li key={link.href}>
                  <a
                    href={link.href}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-1 font-medium text-clay hover:underline"
                  >
                    {link.label}
                  </a>
                </li>
              ))}
            </ul>
          </Panel>
        </div>
      </div>
    </div>
  );
}
