"use client";

import * as React from "react";
import Link from "next/link";
import useSWR from "swr";
import {
  ArrowUpRight,
  CalendarDays,
  ChartLine,
  Megaphone,
  ShoppingBag,
  TriangleAlert,
  Warehouse,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Panel, TableShell, Td, Th } from "@/components/app/panel";
import { StatusBadge } from "@/components/ui/badge";
import { EmptyState, ErrorState, Skeleton, TableSkeleton } from "@/components/ui/states";
import { Button } from "@/components/ui/button";
import { PlatformMark, platformLabel } from "@/components/ui/platform-mark";
import { useAuth } from "@/lib/auth";
import { fetcher, messageFrom } from "@/lib/api";
import {
  formatCompact,
  formatCurrency,
  formatDate,
  formatNumber,
  formatPercent,
} from "@/lib/utils";
import type {
  Campaign,
  DashboardKpis,
  InventoryItem,
  MarketingOverview,
  Order,
  PagedResponse,
  SpringPage,
} from "@/lib/types";

function greeting(): string {
  const hour = new Date().getHours();
  if (hour < 6) return "Encore debout";
  if (hour < 12) return "Bonjour";
  if (hour < 18) return "Bon après-midi";
  return "Bonsoir";
}

export default function TodayPage() {
  const { profile, session } = useAuth();
  const [dateLabel, setDateLabel] = React.useState("");

  React.useEffect(() => {
    setDateLabel(
      new Intl.DateTimeFormat("fr-FR", {
        weekday: "long",
        day: "numeric",
        month: "long",
      }).format(new Date()),
    );
  }, []);

  const overview = useSWR<MarketingOverview>("/api/v1/performance/overview", fetcher, {
    revalidateOnFocus: false,
  });
  const dashboard = useSWR<DashboardKpis>("/analytics/dashboard?period=MONTH", fetcher, {
    revalidateOnFocus: false,
  });
  const orders = useSWR<PagedResponse<Order>>("/api/v1/orders?page=0&size=5", fetcher, {
    revalidateOnFocus: false,
  });
  const lowStock = useSWR<InventoryItem[]>("/api/v1/inventory/low-stock", fetcher, {
    revalidateOnFocus: false,
  });
  const campaigns = useSWR<SpringPage<Campaign>>(
    "/api/v1/campaigns?page=0&size=4&sortBy=updatedAt&direction=desc",
    fetcher,
    { revalidateOnFocus: false },
  );

  const name = profile?.firstName || session?.email.split("@")[0] || "vous";
  const topPublications = overview.data?.topPublications?.slice(0, 3) ?? [];
  const activeCampaigns = campaigns.data?.content ?? [];

  return (
    <div>
      <PageHeader
        eyebrow="Tableau de bord"
        title={`${greeting()}, ${name}.`}
        description={
          dateLabel
            ? `${dateLabel} · vue agrégée de la boutique, des commandes et des canaux sociaux.`
            : "Vue agrégée de la boutique, des commandes et des canaux sociaux."
        }
        actions={
          <>
            <Button asChild variant="outline" size="sm">
              <Link href="/app/analytics">
                <ChartLine className="size-3.5" strokeWidth={1.5} />
                Analytique
              </Link>
            </Button>
            <Button asChild size="sm">
              <Link href="/app/campaigns">
                <Megaphone className="size-3.5" strokeWidth={1.5} />
                Nouvelle campagne
              </Link>
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="CA · mois en cours"
            value={dashboard.isLoading ? <Skeleton className="h-9 w-24" /> : formatCurrency(dashboard.data?.revenue ?? 0)}
            hint={`${formatNumber(dashboard.data?.orders ?? 0)} commande${(dashboard.data?.orders ?? 0) > 1 ? "s" : ""} sur la période`}
            accent="clay"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Commandes récentes"
            value={orders.isLoading ? <Skeleton className="h-9 w-16" /> : formatNumber(orders.data?.totalElements ?? 0)}
            hint="toutes périodes confondues"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Portée sociale · 90 j"
            value={
              overview.isLoading ? (
                <Skeleton className="h-9 w-20" />
              ) : (
                formatCompact(overview.data?.totalReach ?? 0)
              )
            }
            hint={`${formatPercent(overview.data?.overallEngagementRate ?? 0)} d'engagement`}
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Références sous seuil"
            value={
              lowStock.isLoading ? (
                <Skeleton className="h-9 w-12" />
              ) : (
                formatNumber(lowStock.data?.length ?? 0)
              )
            }
            hint={(lowStock.data?.length ?? 0) > 0 ? "réapprovisionnement à prévoir" : "stock sous contrôle"}
            accent={(lowStock.data?.length ?? 0) > 0 ? "vermilion" : "ink"}
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6 grid grid-cols-12 gap-6">
        <div className="col-span-12 space-y-6 xl:col-span-8">
          <Panel
            title="Commandes récentes"
            label="Commerce"
            action={
              <Link
                href="/app/orders"
                className="group inline-flex items-center gap-1.5 text-[12px] font-medium text-white/60 transition-colors hover:text-white"
              >
                Tout voir
                <ArrowUpRight className="size-3" strokeWidth={1.5} />
              </Link>
            }
            bodyClassName="overflow-hidden"
          >
            {orders.error ? (
              <div className="p-4">
                <ErrorState message={messageFrom(orders.error)} onRetry={() => orders.mutate()} />
              </div>
            ) : orders.isLoading ? (
              <TableSkeleton rows={5} columns={5} />
            ) : (orders.data?.content?.length ?? 0) === 0 ? (
              <EmptyState
                className="border-0"
                icon={<ShoppingBag className="size-6" strokeWidth={1.25} />}
                title="Aucune commande encore"
                description="Créez une commande depuis le module commerce pour voir le flux s'animer ici."
                action={
                  <Button asChild size="sm" variant="outline">
                    <Link href="/app/orders">Créer une commande</Link>
                  </Button>
                }
              />
            ) : (
              <TableShell minWidth={640} className="border-0 border-t-0">
                <thead>
                  <tr>
                    <Th>Commande</Th>
                    <Th>Client</Th>
                    <Th>Date</Th>
                    <Th className="text-right">Total</Th>
                    <Th>Statut</Th>
                  </tr>
                </thead>
                <tbody>
                  {orders.data?.content.map((order) => (
                    <tr key={order.orderId}>
                      <Td>
                        <Link
                          href="/app/orders"
                          className="num text-[12.5px] font-medium text-ink underline-offset-4 hover:underline"
                        >
                          {order.orderNumber}
                        </Link>
                      </Td>
                      <Td>
                        <span className="block text-[12.5px] text-ink">{order.customerName}</span>
                        <span className="block text-[11px] text-muted">{order.customerEmail}</span>
                      </Td>
                      <Td className="num text-[11.5px] text-muted">{formatDate(order.orderDate)}</Td>
                      <Td className="num text-right text-[12.5px] text-ink">
                        {formatCurrency(order.total)}
                      </Td>
                      <Td>
                        <StatusBadge status={order.status} />
                      </Td>
                    </tr>
                  ))}
                </tbody>
              </TableShell>
            )}
          </Panel>

          <Panel
            title="Stock sous le seuil"
            label="Alerte"
            action={
              <Link
                href="/app/inventory"
                className="group inline-flex items-center gap-1.5 text-[12px] font-medium text-white/60 transition-colors hover:text-white"
              >
                Ouvrir les stocks
                <ArrowUpRight className="size-3" strokeWidth={1.5} />
              </Link>
            }
          >
            {lowStock.error ? (
              <div className="p-4">
                <ErrorState message={messageFrom(lowStock.error)} onRetry={() => lowStock.mutate()} />
              </div>
            ) : lowStock.isLoading ? (
              <div className="space-y-2 p-4">
                <Skeleton className="h-10 w-full" />
                <Skeleton className="h-10 w-full" />
              </div>
            ) : (lowStock.data?.length ?? 0) === 0 ? (
              <div className="flex items-center gap-3 px-4 py-5">
                <Warehouse className="size-4 text-sage" strokeWidth={1.5} />
                <p className="text-[12.5px] text-muted">
                  Aucune référence sous le seuil. Le stock respire.
                </p>
              </div>
            ) : (
              <ul className="divide-y divide-line">
                {lowStock.data?.slice(0, 5).map((item) => (
                  <li key={item.id} className="flex items-center justify-between gap-4 px-4 py-3">
                    <div className="flex min-w-0 items-center gap-3">
                      <TriangleAlert className="size-3.5 shrink-0 text-vermilion" strokeWidth={1.5} />
                      <div className="min-w-0">
                        <p className="truncate text-[12.5px] text-ink">
                          Produit #{item.productId}
                        </p>
                        <p className="mt-0.5 text-[12px] text-white/55">
                          {item.sku || "Sans SKU"} · Seuil {item.minimumQuantity}
                        </p>
                      </div>
                    </div>
                    <span className="num shrink-0 text-[12.5px] font-medium text-vermilion">
                      {item.quantityAvailable} restant{item.quantityAvailable > 1 ? "s" : ""}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </Panel>
        </div>

        <div className="col-span-12 space-y-6 xl:col-span-4">
          <Panel
            title="Campagnes en cours"
            label="Marketing"
            action={
              <Link
                href="/app/campaigns"
                className="text-[12px] font-medium text-white/60 transition-colors hover:text-white"
              >
                Gérer
              </Link>
            }
          >
            {campaigns.error ? (
              <div className="p-4">
                <ErrorState message={messageFrom(campaigns.error)} onRetry={() => campaigns.mutate()} />
              </div>
            ) : campaigns.isLoading ? (
              <div className="space-y-2 p-4">
                <Skeleton className="h-12 w-full" />
                <Skeleton className="h-12 w-full" />
                <Skeleton className="h-12 w-full" />
              </div>
            ) : activeCampaigns.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Megaphone className="size-6" strokeWidth={1.25} />}
                title="Pas de campagne"
                description="Une campagne relie les contenus, les publications et la portée."
                action={
                  <Button asChild size="sm">
                    <Link href="/app/campaigns">Créer</Link>
                  </Button>
                }
              />
            ) : (
              <ul className="divide-y divide-line">
                {activeCampaigns.map((campaign) => (
                  <li key={campaign.id}>
                    <Link
                      href={`/app/campaigns/${campaign.id}`}
                      className="group block px-4 py-3 transition-colors hover:bg-bone-2/60"
                    >
                      <div className="flex items-start justify-between gap-3">
                        <span className="min-w-0">
                          <span className="block truncate text-[13.5px] font-medium text-white">
                            {campaign.name}
                          </span>
                          <span className="mt-0.5 block text-[12px] text-white/55">
                            {campaign.channel || "Multi-canal"} · {campaign.contentsCount} contenus
                          </span>
                        </span>
                        <StatusBadge status={campaign.status} />
                      </div>
                      <span className="mt-2.5 flex items-center justify-between text-[12px] text-white/55">
                        <span className="num">{campaign.publicationsCount} publications</span>
                        <span className="num font-medium text-white/90">{formatCurrency(campaign.budget)}</span>
                      </span>
                    </Link>
                  </li>
                ))}
              </ul>
            )}
          </Panel>

          <Panel title="Publications fortes" label="Portée">
            {overview.error ? (
              <div className="p-4">
                <ErrorState message={messageFrom(overview.error)} onRetry={() => overview.mutate()} />
              </div>
            ) : overview.isLoading ? (
              <div className="space-y-2 p-4">
                <Skeleton className="h-14 w-full" />
                <Skeleton className="h-14 w-full" />
              </div>
            ) : topPublications.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<CalendarDays className="size-6" strokeWidth={1.25} />}
                title="Pas encore de portée"
                description="Publiez un contenu pour commencer à mesurer."
                action={
                  <Button asChild size="sm" variant="outline">
                    <Link href="/app/publications">Calendrier</Link>
                  </Button>
                }
              />
            ) : (
              <ul className="divide-y divide-line">
                {topPublications.map((publication) => (
                  <li key={publication.id} className="px-4 py-3">
                    <div className="flex items-start gap-3">
                      <PlatformMark platform={publication.platform} />
                      <div className="min-w-0 flex-1">
                        <p className="truncate text-[12.5px] text-ink">{publication.contentTitle}</p>
                        <p className="font-sans text-[11.5px] text-white/55">
                          {platformLabel(publication.platform)} · {publication.campaignName}
                        </p>
                      </div>
                    </div>
                    <div className="mt-2 flex items-center gap-4 text-[12px] text-white/55">
                      <span>
                        Portée{" "}
                        <span className="num font-medium text-white/90">
                          {formatCompact(publication.latestMetrics?.reach ?? 0)}
                        </span>
                      </span>
                      <span>
                        Likes{" "}
                        <span className="num font-medium text-white/90">
                          {formatCompact(publication.latestMetrics?.likes ?? 0)}
                        </span>
                      </span>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </Panel>
        </div>
      </div>

      <div className="mt-6 grid gap-3 sm:grid-cols-3">
        {[
          { href: "/app/orders", label: "Créer une commande", note: "Client, articles, livraison", icon: ShoppingBag },
          { href: "/app/inventory", label: "Ajuster le stock", note: "Entrée, sortie, seuil", icon: Warehouse },
          { href: "/app/copilot", label: "Ouvrir le copilote", note: "Naming, copy, stratégie", icon: ArrowUpRight },
        ].map((action) => {
          const Icon = action.icon;
          return (
            <Link
              key={action.href}
              href={action.href}
              className="group flex items-center justify-between rounded-2xl border border-white/10 bg-[#0f1715]/60 px-5 py-4 backdrop-blur-xl transition-all hover:border-white/25 hover:bg-white/[0.07]"
            >
              <span>
                <span className="block text-[13.5px] font-medium text-white">{action.label}</span>
                <span className="mt-0.5 block text-[12px] text-white/55">
                  {action.note}
                </span>
              </span>
              <Icon className="size-4 text-white/50 transition-colors group-hover:text-clay" strokeWidth={1.6} />
            </Link>
          );
        })}
      </div>
    </div>
  );
}
