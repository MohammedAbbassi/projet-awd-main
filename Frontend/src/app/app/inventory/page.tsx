"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import {
  ArrowDownUp,
  Boxes,
  History,
  Plus,
  Search,
  SlidersHorizontal,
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
import {
  EmptyState,
  ErrorState,
  Pagination,
  TableSkeleton,
} from "@/components/ui/states";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { apiFetch, fetcher, messageFrom, qs } from "@/lib/api";
import { useActiveStore } from "@/lib/use-store";
import { formatCurrency, formatDate, formatNumber, titleCase } from "@/lib/utils";
import type {
  InventoryItem,
  MovementType,
  PagedResponse,
  Product,
  StockMovement,
} from "@/lib/types";

const MOVEMENT_TYPES: { value: MovementType; label: string }[] = [
  { value: "IN", label: "Entrée" },
  { value: "OUT", label: "Sortie" },
  { value: "RESERVATION", label: "Réservation" },
  { value: "RELEASE", label: "Libération" },
  { value: "ADJUSTMENT", label: "Ajustement" },
];

type AdjustMode = "delta" | "absolute";

export default function InventoryPage() {
  const { store } = useActiveStore();
  const [page, setPage] = React.useState(0);
  const [search, setSearch] = React.useState("");
  const [tab, setTab] = React.useState("stock");

  const list = useSWR<PagedResponse<InventoryItem>>(
    `/api/v1/inventory${qs({
      storeId: store?.id,
      page,
      size: 12,
      sortBy: "updatedAt",
      direction: "desc",
    })}`,
    fetcher,
  );

  const lowStock = useSWR<InventoryItem[]>("/api/v1/inventory/low-stock", fetcher);
  const movements = useSWR<PagedResponse<StockMovement>>(
    "/api/v1/movements?page=0&size=25&sortBy=movementDate&direction=desc",
    fetcher,
  );
  const products = useSWR<Product[]>(store ? `/stores/${store.id}/products` : null, fetcher);

  const [createOpen, setCreateOpen] = React.useState(false);
  const [createForm, setCreateForm] = React.useState({
    productId: "",
    sku: "",
    quantityAvailable: "",
    minimumQuantity: "5",
    unitPrice: "",
  });
  const [creating, setCreating] = React.useState(false);
  const [createError, setCreateError] = React.useState<string | null>(null);

  const [adjustFor, setAdjustFor] = React.useState<InventoryItem | null>(null);
  const [adjustMode, setAdjustMode] = React.useState<AdjustMode>("delta");
  const [adjustForm, setAdjustForm] = React.useState({
    quantity: "",
    delta: "",
    minimumQuantity: "",
    unitPrice: "",
    reason: "",
  });
  const [adjusting, setAdjusting] = React.useState(false);
  const [adjustError, setAdjustError] = React.useState<string | null>(null);

  const [movementsFor, setMovementsFor] = React.useState<InventoryItem | null>(null);
  const itemMovements = useSWR<StockMovement[]>(
    movementsFor ? `/api/v1/inventory/${movementsFor.productId}/movements` : null,
    fetcher,
  );

  React.useEffect(() => {
    setPage(0);
  }, [store?.id]);

  const items = list.data?.content ?? [];
  const productList = products.data ?? [];
  const lowStockList = lowStock.data ?? [];

  const filtered = React.useMemo(() => {
    const needle = search.trim().toLowerCase();
    if (!needle) return items;
    return items.filter(
      (item) =>
        item.sku.toLowerCase().includes(needle) ||
        productNameFor(item, productList).toLowerCase().includes(needle),
    );
  }, [items, search, productList]);

  const unitsOnHand = items.reduce(
    (total, item) => total + Number(item.quantityAvailable || 0),
    0,
  );
  const stockValue = items.reduce(
    (total, item) =>
      total + Number(item.quantityAvailable || 0) * Number(item.unitPrice || 0),
    0,
  );

  function openCreate() {
    setCreateForm({
      productId: "",
      sku: "",
      quantityAvailable: "",
      minimumQuantity: "5",
      unitPrice: "",
    });
    setCreateError(null);
    setCreateOpen(true);
  }

  function pickProduct(productId: string) {
    const product = productList.find((item) => String(item.productId) === productId);
    setCreateForm((current) => ({
      ...current,
      productId,
      sku: current.sku || (product ? `SKU-${product.productId}` : ""),
      unitPrice: current.unitPrice || (product ? String(product.price) : ""),
    }));
  }

  async function createItem() {
    if (!store) {
      setCreateError("Sélectionnez une boutique active.");
      return;
    }
    if (!createForm.productId) {
      setCreateError("Choisissez la référence produit.");
      return;
    }
    if (!createForm.sku.trim()) {
      setCreateError("Le SKU est obligatoire.");
      return;
    }
    const quantity = Number(createForm.quantityAvailable || 0);
    const minimum = Number(createForm.minimumQuantity || 0);
    if (!Number.isFinite(quantity) || quantity < 0) {
      setCreateError("La quantité doit être un nombre positif.");
      return;
    }
    if (!Number.isFinite(minimum) || minimum < 0) {
      setCreateError("Le seuil minimum doit être un nombre positif.");
      return;
    }
    setCreating(true);
    setCreateError(null);
    try {
      await apiFetch<InventoryItem>("/api/v1/inventory", {
        method: "POST",
        body: {
          productId: Number(createForm.productId),
          storeId: store.id,
          sku: createForm.sku.trim(),
          quantityAvailable: quantity,
          minimumQuantity: minimum,
          unitPrice: createForm.unitPrice ? Number(createForm.unitPrice) : null,
        },
      });
      toast.success("Référence suivie.");
      setCreateOpen(false);
      await Promise.all([list.mutate(), lowStock.mutate(), movements.mutate()]);
    } catch (error) {
      setCreateError(messageFrom(error));
    } finally {
      setCreating(false);
    }
  }

  function openAdjust(item: InventoryItem) {
    setAdjustFor(item);
    setAdjustMode("delta");
    setAdjustForm({
      quantity: String(item.quantityAvailable),
      delta: "",
      minimumQuantity: String(item.minimumQuantity),
      unitPrice: item.unitPrice !== null ? String(item.unitPrice) : "",
      reason: "",
    });
    setAdjustError(null);
  }

  async function saveAdjust() {
    if (!adjustFor) return;
    if (adjustMode === "delta") {
      const delta = Number(adjustForm.delta);
      if (!Number.isFinite(delta) || delta === 0) {
        setAdjustError("Indiquez un écart non nul (+ ou −).");
        return;
      }
      if (adjustFor.quantityAvailable + delta < 0) {
        setAdjustError(
          `Résultat négatif : le stock actuel est de ${adjustFor.quantityAvailable}.`,
        );
        return;
      }
      setAdjusting(true);
      setAdjustError(null);
      try {
        await apiFetch<StockMovement>(
          `/api/v1/stock/${adjustFor.productId}/adjust`,
          {
            method: "POST",
            body: {
              delta,
              reason: adjustForm.reason.trim() || "Ajustement manuel",
              referenceId: null,
            },
          },
        );
        toast.success("Stock ajusté", {
          description: `${delta > 0 ? "+" : ""}${delta} unités`,
        });
        setAdjustFor(null);
        await Promise.all([list.mutate(), lowStock.mutate(), movements.mutate()]);
      } catch (error) {
        setAdjustError(messageFrom(error));
      } finally {
        setAdjusting(false);
      }
      return;
    }

    const quantity = Number(adjustForm.quantity);
    const minimum = Number(adjustForm.minimumQuantity);
    if (!Number.isFinite(quantity) || quantity < 0) {
      setAdjustError("La quantité doit être un nombre positif.");
      return;
    }
    if (!Number.isFinite(minimum) || minimum < 0) {
      setAdjustError("Le seuil minimum doit être un nombre positif.");
      return;
    }
    setAdjusting(true);
    setAdjustError(null);
    try {
      await apiFetch<void>(`/api/v1/stock/${adjustFor.productId}`, {
        method: "PUT",
        body: {
          quantity,
          minimumQuantity: minimum,
          storeId: adjustFor.storeId,
          unitPrice: adjustForm.unitPrice ? Number(adjustForm.unitPrice) : null,
          reason: adjustForm.reason.trim() || "Mise à jour du stock",
        },
      });
      toast.success("Stock mis à jour.");
      setAdjustFor(null);
      await Promise.all([list.mutate(), lowStock.mutate(), movements.mutate()]);
    } catch (error) {
      setAdjustError(messageFrom(error));
    } finally {
      setAdjusting(false);
    }
  }

  return (
    <div>
      <PageHeader
        eyebrow="Commerce · stocks"
        title="Stocks."
        description="Chaque référence tenue porte un SKU, une quantité disponible et un seuil d'alerte. Les mouvements gardent la trace de chaque entrée et sortie."
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                list.mutate();
                lowStock.mutate();
                movements.mutate();
              }}
            >
              Rafraîchir
            </Button>
            <Button size="sm" onClick={openCreate}>
              <Plus className="size-3.5" strokeWidth={1.5} />
              Nouvelle référence
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Références suivies"
            value={list.isLoading ? "—" : formatNumber(list.data?.totalElements ?? 0)}
            hint="sur la boutique active"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Unités disponibles"
            value={list.isLoading ? "—" : formatNumber(unitsOnHand)}
            hint={`${items.length} ligne${items.length > 1 ? "s" : ""} affichée${items.length > 1 ? "s" : ""}`}
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Valeur du stock"
            value={list.isLoading ? "—" : formatCurrency(stockValue)}
            hint="quantité × prix unitaire"
            accent="clay"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Sous le seuil"
            value={lowStock.isLoading ? "—" : formatNumber(lowStockList.length)}
            hint="à réapprovisionner"
            accent={lowStockList.length > 0 ? "vermilion" : "ink"}
          />
        </StatCell>
      </StatGrid>

      <Tabs value={tab} onValueChange={setTab} className="mt-8">
        <TabsList>
          <TabsTrigger value="stock">Stock</TabsTrigger>
          <TabsTrigger value="alertes" count={lowStockList.length}>
            Alertes
          </TabsTrigger>
          <TabsTrigger value="mouvements" count={movements.data?.content.length ?? 0}>
            Mouvements
          </TabsTrigger>
        </TabsList>

        <TabsContent value="stock" className="pt-6">
          <Panel label="Inventaire" title="Références en stock" bodyClassName="p-0">
            <div className="flex flex-col gap-3 border-b border-line p-4 sm:flex-row sm:items-end">
              <div className="relative flex-1">
                <Search
                  className="pointer-events-none absolute left-3 top-1/2 size-3.5 -translate-y-1/2 text-muted"
                  strokeWidth={1.5}
                />
                <Input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="SKU ou nom de produit sur la page…"
                  className="h-9 pl-9 text-[13px]"
                  aria-label="Filtrer le stock affiché"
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
            ) : filtered.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Boxes className="size-6" strokeWidth={1.25} />}
                title={search ? "Aucune référence correspondante" : "Stock vide"}
                description={
                  search
                    ? "Le filtre porte sur la page affichée."
                    : "Rattachez une référence produit à un SKU pour suivre ses quantités."
                }
                action={
                  <Button size="sm" onClick={openCreate}>
                    Ajouter une référence
                  </Button>
                }
              />
            ) : (
              <>
                <TableShell minWidth={880} className="border-0">
                  <thead>
                    <tr>
                      <Th>Référence</Th>
                      <Th>SKU</Th>
                      <Th className="text-right">Disponible</Th>
                      <Th className="text-right">Seuil</Th>
                      <Th>État</Th>
                      <Th className="text-right">Prix unitaire</Th>
                      <Th />
                    </tr>
                  </thead>
                  <tbody>
                    {filtered.map((item) => (
                      <tr key={item.id}>
                        <Td>
                          <span className="block max-w-[240px] truncate text-[12.5px] text-ink">
                            {productNameFor(item, productList)}
                          </span>
                          <span className="block text-[11.5px] text-white/55">
                            Produit #{item.productId}
                          </span>
                        </Td>
                        <Td className="num text-[12px] text-muted">{item.sku}</Td>
                        <Td className="num text-right text-[12.5px] font-medium text-ink">
                          {formatNumber(item.quantityAvailable)}
                        </Td>
                        <Td className="num text-right text-[12px] text-muted">
                          {formatNumber(item.minimumQuantity)}
                        </Td>
                        <Td>
                          {item.lowStock ? (
                            <StatusBadge status="LOW_STOCK" />
                          ) : (
                            <StatusBadge status="IN_STOCK" />
                          )}
                        </Td>
                        <Td className="num text-right text-[12.5px] font-medium text-ink">
                          {item.unitPrice !== null ? formatCurrency(item.unitPrice) : "—"}
                        </Td>
                        <Td>
                          <div className="flex items-center justify-end gap-1">
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={() => setMovementsFor(item)}
                              aria-label={`Historique ${item.sku}`}
                            >
                              <History className="size-3.5" strokeWidth={1.5} />
                            </Button>
                            <Button
                              variant="outline"
                              size="sm"
                              onClick={() => openAdjust(item)}
                            >
                              <SlidersHorizontal className="size-3.5" strokeWidth={1.5} />
                              Ajuster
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
                  className="border-t border-line px-4"
                />
              </>
            )}
          </Panel>
        </TabsContent>

        <TabsContent value="alertes" className="pt-6">
          <Panel label="Seuil" title="Références sous le minimum" bodyClassName="p-0">
            {lowStock.error ? (
              <div className="p-4">
                <ErrorState
                  message={messageFrom(lowStock.error)}
                  onRetry={() => lowStock.mutate()}
                />
              </div>
            ) : lowStock.isLoading ? (
              <TableSkeleton rows={4} columns={4} />
            ) : lowStockList.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Boxes className="size-6" strokeWidth={1.25} />}
                title="Aucune alerte"
                description="Toutes les références sont au-dessus de leur seuil minimum."
              />
            ) : (
              <ul className="divide-y divide-line">
                {lowStockList.map((item) => (
                  <li
                    key={item.id}
                    className="flex flex-col gap-3 px-4 py-4 sm:flex-row sm:items-center"
                  >
                    <TriangleAlert
                      className="size-4 shrink-0 text-vermilion"
                      strokeWidth={1.5}
                    />
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-[13px] text-ink">
                        {productNameFor(item, productList)}
                      </p>
                      <p className="mt-0.5 text-[12px] text-white/55">
                        {item.sku} · Minimum {formatNumber(item.minimumQuantity)}
                      </p>
                    </div>
                    <div className="flex items-center gap-4">
                      <span className="num text-[12.5px] font-medium text-vermilion">
                        {formatNumber(item.quantityAvailable)} restants
                      </span>
                      <Button variant="outline" size="sm" onClick={() => openAdjust(item)}>
                        <ArrowDownUp className="size-3.5" strokeWidth={1.5} />
                        Réapprovisionner
                      </Button>
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </Panel>
        </TabsContent>

        <TabsContent value="mouvements" className="pt-6">
          <Panel label="Journal" title="Derniers mouvements" bodyClassName="p-0">
            {movements.error ? (
              <div className="p-4">
                <ErrorState
                  message={messageFrom(movements.error)}
                  onRetry={() => movements.mutate()}
                />
              </div>
            ) : movements.isLoading ? (
              <TableSkeleton rows={6} columns={5} />
            ) : (movements.data?.content.length ?? 0) === 0 ? (
              <EmptyState
                className="border-0"
                icon={<History className="size-6" strokeWidth={1.25} />}
                title="Aucun mouvement"
                description="Chaque ajustement, réservation ou sortie apparaîtra ici."
              />
            ) : (
              <TableShell minWidth={760} className="border-0">
                <thead>
                  <tr>
                    <Th>Date</Th>
                    <Th>Produit</Th>
                    <Th>Type</Th>
                    <Th className="text-right">Variation</Th>
                    <Th className="text-right">Après</Th>
                    <Th>Motif</Th>
                  </tr>
                </thead>
                <tbody>
                  {movements.data!.content.map((movement) => (
                    <tr key={movement.id}>
                      <Td className="num whitespace-nowrap text-[12px] text-muted">
                        {formatDate(movement.movementDate)}
                      </Td>
                      <Td className="text-[12px] text-ink">
                        Produit #{movement.productId}
                      </Td>
                      <Td>
                        <Chip tone="outline">{titleCase(movement.movementType)}</Chip>
                      </Td>
                      <Td
                        className={`num text-right text-[12.5px] font-medium ${
                          movement.quantity >= 0 ? "text-sage" : "text-vermilion"
                        }`}
                      >
                        {movement.quantity > 0 ? "+" : ""}
                        {formatNumber(movement.quantity)}
                      </Td>
                      <Td className="num text-right text-[12px] text-ink">
                        {formatNumber(movement.newQuantity)}
                      </Td>
                      <Td className="max-w-[220px] truncate text-[11.5px] text-muted">
                        {movement.reason ?? "—"}
                      </Td>
                    </tr>
                  ))}
                </tbody>
              </TableShell>
            )}
          </Panel>
        </TabsContent>
      </Tabs>

      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent
          title="Nouvelle référence suivie"
          description="Une fiche stock relie un produit à un SKU et fixe sa quantité et son seuil."
        >
          <div className="space-y-5">
            <Field label="Produit" htmlFor="stock-product" required>
              {productList.length === 0 ? (
                <div className="border border-saffron/40 bg-saffron/[0.07] px-3 py-2.5 text-[12px] leading-relaxed text-ink">
                  Aucun produit sur la boutique active. Créez d&apos;abord une fiche dans
                  le catalogue.
                </div>
              ) : (
                <SelectField
                  value={createForm.productId}
                  onValueChange={pickProduct}
                  options={productList.map((product) => ({
                    value: String(product.productId),
                    label: product.title,
                  }))}
                  placeholder="Choisir un produit"
                />
              )}
            </Field>
            <Field label="SKU" htmlFor="stock-sku" required>
              <Input
                id="stock-sku"
                value={createForm.sku}
                onChange={(event) =>
                  setCreateForm({ ...createForm, sku: event.target.value })
                }
                placeholder="SAF-001"
                className="text-[13px]"
                maxLength={80}
              />
            </Field>
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="Quantité initiale" htmlFor="stock-qty">
                <Input
                  id="stock-qty"
                  type="number"
                  min={0}
                  value={createForm.quantityAvailable}
                  onChange={(event) =>
                    setCreateForm({ ...createForm, quantityAvailable: event.target.value })
                  }
                  placeholder="0"
                  className="num text-[13px]"
                />
              </Field>
              <Field label="Seuil minimum" htmlFor="stock-min">
                <Input
                  id="stock-min"
                  type="number"
                  min={0}
                  value={createForm.minimumQuantity}
                  onChange={(event) =>
                    setCreateForm({ ...createForm, minimumQuantity: event.target.value })
                  }
                  className="num text-[13px]"
                />
              </Field>
            </div>
            <Field label="Prix unitaire" htmlFor="stock-price" hint="TND · optionnel">
              <Input
                id="stock-price"
                type="number"
                min={0}
                step="0.01"
                value={createForm.unitPrice}
                onChange={(event) =>
                  setCreateForm({ ...createForm, unitPrice: event.target.value })
                }
                className="num text-[13px]"
              />
            </Field>
            <FormError message={createError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setCreateOpen(false)} disabled={creating}>
                Annuler
              </Button>
              <Button
                onClick={createItem}
                loading={creating}
                disabled={productList.length === 0}
              >
                Créer la référence
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(adjustFor)}
        onOpenChange={(value) => {
          if (!value) setAdjustFor(null);
        }}
      >
        <DialogContent
          title="Ajuster le stock"
          description={
            adjustFor
              ? `${productNameFor(adjustFor, productList)} · ${adjustFor.sku} · ${formatNumber(adjustFor.quantityAvailable)} en stock`
              : ""
          }
        >
          {adjustFor ? (
            <div className="space-y-5">
              <div className="grid grid-cols-2 gap-2">
                <Button
                  variant={adjustMode === "delta" ? "solid" : "outline"}
                  size="sm"
                  onClick={() => setAdjustMode("delta")}
                >
                  Par écart
                </Button>
                <Button
                  variant={adjustMode === "absolute" ? "solid" : "outline"}
                  size="sm"
                  onClick={() => setAdjustMode("absolute")}
                >
                  Valeur exacte
                </Button>
              </div>

              {adjustMode === "delta" ? (
                <Field
                  label="Écart"
                  htmlFor="adjust-delta"
                  hint="+ pour entrée, − pour sortie"
                  required
                >
                  <Input
                    id="adjust-delta"
                    type="number"
                    value={adjustForm.delta}
                    onChange={(event) =>
                      setAdjustForm({ ...adjustForm, delta: event.target.value })
                    }
                    placeholder="ex. 24 ou -3"
                    className="num text-[13px]"
                  />
                </Field>
              ) : (
                <>
                  <div className="grid gap-4 sm:grid-cols-2">
                    <Field label="Quantité disponible" htmlFor="adjust-qty" required>
                      <Input
                        id="adjust-qty"
                        type="number"
                        min={0}
                        value={adjustForm.quantity}
                        onChange={(event) =>
                          setAdjustForm({ ...adjustForm, quantity: event.target.value })
                        }
                        className="num text-[13px]"
                      />
                    </Field>
                    <Field label="Seuil minimum" htmlFor="adjust-min">
                      <Input
                        id="adjust-min"
                        type="number"
                        min={0}
                        value={adjustForm.minimumQuantity}
                        onChange={(event) =>
                          setAdjustForm({
                            ...adjustForm,
                            minimumQuantity: event.target.value,
                          })
                        }
                        className="num text-[13px]"
                      />
                    </Field>
                  </div>
                  <Field label="Prix unitaire" htmlFor="adjust-price" hint="TND">
                    <Input
                      id="adjust-price"
                      type="number"
                      min={0}
                      step="0.01"
                      value={adjustForm.unitPrice}
                      onChange={(event) =>
                        setAdjustForm({ ...adjustForm, unitPrice: event.target.value })
                      }
                      className="num text-[13px]"
                    />
                  </Field>
                </>
              )}

              <Field label="Motif" htmlFor="adjust-reason" hint="optionnel">
                <Textarea
                  id="adjust-reason"
                  value={adjustForm.reason}
                  onChange={(event) =>
                    setAdjustForm({ ...adjustForm, reason: event.target.value })
                  }
                  placeholder="Réception fournisseur, casse, inventaire annuel…"
                  maxLength={255}
                />
              </Field>

              <FormError message={adjustError} />
              <DialogFooter>
                <Button variant="ghost" onClick={() => setAdjustFor(null)} disabled={adjusting}>
                  Annuler
                </Button>
                <Button onClick={saveAdjust} loading={adjusting}>
                  Appliquer
                </Button>
              </DialogFooter>
            </div>
          ) : null}
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(movementsFor)}
        onOpenChange={(value) => {
          if (!value) setMovementsFor(null);
        }}
      >
        <DialogContent
          title="Historique de la référence"
          description={movementsFor ? `${movementsFor.sku} · produit #${movementsFor.productId}` : ""}
        >
          {itemMovements.error ? (
            <ErrorState
              message={messageFrom(itemMovements.error)}
              onRetry={() => itemMovements.mutate()}
            />
          ) : itemMovements.isLoading ? (
            <div className="space-y-2">
              <div className="h-10 w-full animate-pulse bg-bone-2" />
              <div className="h-10 w-full animate-pulse bg-bone-2" />
            </div>
          ) : (itemMovements.data?.length ?? 0) === 0 ? (
            <p className="text-[12.5px] text-muted">
              Aucun mouvement enregistré pour cette référence.
            </p>
          ) : (
            <ul className="max-h-[440px] divide-y divide-line overflow-y-auto">
              {itemMovements.data!.map((movement) => (
                <li key={movement.id} className="flex items-center justify-between gap-4 py-2.5">
                  <div className="min-w-0">
                    <p className="text-[11.5px] text-white/55">
                      {formatDate(movement.movementDate)} · {titleCase(movement.movementType)}
                    </p>
                    <p className="truncate text-[12.5px] text-ink">
                      {movement.reason ?? "Sans motif"}
                    </p>
                  </div>
                  <span
                    className={`num shrink-0 text-[12.5px] font-medium ${
                      movement.quantity >= 0 ? "text-sage" : "text-vermilion"
                    }`}
                  >
                    {movement.quantity > 0 ? "+" : ""}
                    {formatNumber(movement.quantity)}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}

function productNameFor(item: InventoryItem, products: Product[]): string {
  const match = products.find((product) => product.productId === item.productId);
  return match?.title ?? `Produit #${item.productId}`;
}
