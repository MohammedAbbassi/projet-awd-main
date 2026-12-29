"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import {
  ChartLine,
  CircleCheck,
  Clock,
  FileText,
  RefreshCw,
  TriangleAlert,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Panel } from "@/components/app/panel";
import { AnalyticsManager } from "@/components/app/analytics-manager";
import { AreaChart, BarList } from "@/components/ui/chart";
import { Button } from "@/components/ui/button";
import { Field, Input } from "@/components/ui/field";
import { SelectField } from "@/components/ui/select";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/states";
import { StatusBadge } from "@/components/ui/badge";
import { useActiveStore } from "@/lib/use-store";
import { useAuth } from "@/lib/auth";
import { hasAnyRole, isAdmin as isAdminRole, ROLE_ADMIN, ROLE_SELLER } from "@/lib/roles";
import { apiFetch, fetcher, messageFrom, qs } from "@/lib/api";
import {
  formatCompact,
  formatCurrency,
  formatDate,
  formatNumber,
  formatShortDate,
} from "@/lib/utils";
import type {
  DashboardKpis,
  ReportAccepted,
  ReportDetail,
  SalesPoint,
} from "@/lib/types";

const PERIODS = [
  { value: "TODAY", label: "Aujourd'hui" },
  { value: "WEEK", label: "7 jours" },
  { value: "MONTH", label: "30 jours" },
  { value: "QUARTER", label: "Trimestre" },
  { value: "YEAR", label: "Année" },
];

const GROUP_BY = [
  { value: "DAY", label: "Par jour" },
  { value: "WEEK", label: "Par semaine" },
  { value: "MONTH", label: "Par mois" },
];

const REPORT_TYPES = [
  { value: "SUMMARY", label: "Synthèse" },
  { value: "SALES", label: "Ventes" },
  { value: "KPI", label: "KPI" },
  { value: "INVENTORY", label: "Inventaire" },
  { value: "AUDIENCE", label: "Audience" },
];

const REPORT_PERIODS = [
  { value: "DAILY", label: "Quotidien" },
  { value: "WEEKLY", label: "Hebdomadaire" },
  { value: "MONTHLY", label: "Mensuel" },
  { value: "QUARTERLY", label: "Trimestriel" },
  { value: "YEARLY", label: "Annuel" },
];

function isoDate(date: Date): string {
  const copy = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return copy.toISOString().slice(0, 10);
}

function defaultRange(days: number): { from: string; to: string } {
  const to = new Date();
  const from = new Date();
  from.setDate(from.getDate() - (days - 1));
  return { from: isoDate(from), to: isoDate(to) };
}

