"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import { Pencil, Plus, Trash2, X } from "lucide-react";
import { Panel } from "@/components/app/panel";
import { Button } from "@/components/ui/button";
import { Field, Input } from "@/components/ui/field";
import { SelectField } from "@/components/ui/select";
import { EmptyState, ErrorState, Skeleton } from "@/components/ui/states";
import { StatusBadge } from "@/components/ui/badge";
import { apiFetch, fetcher, messageFrom } from "@/lib/api";
import { formatDate, formatNumber } from "@/lib/utils";
import type { DashboardConfig, Metric, ReportDetail } from "@/lib/types";

const REPORT_STATUSES = [
  { value: "PROCESSING", label: "En traitement" },
  { value: "COMPLETED", label: "Terminé" },
  { value: "FAILED", label: "Échoué" },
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

/**
 * CRUD management panels for the persisted analytics resources:
 * reports (list / update / delete), dashboards and KPI metrics.
 */
export function AnalyticsManager({ storeId }: { storeId?: number | null }) {
  const reports = useSWR<ReportDetail[]>("/reports", fetcher);
  const dashboards = useSWR<DashboardConfig[]>("/dashboards", fetcher);
  const metrics = useSWR<Metric[]>("/metrics", fetcher);

  const [busyId, setBusyId] = React.useState<string | null>(null);

  // Dashboard form
  const [dashName, setDashName] = React.useState("");
  const [dashStoreId, setDashStoreId] = React.useState("");
  const [editingDashboard, setEditingDashboard] = React.useState<number | null>(null);

  // Metric form
  const [metricName, setMetricName] = React.useState("");
  const [metricValue, setMetricValue] = React.useState("");
  const [metricUnit, setMetricUnit] = React.useState("TND");
  const [metricStoreId, setMetricStoreId] = React.useState("");
  const [editingMetric, setEditingMetric] = React.useState<number | null>(null);

  React.useEffect(() => {
    if (!dashStoreId && storeId) setDashStoreId(String(storeId));
    if (!metricStoreId && storeId) setMetricStoreId(String(storeId));
  }, [storeId, dashStoreId, metricStoreId]);

  async function updateReportStatus(reportId: number, status: string) {
    setBusyId(`report-${reportId}`);
    try {
      await apiFetch(`/reports/${reportId}`, { method: "PUT", body: { status } });
      await reports.mutate();
      toast.success(`Rapport #${reportId} mis à jour`);
    } catch (error) {
      toast.error("Mise à jour impossible", { description: messageFrom(error) });
    } finally {
      setBusyId(null);
    }
  }

  async function updateReportType(reportId: number, type: string, period: string) {
    setBusyId(`report-${reportId}`);
    try {
      await apiFetch(`/reports/${reportId}`, { method: "PUT", body: { type, period } });
      await reports.mutate();
      toast.success(`Rapport #${reportId} mis à jour`);
    } catch (error) {
      toast.error("Mise à jour impossible", { description: messageFrom(error) });
    } finally {
      setBusyId(null);
    }
  }

  async function deleteReport(reportId: number) {
    setBusyId(`report-${reportId}`);
    try {
      await apiFetch(`/reports/${reportId}`, { method: "DELETE" });
      await reports.mutate();
      toast.success(`Rapport #${reportId} supprimé`);
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    } finally {
      setBusyId(null);
    }
  }

  async function submitDashboard(event: React.FormEvent) {
    event.preventDefault();
    if (!dashName.trim()) {
      toast.error("Le nom du tableau de bord est requis.");
      return;
    }
    setBusyId("dashboard-form");
    try {
      const payload = {
        name: dashName.trim(),
        storeId: dashStoreId ? Number(dashStoreId) : null,
      };
      if (editingDashboard !== null) {
        await apiFetch(`/dashboards/${editingDashboard}`, { method: "PUT", body: payload });
        toast.success("Tableau de bord mis à jour");
      } else {
        await apiFetch("/dashboards", { method: "POST", body: payload });
        toast.success("Tableau de bord créé");
      }
      setDashName("");
      setEditingDashboard(null);
      await dashboards.mutate();
    } catch (error) {
      toast.error("Enregistrement impossible", { description: messageFrom(error) });
    } finally {
      setBusyId(null);
    }
  }

  async function deleteDashboard(id: number) {
    setBusyId(`dashboard-${id}`);
    try {
      await apiFetch(`/dashboards/${id}`, { method: "DELETE" });
      await dashboards.mutate();
      if (editingDashboard === id) {
        setEditingDashboard(null);
        setDashName("");
      }
      toast.success("Tableau de bord supprimé");
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    } finally {
      setBusyId(null);
    }
  }

  async function submitMetric(event: React.FormEvent) {
    event.preventDefault();
    if (!metricName.trim() || metricValue === "" || !metricUnit.trim()) {
      toast.error("Nom, valeur et unité sont requis.");
      return;
    }
    setBusyId("metric-form");
    try {
      const payload = {
        name: metricName.trim(),
        value: Number(metricValue),
        unit: metricUnit.trim(),
        storeId: metricStoreId ? Number(metricStoreId) : null,
      };
      if (editingMetric !== null) {
        await apiFetch(`/metrics/${editingMetric}`, { method: "PUT", body: payload });
        toast.success("Métrique mise à jour");
      } else {
        await apiFetch("/metrics", { method: "POST", body: payload });
        toast.success("Métrique créée");
      }
      setMetricName("");
      setMetricValue("");
      setMetricUnit("TND");
      setEditingMetric(null);
      await metrics.mutate();
    } catch (error) {
      toast.error("Enregistrement impossible", { description: messageFrom(error) });
    } finally {
      setBusyId(null);
    }
  }

  async function deleteMetric(id: number) {
    setBusyId(`metric-${id}`);
    try {
      await apiFetch(`/metrics/${id}`, { method: "DELETE" });
      await metrics.mutate();
      if (editingMetric === id) {
        setEditingMetric(null);
        setMetricName("");
        setMetricValue("");
      }
      toast.success("Métrique supprimée");
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="mt-6 grid grid-cols-12 gap-6">
      {/* Reports list / update / delete */}
      <div className="col-span-12 xl:col-span-5">
        <Panel
          label="CRUD · rapports"
          title="Rapports enregistrés"
          bodyClassName="p-4"
          action={
            <Button variant="ghost" size="sm" onClick={() => reports.mutate()}>
              Actualiser
            </Button>
          }
        >
          {reports.error ? (
            <ErrorState message={messageFrom(reports.error)} onRetry={() => reports.mutate()} />
          ) : reports.isLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-10 w-full" />
            </div>
          ) : (reports.data ?? []).length === 0 ? (
            <EmptyState
              className="border-0"
              title="Aucun rapport"
              description="Les rapports générés apparaîtront ici."
            />
          ) : (
            <ul className="max-h-[420px] space-y-3 overflow-y-auto pr-1">
              {(reports.data ?? []).map((item) => (
                <li key={item.reportId} className="rounded-xl border border-line p-3">
                  <div className="flex items-start justify-between gap-3">
                    <div className="min-w-0">
                      <p className="truncate text-[12.5px] font-medium text-ink">
                        #{item.reportId} · {item.title}
                      </p>
                      <p className="mt-0.5 text-[11px] text-muted">
                        {item.type} · {item.period} · {item.exportFormat || "JSON"} ·{" "}
                        {formatDate(item.generatedAt)}
                      </p>
                    </div>
                    <StatusBadge status={item.status} />
                  </div>
                  <div className="mt-3 grid gap-2 sm:grid-cols-2">
                    <SelectField
                      value={item.type}
                      onValueChange={(value) =>
                        updateReportType(item.reportId, value, item.period)
                      }
                      options={REPORT_TYPES}
                      className="h-8 text-[11px]"
                      aria-label={`Type du rapport ${item.reportId}`}
                    />
                    <SelectField
                      value={item.period}
                      onValueChange={(value) =>
                        updateReportType(item.reportId, item.type, value)
                      }
                      options={REPORT_PERIODS}
                      className="h-8 text-[11px]"
                      aria-label={`Période du rapport ${item.reportId}`}
                    />
                    <SelectField
                      value={item.status}
                      onValueChange={(value) => updateReportStatus(item.reportId, value)}
                      options={REPORT_STATUSES}
                      className="h-8 text-[11px]"
                      aria-label={`Statut du rapport ${item.reportId}`}
                    />
                    <Button
                      variant="outline"
                      size="sm"
                      loading={busyId === `report-${item.reportId}`}
                      onClick={() => deleteReport(item.reportId)}
                    >
                      <Trash2 className="size-3.5" strokeWidth={1.5} />
                      Supprimer
                    </Button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Panel>
      </div>

      {/* Dashboards CRUD */}
      <div className="col-span-12 xl:col-span-3">
        <Panel label="CRUD · dashboards" title="Tableaux de bord" bodyClassName="p-4">
          <form className="space-y-3" onSubmit={submitDashboard}>
            <Field label="Nom" htmlFor="dashboard-name">
              <Input
                id="dashboard-name"
                value={dashName}
                onChange={(event) => setDashName(event.target.value)}
                placeholder="Tableau de bord boutique"
                className="h-9 text-[13px]"
              />
            </Field>
            <Field label="Boutique (id)" htmlFor="dashboard-store">
              <Input
                id="dashboard-store"
                type="number"
                min={1}
                value={dashStoreId}
                onChange={(event) => setDashStoreId(event.target.value)}
                placeholder="1"
                className="h-9 text-[13px]"
              />
            </Field>
            <div className="flex gap-2">
              <Button type="submit" size="sm" loading={busyId === "dashboard-form"}>
                {editingDashboard !== null ? (
                  <Pencil className="size-3.5" strokeWidth={1.5} />
                ) : (
                  <Plus className="size-3.5" strokeWidth={1.5} />
                )}
                {editingDashboard !== null ? "Mettre à jour" : "Créer"}
              </Button>
              {editingDashboard !== null ? (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={() => {
                    setEditingDashboard(null);
                    setDashName("");
                  }}
                >
                  <X className="size-3.5" strokeWidth={1.5} />
                  Annuler
                </Button>
              ) : null}
            </div>
          </form>

          <div className="mt-4 border-t border-line pt-4">
            {dashboards.error ? (
              <ErrorState
                message={messageFrom(dashboards.error)}
                onRetry={() => dashboards.mutate()}
              />
            ) : dashboards.isLoading ? (
              <Skeleton className="h-16 w-full" />
            ) : (dashboards.data ?? []).length === 0 ? (
              <p className="text-[12px] text-muted">Aucun tableau de bord configuré.</p>
            ) : (
              <ul className="max-h-64 space-y-2 overflow-y-auto pr-1">
                {(dashboards.data ?? []).map((item) => (
                  <li key={item.id} className="rounded-xl border border-line p-2.5">
                    <div className="flex items-center justify-between gap-2">
                      <div className="min-w-0">
                        <p className="truncate text-[12.5px] font-medium text-ink">{item.name}</p>
                        <p className="text-[11px] text-muted">
                          #{item.id} · boutique {item.storeId ?? "toutes"} · {item.reportCount}{" "}
                          rapport{item.reportCount > 1 ? "s" : ""}
                        </p>
                      </div>
                      <div className="flex shrink-0 items-center gap-1">
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Modifier ${item.name}`}
                          onClick={() => {
                            setEditingDashboard(item.id);
                            setDashName(item.name);
                            setDashStoreId(item.storeId ? String(item.storeId) : "");
                          }}
                        >
                          <Pencil className="size-3.5" strokeWidth={1.5} />
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Supprimer ${item.name}`}
                          loading={busyId === `dashboard-${item.id}`}
                          onClick={() => deleteDashboard(item.id)}
                        >
                          <Trash2 className="size-3.5" strokeWidth={1.5} />
                        </Button>
                      </div>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </Panel>
      </div>

      {/* Metrics CRUD */}
      <div className="col-span-12 xl:col-span-4">
        <Panel label="CRUD · métriques" title="KPI / Métriques" bodyClassName="p-4">
          <form className="space-y-3" onSubmit={submitMetric}>
            <div className="grid grid-cols-2 gap-3">
              <Field label="Nom" htmlFor="metric-name">
                <Input
                  id="metric-name"
                  value={metricName}
                  onChange={(event) => setMetricName(event.target.value)}
                  placeholder="TOTAL_REVENUE"
                  className="h-9 text-[13px]"
                />
              </Field>
              <Field label="Unité" htmlFor="metric-unit">
                <Input
                  id="metric-unit"
                  value={metricUnit}
                  onChange={(event) => setMetricUnit(event.target.value)}
                  placeholder="TND"
                  className="h-9 text-[13px]"
                />
              </Field>
              <Field label="Valeur" htmlFor="metric-value">
                <Input
                  id="metric-value"
                  type="number"
                  step="any"
                  value={metricValue}
                  onChange={(event) => setMetricValue(event.target.value)}
                  placeholder="128400"
                  className="h-9 text-[13px]"
                />
              </Field>
              <Field label="Boutique (id)" htmlFor="metric-store">
                <Input
                  id="metric-store"
                  type="number"
                  min={1}
                  value={metricStoreId}
                  onChange={(event) => setMetricStoreId(event.target.value)}
                  placeholder="1"
                  className="h-9 text-[13px]"
                />
              </Field>
            </div>
            <div className="flex gap-2">
              <Button type="submit" size="sm" loading={busyId === "metric-form"}>
                {editingMetric !== null ? (
                  <Pencil className="size-3.5" strokeWidth={1.5} />
                ) : (
                  <Plus className="size-3.5" strokeWidth={1.5} />
                )}
                {editingMetric !== null ? "Mettre à jour" : "Créer"}
              </Button>
              {editingMetric !== null ? (
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={() => {
                    setEditingMetric(null);
                    setMetricName("");
                    setMetricValue("");
                    setMetricUnit("TND");
                  }}
                >
                  <X className="size-3.5" strokeWidth={1.5} />
                  Annuler
                </Button>
              ) : null}
            </div>
          </form>

          <div className="mt-4 border-t border-line pt-4">
            {metrics.error ? (
              <ErrorState message={messageFrom(metrics.error)} onRetry={() => metrics.mutate()} />
            ) : metrics.isLoading ? (
              <Skeleton className="h-16 w-full" />
            ) : (metrics.data ?? []).length === 0 ? (
              <p className="text-[12px] text-muted">Aucune métrique enregistrée.</p>
            ) : (
              <ul className="max-h-64 space-y-2 overflow-y-auto pr-1">
                {(metrics.data ?? []).map((item) => (
                  <li key={item.id} className="rounded-xl border border-line p-2.5">
                    <div className="flex items-center justify-between gap-2">
                      <div className="min-w-0">
                        <p className="truncate text-[12.5px] font-medium text-ink">{item.name}</p>
                        <p className="num text-[11px] text-muted">
                          {formatNumber(Number(item.value) || 0)} {item.unit} · boutique{" "}
                          {item.storeId ?? "toutes"}
                        </p>
                      </div>
                      <div className="flex shrink-0 items-center gap-1">
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Modifier ${item.name}`}
                          onClick={() => {
                            setEditingMetric(item.id);
                            setMetricName(item.name);
                            setMetricValue(String(item.value));
                            setMetricUnit(item.unit);
                            setMetricStoreId(item.storeId ? String(item.storeId) : "");
                          }}
                        >
                          <Pencil className="size-3.5" strokeWidth={1.5} />
                        </Button>
                        <Button
                          variant="ghost"
                          size="sm"
                          aria-label={`Supprimer ${item.name}`}
                          loading={busyId === `metric-${item.id}`}
                          onClick={() => deleteMetric(item.id)}
                        >
                          <Trash2 className="size-3.5" strokeWidth={1.5} />
                        </Button>
                      </div>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </Panel>
      </div>
    </div>
  );
}
