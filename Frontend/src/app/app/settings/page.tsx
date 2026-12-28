"use client";

import * as React from "react";
import Link from "next/link";
import {
  ArrowUpRight,
  CircleCheck,
  Clock,
  Fingerprint,
  KeyRound,
  LogOut,
  RefreshCw,
  ShieldCheck,
  Store as StoreIcon,
  TriangleAlert,
  User,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Panel } from "@/components/app/panel";
import { Button } from "@/components/ui/button";
import { Chip, StatusBadge } from "@/components/ui/badge";
import { Skeleton } from "@/components/ui/states";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { useAuth } from "@/lib/auth";
import { useActiveStore } from "@/lib/use-store";
import { API_URL } from "@/lib/api";
import { isAdmin as isAdminRole } from "@/lib/roles";
import { formatDateTime, formatNumber, initials, titleCase } from "@/lib/utils";

const ROLE_COPY: Record<string, string> = {
  ROLE_ADMIN:
    "Backoffice : administration des comptes, CRUD analytique complet (rapports, tableaux de bord, KPI), accès à Swagger.",
  ROLE_SELLER:
    "Frontoffice vendeur : boutique, campagnes, commandes, stocks et génération de rapports analytiques.",
  ROLE_USER:
    "Frontoffice débutant : startup, marque, assistant et lecture des tableaux de bord analytiques.",
};

function roleLabel(role: string): string {
  return titleCase(role.replace(/^ROLE_/, ""));
}