export default function AnalyticsPage() {
  const { store, isLoading: storesLoading } = useActiveStore();
  const { session, profile } = useAuth();
  const roles = profile?.roles ?? session?.roles ?? [];
  const isBackoffice = isAdminRole(roles);
  const canGenerateReports = hasAnyRole(roles, [ROLE_SELLER, ROLE_ADMIN]);
  const [period, setPeriod] = React.useState("MONTH");
  const [groupBy, setGroupBy] = React.useState("DAY");
  const [range, setRange] = React.useState<{ from: string; to: string }>({ from: "", to: "" });
  const [reportType, setReportType] = React.useState("SUMMARY");
  const [reportPeriod, setReportPeriod] = React.useState("MONTHLY");
  const [reportBusy, setReportBusy] = React.useState(false);
  const [report, setReport] = React.useState<ReportAccepted | null>(null);
  const [reportDetail, setReportDetail] = React.useState<ReportDetail | null>(null);

  React.useEffect(() => {
    setRange(defaultRange(30));
  }, []);

  const dashboard = useSWR<DashboardKpis>(
    store
      ? `/analytics/dashboard${qs({ storeId: store.id, period })}`
      : storesLoading
        ? null
        : `/analytics/dashboard${qs({ period })}`,
    fetcher,
  );

  const sales = useSWR<SalesPoint[]>(
    range.from
      ? `/analytics/sales${qs({ from: range.from, to: range.to, groupBy })}`
      : null,
    fetcher,
  );

  const series = React.useMemo(
    () =>
      (sales.data ?? []).map((point) => ({
        label: point.period ? formatShortDate(point.period) : "—",
        value: Number(point.revenue) || 0,
      })),
    [sales.data],
  );

  const ordersSeries = React.useMemo(
    () =>
      (sales.data ?? []).map((point) => ({
        label: point.period ? formatShortDate(point.period) : "—",
        value: Number(point.orders) || 0,
      })),
    [sales.data],
  );

  const topProducts = dashboard.data?.topProducts ?? [];
  const averageBasket =
    dashboard.data && dashboard.data.orders > 0
      ? dashboard.data.revenue / dashboard.data.orders
      : 0;

  async function generateReport() {
    setReportBusy(true);
    setReport(null);
    setReportDetail(null);
    try {
      const accepted = await apiFetch<ReportAccepted>("/reports", {
        method: "POST",
        body: { type: reportType, period: reportPeriod },
      });
      setReport(accepted);
      let detail: ReportDetail | null = null;
      for (let attempt = 0; attempt < 15; attempt += 1) {
        await new Promise((resolve) => window.setTimeout(resolve, 500));
        detail = await apiFetch<ReportDetail>(`/reports/${accepted.reportId}`);
        setReportDetail(detail);
        if (detail.status !== "PROCESSING") break;
      }
      if (detail?.status === "COMPLETED") {
        toast.success("Rapport généré", {
          description: `${detail.title} · ${detail.exportFormat ?? "JSON"}`,
        });
      } else if (detail?.status === "FAILED") {
        toast.error("La génération du rapport a échoué.");
      }
    } catch (error) {
      toast.error("Rapport non généré", { description: messageFrom(error) });
    } finally {
      setReportBusy(false);
    }
  }

  return (
    <div>
      <PageHeader
        eyebrow="Analytique · commerce"
        title="Vos performances."
        description="Chiffre d'affaires, commandes et meilleures ventes mis à jour en continu."
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                dashboard.mutate();
                sales.mutate();
              }}
            >
              <RefreshCw className="size-3.5" strokeWidth={1.5} />
              Rafraîchir
            </Button>
            <Button asChild size="sm" variant="clay">
              <a href="#rapports">
                <FileText className="size-3.5" strokeWidth={1.5} />
                Générer un rapport
              </a>
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Chiffre d'affaires"
            value={
              dashboard.isLoading ? (
                <Skeleton className="h-10 w-28" />
              ) : (
                formatCurrency(dashboard.data?.revenue ?? 0)
              )
            }
            hint={`période ${PERIODS.find((item) => item.value === period)?.label.toLowerCase() ?? period}`}
            accent="clay"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Commandes"
            value={
              dashboard.isLoading ? (
                <Skeleton className="h-10 w-16" />
              ) : (
                formatNumber(dashboard.data?.orders ?? 0)
              )
            }
            hint="commandes comptabilisées"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Panier moyen"
            value={
              dashboard.isLoading ? (
                <Skeleton className="h-10 w-24" />
              ) : (
                formatCurrency(averageBasket)
              )
            }
            hint="CA / commandes sur la période"
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Références vendues"
            value={
              dashboard.isLoading ? (
                <Skeleton className="h-10 w-12" />
              ) : (
                formatNumber(topProducts.length)
              )
            }
            hint={
              topProducts[0]
                ? `meilleure : ${topProducts[0].productName}`
                : "aucune vente enregistrée"
            }
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6 grid grid-cols-12 gap-6">
        <div className="col-span-12 xl:col-span-8">
          <Panel
            label="Série de ventes"
            title="Chiffre d'affaires par période"
            action={
              <SelectField
                value={groupBy}
                onValueChange={setGroupBy}
                options={GROUP_BY}
                className="h-8 w-[132px] text-[11px]"
                aria-label="Granularité"
              />
            }
            bodyClassName="p-4"
          >
            <div className="mb-4 grid gap-3 sm:grid-cols-[1fr_1fr_auto] sm:items-end">
              <Field label="Du" htmlFor="sales-from">
                <Input
                  id="sales-from"
                  type="date"
                  value={range.from}
                  max={range.to || undefined}
                  onChange={(event) =>
                    setRange((current) => ({ ...current, from: event.target.value }))
                  }
                  className="h-9 text-[13px]"
                />
              </Field>
              <Field label="Au" htmlFor="sales-to">
                <Input
                  id="sales-to"
                  type="date"
                  value={range.to}
                  min={range.from || undefined}
                  onChange={(event) =>
                    setRange((current) => ({ ...current, to: event.target.value }))
                  }
                  className="h-9 text-[13px]"
                />
              </Field>
              <span className="label pb-3">
                {sales.data ? `${sales.data.length} points` : "—"}
              </span>
            </div>

            {sales.error ? (
              <ErrorState message={messageFrom(sales.error)} onRetry={() => sales.mutate()} />
            ) : sales.isLoading || !range.from ? (
              <Skeleton className="h-[260px] w-full" />
            ) : series.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<ChartLine className="size-6" strokeWidth={1.25} />}
                title="Pas encore de ventes"
                description="La série apparaîtra dès la première commande rattachée à cette boutique."
              />
            ) : (
              <>
                <AreaChart id="sales" data={series} height={260} />
                <div className="mt-6 border-t border-line pt-4">
                  <p className="label mb-3">Volume de commandes</p>
                  <div className="flex h-20 items-end gap-1.5">
                    {ordersSeries.map((point, index) => {
                      const max = Math.max(...ordersSeries.map((item) => item.value), 1);
                      return (
                        <div
                          key={`${point.label}-${index}`}
                          className="group relative flex h-full flex-1 flex-col justify-end"
                        >
                          <div
                            className="w-full rounded-t-md bg-gradient-to-t from-[#008060]/70 to-[#34d399] opacity-85 transition-opacity group-hover:opacity-100"
                            style={{ height: `${Math.max(4, (point.value / max) * 100)}%` }}
                          />
                          <span className="pointer-events-none absolute -top-7 left-1/2 hidden -translate-x-1/2 whitespace-nowrap rounded-md border border-white/15 bg-[#0e1614] px-2 py-0.5 text-[11px] tabular-nums text-white group-hover:block">
                            {formatNumber(point.value)}
                          </span>
                        </div>
                      );
                    })}
                  </div>
                  <div className="mt-2 flex justify-between border-t border-line pt-2 text-[11px] tabular-nums text-muted">
                    <span>{ordersSeries[0]?.label ?? "—"}</span>
                    <span>{ordersSeries[ordersSeries.length - 1]?.label ?? "—"}</span>
                  </div>
                </div>
              </>
            )}
          </Panel>

          <div className="mt-6">
            <Panel
              label="Références"
              title="Meilleures ventes"
              bodyClassName="p-4"
            >
              {dashboard.error ? (
                <ErrorState message={messageFrom(dashboard.error)} onRetry={() => dashboard.mutate()} />
              ) : dashboard.isLoading ? (
                <div className="space-y-3">
                  <Skeleton className="h-8 w-full" />
                  <Skeleton className="h-8 w-full" />
                  <Skeleton className="h-8 w-full" />
                </div>
              ) : topProducts.length === 0 ? (
                <EmptyState
                  className="border-0"
                  title="Aucune référence vendue"
                  description="Les produits qui sortent s'afficheront ici, classés par revenu."
                />
              ) : (
                <div className="space-y-6">
                  <BarList
                    items={topProducts.map((product) => ({
                      label: product.productName,
                      value: Number(product.revenue) || 0,
                      hint: `×${formatNumber(product.quantitySold)}`,
                    }))}
                  />
                  <div className="border-t border-line pt-4">
                    <div className="grid grid-cols-3 gap-4 text-[11px] font-medium uppercase tracking-[0.06em] text-muted">
                      <span>Référence</span>
                      <span className="text-right">Quantité</span>
                      <span className="text-right">Revenu</span>
                    </div>
                    <ul className="mt-2 divide-y divide-line">
                      {topProducts.map((product) => (
                        <li
                          key={product.productName}
                          className="grid grid-cols-3 gap-4 py-2.5 text-[12.5px]"
                        >
                          <span className="truncate text-ink">{product.productName}</span>
                          <span className="num text-right text-[12.5px] text-muted">
                            {formatNumber(product.quantitySold)}
                          </span>
                          <span className="num text-right text-[12.5px] font-medium text-ink">
                            {formatCurrency(Number(product.revenue) || 0)}
                          </span>
                        </li>
                      ))}
                    </ul>
                  </div>
                </div>
              )}
            </Panel>
          </div>
        </div>

        <div className="col-span-12 space-y-6 xl:col-span-4">
          <Panel label="Période" title="Lecture du tableau" bodyClassName="p-4">
            <div className="space-y-4">
              <Field label="Fenêtre du tableau de bord">
                <SelectField value={period} onValueChange={setPeriod} options={PERIODS} />
              </Field>
              <div className="flex items-center justify-between rounded-xl border border-white/10 bg-white/[0.04] px-3.5 py-2.5">
                <span className="label">Boutique</span>
                <span className="text-[12.5px] font-medium text-white">{store?.name ?? "toutes"}</span>
              </div>
              <div className="flex items-center justify-between rounded-xl border border-white/10 bg-white/[0.04] px-3.5 py-2.5">
                <span className="label">Mise à jour</span>
                <span className="text-[12px] font-medium text-[#34d399]">
                  Temps réel
                </span>
              </div>
              <p className="text-[11.5px] leading-relaxed text-muted">
                Le tableau de bord agrège les commandes du service commerce. La série de
                ventes est calculée sur la fenêtre choisie, indépendamment du sélecteur de
                période.
              </p>
            </div>
          </Panel>

          {canGenerateReports ? (
          <Panel label="Rapports" title="Générer un rapport" bodyClassName="p-4" className="scroll-mt-24" >
            <div id="rapports" className="space-y-4">
              <Field label="Type de rapport">
                <SelectField value={reportType} onValueChange={setReportType} options={REPORT_TYPES} />
              </Field>
              <Field label="Période" hint="DAILY → YEARLY">
                <SelectField
                  value={reportPeriod}
                  onValueChange={setReportPeriod}
                  options={REPORT_PERIODS}
                />
              </Field>
              <Button className="w-full" onClick={generateReport} loading={reportBusy}>
                <FileText className="size-3.5" strokeWidth={1.5} />
                Lancer la génération
              </Button>

              {report ? (
                <div className="border border-line p-3">
                  <div className="flex items-center justify-between">
                    <span className="label">Rapport #{report.reportId}</span>
                    <StatusBadge status={reportDetail?.status ?? report.status} />
                  </div>
                  {reportDetail ? (
                    <dl className="mt-3 space-y-2 text-[12px]">
                      <div className="flex justify-between gap-3">
                        <dt className="text-muted">Titre</dt>
                        <dd className="text-right text-ink">{reportDetail.title}</dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-muted">Type</dt>
                        <dd className="text-[12px] text-ink">{reportDetail.type}</dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-muted">Période</dt>
                        <dd className="text-[12px] text-ink">{reportDetail.period}</dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-muted">Généré</dt>
                        <dd className="num text-[12px] text-ink">
                          {formatDate(reportDetail.generatedAt)}
                        </dd>
                      </div>
                      <div className="flex justify-between gap-3">
                        <dt className="text-muted">Format</dt>
                        <dd className="text-[12px] text-ink">
                          {reportDetail.exportFormat ?? "—"}
                        </dd>
                      </div>
                    </dl>
                  ) : (
                    <p className="mt-2 flex items-center gap-2 text-[11.5px] text-muted">
                      <Clock className="size-3.5" strokeWidth={1.5} />
                      Traitement asynchrone en cours…
                    </p>
                  )}
                  {reportDetail?.kpis && reportDetail.kpis.length > 0 ? (
                    <div className="mt-3 border-t border-line pt-3">
                      <p className="label mb-2">Indicateurs</p>
                      <ul className="space-y-1.5">
                        {reportDetail.kpis.map((kpi) => (
                          <li
                            key={kpi.id}
                            className="flex items-center justify-between gap-3 text-[12px]"
                          >
                            <span className="text-muted">{kpi.name}</span>
                            <span className="num font-medium text-ink">
                              {formatNumber(Number(kpi.value) || 0)}
                              {kpi.unit ? ` ${kpi.unit}` : ""}
                            </span>
                          </li>
                        ))}
                      </ul>
                    </div>
                  ) : null}
                </div>
              ) : (
                <p className="text-[11.5px] leading-relaxed text-muted">
                  Le service accepte la demande (202) puis produit le rapport en tâche de
                  fond. Cette carte interroge l&apos;état jusqu&apos;à la fin du traitement.
                </p>
              )}

              {reportDetail?.status === "COMPLETED" ? (
                <p className="flex items-center gap-2 text-[12px] font-medium text-sage">
                  <CircleCheck className="size-3.5" strokeWidth={1.5} />
                  Rapport prêt
                </p>
              ) : null}
              {reportDetail?.status === "FAILED" ? (
                <p className="flex items-center gap-2 text-[12px] font-medium text-vermilion">
                  <TriangleAlert className="size-3.5" strokeWidth={1.5} />
                  Génération échouée
                </p>
              ) : null}
            </div>
          </Panel>
          ) : (
            <Panel label="Rapports" title="Lecture seule" bodyClassName="p-4">
              <p className="text-[12px] leading-relaxed text-muted">
                Votre espace <span className="font-medium text-white">Frontoffice débutant</span>{" "}
                consulte les tableaux de bord et les séries de ventes. La génération de
                rapports est réservée aux vendeurs et au backoffice administrateur.
              </p>
            </Panel>
          )}

          <Panel label="Sources" title="Ce que mesure le poste" bodyClassName="p-4">
            <ul className="space-y-3">
              {[
                {
                  label: "Chiffre d'affaires",
                  value: formatCompact(dashboard.data?.revenue ?? 0),
                  note: "commandes non annulées",
                },
                {
                  label: "Volume",
                  value: formatNumber(dashboard.data?.orders ?? 0),
                  note: "toutes références",
                },
                {
                  label: "Points de série",
                  value: formatNumber(sales.data?.length ?? 0),
                  note: `granularité ${groupBy.toLowerCase()}`,
                },
              ].map((row) => (
                <li key={row.label} className="flex items-center justify-between gap-3 border-b border-line pb-2.5 last:border-0 last:pb-0">
                  <span>
                    <span className="block text-[12.5px] text-ink">{row.label}</span>
                    <span className="block text-[11.5px] text-white/55">
                      {row.note}
                    </span>
                  </span>
                  <span className="num text-[12.5px] font-medium text-ink">{row.value}</span>
                </li>
              ))}
            </ul>
          </Panel>
        </div>
      </div>

      {isBackoffice ? <AnalyticsManager storeId={store?.id ?? null} /> : null}
    </div>
  );
}