export default function SettingsPage() {
  const { profile, session, profileLoading, refreshProfile, logout } = useAuth();
  const { store, stores, isLoading: storesLoading, select } = useActiveStore();
  const [confirmLogout, setConfirmLogout] = React.useState(false);
  const [refreshing, setRefreshing] = React.useState(false);

  const token = session?.accessToken ?? "";
  const tokenTail = token ? token.slice(-12) : "";
  const expiresAt = session ? new Date(session.expiresAt) : null;
  const remainingMs = expiresAt ? expiresAt.getTime() - Date.now() : 0;
  const remainingMinutes = Math.max(0, Math.round(remainingMs / 60_000));

  const displayName =
    [profile?.firstName, profile?.lastName].filter(Boolean).join(" ").trim() ||
    session?.email ||
    "Compte";

  async function refresh() {
    setRefreshing(true);
    try {
      await refreshProfile();
    } finally {
      setRefreshing(false);
    }
  }

  return (
    <div>
      <PageHeader
        eyebrow="Compte · réglages"
        title="Réglages."
        description="Identité, rôles, session et boutique de travail. Tout provient du service d'identité et du jeton en cours."
        actions={
          <>
            <Button variant="outline" size="sm" onClick={refresh} loading={refreshing}>
              <RefreshCw className="size-3.5" strokeWidth={1.5} />
              Rafraîchir le profil
            </Button>
            <Button variant="danger" size="sm" onClick={() => setConfirmLogout(true)}>
              <LogOut className="size-3.5" strokeWidth={1.5} />
              Se déconnecter
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Compte"
            value={profileLoading ? "—" : displayName}
            hint={session?.email ?? "session locale"}
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Rôles"
            value={profileLoading ? "—" : formatNumber(profile?.roles.length ?? 0)}
            hint={(profile?.roles ?? []).map(roleLabel).join(" · ") || "aucun rôle"}
            accent="clay"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Boutiques"
            value={storesLoading ? "—" : formatNumber(stores.length)}
            hint={store ? `active · ${store.name}` : "aucune sélection"}
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Session"
            value={profileLoading ? "—" : `${formatNumber(remainingMinutes)} min`}
            hint={expiresAt ? `expire ${formatDateTime(expiresAt.toISOString())}` : "—"}
            accent={remainingMinutes < 5 ? "vermilion" : "ink"}
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6 grid grid-cols-12 gap-6">
        <div className="col-span-12 space-y-6 xl:col-span-7">
          <Panel label="Identité" title="Profil" bodyClassName="p-5">
            {profileLoading ? (
              <div className="space-y-3">
                <Skeleton className="h-16 w-full" />
                <Skeleton className="h-10 w-full" />
              </div>
            ) : (
              <>
                <div className="flex items-start gap-4">
                  <span className="flex size-14 shrink-0 items-center justify-center border border-ink bg-ink font-display text-xl text-bone">
                    {initials(displayName)}
                  </span>
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2">
                      <p className="font-display text-2xl leading-none text-ink">
                        {displayName}
                      </p>
                      {profile?.enabled ? (
                        <StatusBadge status="ACTIVE" />
                      ) : (
                        <StatusBadge status="CANCELLED" />
                      )}
                    </div>
                    <p className="mt-1 text-[12px] text-white/60">
                      {session?.email ?? profile?.email ?? "—"}
                    </p>
                  </div>
                </div>

                <dl className="mt-6 divide-y divide-line border-y border-line">
                  {[
                    { label: "Identifiant", value: profile ? `#${profile.id}` : "—", icon: Fingerprint },
                    { label: "Prénom", value: profile?.firstName ?? "non renseigné", icon: User },
                    { label: "Nom", value: profile?.lastName ?? "non renseigné", icon: User },
                    { label: "Téléphone", value: profile?.phone ?? "non renseigné", icon: KeyRound },
                    {
                      label: "Compte créé",
                      value: profile ? formatDateTime(profile.createdAt) : "—",
                      icon: Clock,
                    },
                  ].map((row) => (
                    <div
                      key={row.label}
                      className="flex items-center justify-between gap-4 py-2.5"
                    >
                      <dt className="flex items-center gap-2 text-[12px] text-muted">
                        <row.icon className="size-3.5" strokeWidth={1.5} />
                        {row.label}
                      </dt>
                      <dd className="max-w-[60%] truncate text-right text-[12.5px] text-ink">
                        {row.value}
                      </dd>
                    </div>
                  ))}
                </dl>

                {profile?.bio ? (
                  <div className="mt-4">
                    <p className="label mb-2">Bio</p>
                    <p className="whitespace-pre-wrap border border-line bg-bone-2/30 px-3 py-2.5 text-[12.5px] leading-relaxed text-ink">
                      {profile.bio}
                    </p>
                  </div>
                ) : null}

                <p className="mt-4 text-[11.5px] leading-relaxed text-muted">
                  Les champs ci-dessus proviennent de{" "}
                  <code className="text-[12px] text-ink">GET /api/v1/users/me</code> ; leur
                  mise à jour partielle est disponible via{" "}
                  <code className="text-[12px] text-ink">PATCH /api/v1/users/me</code>.
                </p>
              </>
            )}
          </Panel>

          <Panel label="Autorisations" title="Rôles portés par le jeton" bodyClassName="p-5">
            {profileLoading ? (
              <Skeleton className="h-24 w-full" />
            ) : (profile?.roles.length ?? 0) === 0 ? (
              <p className="text-[12.5px] text-muted">
                Aucun rôle déclaré. Certaines routes protégées resteront fermées.
              </p>
            ) : (
              <ul className="space-y-3">
                {(profile?.roles ?? []).map((role) => (
                  <li
                    key={role}
                    className="flex items-start gap-3 border border-line px-3.5 py-3"
                  >
                    <ShieldCheck
                      className="mt-0.5 size-4 shrink-0 text-sage"
                      strokeWidth={1.5}
                    />
                    <div className="min-w-0">
                      <p className="text-[12.5px] font-semibold text-ink">
                        {roleLabel(role)}
                      </p>
                      <p className="mt-0.5 text-[12px] leading-relaxed text-muted">
                        {ROLE_COPY[role] ?? "Rôle applicatif défini côté service."}
                      </p>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </Panel>
        </div>

        <div className="col-span-12 space-y-6 xl:col-span-5">
          <Panel label="Session" title="Jeton en cours" bodyClassName="p-5">
            <ul className="space-y-3">
              <li className="flex items-center justify-between gap-3 border-b border-line pb-2.5">
                <span className="label">Type</span>
                <span className="text-[12px] text-ink">
                  {session?.tokenType ?? "—"}
                </span>
              </li>
              <li className="flex items-center justify-between gap-3 border-b border-line pb-2.5">
                <span className="label">Émetteur</span>
                <span className="text-[12px] text-ink">identity-service · JWT HMAC</span>
              </li>
              <li className="flex items-center justify-between gap-3 border-b border-line pb-2.5">
                <span className="label">Empreinte</span>
                <span className="num text-[12px] text-ink">…{tokenTail || "—"}</span>
              </li>
              <li className="flex items-center justify-between gap-3">
                <span className="label">Expiration</span>
                <span className="num text-[12px] text-ink">
                  {expiresAt ? formatDateTime(expiresAt.toISOString()) : "—"}
                </span>
              </li>
            </ul>
            {remainingMinutes < 5 && session ? (
              <p className="mt-4 flex items-start gap-2 border border-vermilion/30 bg-vermilion/[0.06] px-3 py-2.5 text-[12px] leading-relaxed text-ink">
                <TriangleAlert className="mt-0.5 size-3.5 shrink-0 text-vermilion" strokeWidth={1.5} />
                Le jeton expire dans moins de cinq minutes. La prochaine requête refusée
                ramènera à la page de connexion.
              </p>
            ) : (
              <p className="mt-4 flex items-start gap-2 text-[12px] font-medium text-sage">
                <CircleCheck className="size-3.5" strokeWidth={1.5} />
                Session valide
              </p>
            )}
          </Panel>

          <Panel label="Boutique" title="Contexte de travail" bodyClassName="p-5">
            {storesLoading ? (
              <Skeleton className="h-16 w-full" />
            ) : stores.length === 0 ? (
              <div>
                <p className="text-[12.5px] leading-relaxed text-muted">
                  Aucune boutique déclarée dans le service store.
                </p>
                <Button asChild variant="outline" size="sm" className="mt-3">
                  <Link href="/app/products">
                    <StoreIcon className="size-3.5" strokeWidth={1.5} />
                    Ouvrir le catalogue
                  </Link>
                </Button>
              </div>
            ) : (
              <>
                <ul className="space-y-2">
                  {stores.map((item) => {
                    const active = store?.id === item.id;
                    return (
                      <li key={item.id}>
                        <button
                          type="button"
                          onClick={() => select(item.id)}
                          className={`flex w-full items-center justify-between gap-3 border px-3 py-2.5 text-left transition-colors ${
                            active
                              ? "border-ink bg-ink text-bone"
                              : "border-line text-ink hover:border-ink/40"
                          }`}
                        >
                          <span className="min-w-0">
                            <span className="block truncate text-[12.5px]">{item.name}</span>
                            <span
                              className={`num block text-[11.5px] ${
                                active ? "text-bone/60" : "text-muted"
                              }`}
                            >
                              #{item.id}
                            </span>
                          </span>
                          {active ? (
                            <span className="text-[11px] font-medium">
                              Active
                            </span>
                          ) : (
                            <span className="text-[11px] font-medium text-muted">
                              Choisir
                            </span>
                          )}
                        </button>
                      </li>
                    );
                  })}
                </ul>
                <p className="mt-3 text-[11.5px] leading-relaxed text-muted">
                  La sélection est mémorisée localement et suit les pages du poste.
                </p>
              </>
            )}
          </Panel>

          <Panel label="Zone sensible" title="Fermer la session" bodyClassName="p-5">
            <p className="text-[12px] leading-relaxed text-muted">
              La déconnexion efface le jeton du stockage local et ramène à la page de
              connexion. Aucune requête de révocation n&apos;est exposée par le service.
            </p>
            <Button
              variant="danger"
              className="mt-4 w-full"
              onClick={() => setConfirmLogout(true)}
            >
              <LogOut className="size-3.5" strokeWidth={1.5} />
              Se déconnecter
            </Button>
            <div className="mt-4 border-t border-line pt-4">
              <Chip tone="outline">Support</Chip>
              <p className="mt-2 text-[11.5px] leading-relaxed text-muted">
                Besoin d&apos;un rôle supplémentaire ? Les rôles RBAC sont portés par le
                service <span className="font-medium text-ink">identity-service</span>
                {isAdminRole(profile?.roles) ? " et administrables depuis le backoffice." : "."}
              </p>
              {isAdminRole(profile?.roles) ? (
                <Link
                  href="/app/admin"
                  className="mt-2 inline-flex items-center gap-1 text-[12px] font-medium text-clay hover:underline"
                >
                  Ouvrir le backoffice
                  <ArrowUpRight className="size-3" strokeWidth={1.5} />
                </Link>
              ) : null}
              <a
                href={`${API_URL}/swagger-ui.html`}
                target="_blank"
                rel="noreferrer"
                className="mt-2 flex items-center gap-1 text-[12px] font-medium text-clay hover:underline"
              >
                Ouvrir Swagger UI
                <ArrowUpRight className="size-3" strokeWidth={1.5} />
              </a>
            </div>
          </Panel>
        </div>
      </div>

      <ConfirmDialog
        open={confirmLogout}
        onOpenChange={setConfirmLogout}
        title="Se déconnecter ?"
        description="Le jeton local sera effacé immédiatement."
        confirmLabel="Se déconnecter"
        onConfirm={logout}
      />
    </div>
  );
}
