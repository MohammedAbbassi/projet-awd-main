"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import {
  ArrowUpRight,
  CircleX,
  Package,
  Plus,
  Search,
  ShoppingCart,
  Trash,
  Truck,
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
import {
  EmptyState,
  ErrorState,
  Pagination,
  TableSkeleton,
} from "@/components/ui/states";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { apiFetch, fetcher, messageFrom, qs } from "@/lib/api";
import { useActiveStore } from "@/lib/use-store";
import {
  formatCurrency,
  formatDate,
  formatDateTime,
  formatNumber,
  titleCase,
} from "@/lib/utils";
import type {
  Delivery,
  Order,
  OrderItem,
  OrderStatus,
  PagedResponse,
  Product,
} from "@/lib/types";

const STATUS_OPTIONS = [
  { value: "ALL", label: "Toutes les commandes" },
  { value: "PENDING", label: "En attente" },
  { value: "CONFIRMED", label: "Confirmée" },
  { value: "PROCESSING", label: "En préparation" },
  { value: "SHIPPED", label: "Expédiée" },
  { value: "DELIVERED", label: "Livrée" },
  { value: "CANCELLED", label: "Annulée" },
];

const DELIVERY_STATUS: { value: string; label: string }[] = [
  { value: "PENDING", label: "En attente" },
  { value: "PREPARING", label: "Préparation" },
  { value: "IN_TRANSIT", label: "En transit" },
  { value: "DELIVERED", label: "Livrée" },
  { value: "FAILED", label: "Échec" },
  { value: "RETURNED", label: "Retournée" },
];

const CARRIERS = [
  { value: "Aramex", label: "Aramex" },
  { value: "La Poste Tunisienne", label: "La Poste Tunisienne" },
  { value: "First Delivery", label: "First Delivery" },
  { value: "Best Delivery", label: "Best Delivery" },
  { value: "Retrait boutique", label: "Retrait boutique" },
];

interface DraftLine {
  key: string;
  productId: string;
  productName: string;
  quantity: string;
  unitPrice: string;
}

let lineSeq = 0;
function newLine(): DraftLine {
  lineSeq += 1;
  return {
    key: `line-${lineSeq}`,
    productId: "",
    productName: "",
    quantity: "1",
    unitPrice: "",
  };
}

export default function OrdersPage() {
  const { store } = useActiveStore();
  const [status, setStatus] = React.useState("ALL");
  const [search, setSearch] = React.useState("");
  const [page, setPage] = React.useState(0);
  const [tab, setTab] = React.useState("commandes");

  const list = useSWR<PagedResponse<Order>>(
    `/api/v1/orders${qs({
      storeId: store?.id,
      status: status === "ALL" ? undefined : status,
      page,
      size: 12,
      sortBy: "orderDate",
      direction: "desc",
    })}`,
    fetcher,
  );

  const deliveries = useSWR<PagedResponse<Delivery>>(
    "/api/v1/deliveries?page=0&size=50&sortBy=createdAt&direction=desc",
    fetcher,
  );

  const products = useSWR<Product[]>(
    store ? `/stores/${store.id}/products` : null,
    fetcher,
  );

  const [createOpen, setCreateOpen] = React.useState(false);
  const [customer, setCustomer] = React.useState({
    name: "",
    email: "",
    phone: "",
  });
  const [lines, setLines] = React.useState<DraftLine[]>([newLine()]);
  const [deliveryDraft, setDeliveryDraft] = React.useState({
    address: "",
    city: "",
    country: "Tunisie",
    carrier: "Aramex",
  });
  const [notes, setNotes] = React.useState("");
  const [creating, setCreating] = React.useState(false);
  const [createError, setCreateError] = React.useState<string | null>(null);

  const [detail, setDetail] = React.useState<Order | null>(null);
  const [actionKey, setActionKey] = React.useState<string | null>(null);
  const [cancelTarget, setCancelTarget] = React.useState<Order | null>(null);

  const [deliveryFor, setDeliveryFor] = React.useState<Order | null>(null);
  const [deliveryForm, setDeliveryForm] = React.useState({
    address: "",
    city: "",
    country: "Tunisie",
    carrier: "Aramex",
    status: "PENDING",
    trackingNumber: "",
  });
  const [deliveryBusy, setDeliveryBusy] = React.useState(false);
  const [deliveryError, setDeliveryError] = React.useState<string | null>(null);

  React.useEffect(() => {
    setPage(0);
  }, [status, store?.id]);

  const orders = list.data?.content ?? [];
  const productList = products.data ?? [];

  const filtered = React.useMemo(() => {
    const needle = search.trim().toLowerCase();
    if (!needle) return orders;
    return orders.filter(
      (order) =>
        order.orderNumber.toLowerCase().includes(needle) ||
        order.customerName.toLowerCase().includes(needle) ||
        order.customerEmail.toLowerCase().includes(needle),
    );
  }, [orders, search]);

  const revenue = orders
    .filter((order) => order.status !== "CANCELLED")
    .reduce((total, order) => total + Number(order.total || 0), 0);

  const draftTotal = lines.reduce((total, line) => {
    const quantity = Number(line.quantity || 0);
    const price = Number(line.unitPrice || 0);
    if (!Number.isFinite(quantity) || !Number.isFinite(price)) return total;
    return total + quantity * price;
  }, 0);

  function updateLine(key: string, patch: Partial<DraftLine>) {
    setLines((current) =>
      current.map((line) => (line.key === key ? { ...line, ...patch } : line)),
    );
  }

  function pickProduct(key: string, productId: string) {
    const product = productList.find((item) => String(item.productId) === productId);
    updateLine(key, {
      productId,
      productName: product?.title ?? "",
      unitPrice: product ? String(product.price) : "",
    });
  }

  function resetCreate() {
    setCustomer({ name: "", email: "", phone: "" });
    setLines([newLine()]);
    setDeliveryDraft({ address: "", city: "", country: "Tunisie", carrier: "Aramex" });
    setNotes("");
    setCreateError(null);
  }

  async function createOrder() {
    if (!customer.name.trim()) {
      setCreateError("Le nom du client est obligatoire.");
      return;
    }
    if (!/^\S+@\S+\.\S+$/.test(customer.email.trim())) {
      setCreateError("Une adresse email valide est requise.");
      return;
    }
    if (!store) {
      setCreateError("Sélectionnez d'abord une boutique active.");
      return;
    }
    const items = lines
      .filter((line) => line.productId && Number(line.quantity) > 0)
      .map((line) => ({
        productId: Number(line.productId),
        productName: line.productName,
        quantity: Number(line.quantity),
        unitPrice: Number(line.unitPrice),
      }));
    if (items.length === 0) {
      setCreateError("Ajoutez au moins une ligne avec une quantité supérieure à zéro.");
      return;
    }
    if (items.some((item) => !Number.isFinite(item.unitPrice) || item.unitPrice < 0)) {
      setCreateError("Chaque ligne doit porter un prix valide.");
      return;
    }
    if (!deliveryDraft.address.trim() || !deliveryDraft.city.trim()) {
      setCreateError("L'adresse et la ville de livraison sont obligatoires.");
      return;
    }
    setCreating(true);
    setCreateError(null);
    try {
      await apiFetch<Order>("/api/v1/orders", {
        method: "POST",
        body: {
          storeId: store.id,
          customer: {
            name: customer.name.trim(),
            email: customer.email.trim(),
            phone: customer.phone.trim() || null,
          },
          items,
          delivery: {
            address: deliveryDraft.address.trim(),
            city: deliveryDraft.city.trim(),
            country: deliveryDraft.country,
            carrier: deliveryDraft.carrier,
          },
          notes: notes.trim() || null,
        },
      });
      toast.success("Commande créée.");
      setCreateOpen(false);
      resetCreate();
      await Promise.all([list.mutate(), deliveries.mutate()]);
    } catch (error) {
      setCreateError(messageFrom(error));
    } finally {
      setCreating(false);
    }
  }

  async function patchStatus(order: Order, next: OrderStatus) {
    setActionKey(`status-${order.orderId}-${next}`);
    try {
      await apiFetch<Order>(`/api/v1/orders/${order.orderId}/status`, {
        method: "PATCH",
        body: { status: next },
      });
      toast.success("Statut mis à jour", { description: titleCase(next) });
      await Promise.all([list.mutate(), deliveries.mutate()]);
    } catch (error) {
      toast.error("Statut non modifié", { description: messageFrom(error) });
    } finally {
      setActionKey(null);
    }
  }

  async function cancelOrder() {
    if (!cancelTarget) return;
    try {
      await apiFetch<Order>(`/api/v1/orders/${cancelTarget.orderId}/cancel`, {
        method: "POST",
      });
      toast.success("Commande annulée.");
      await list.mutate();
    } catch (error) {
      toast.error("Annulation impossible", { description: messageFrom(error) });
    } finally {
      setCancelTarget(null);
    }
  }

  function openDelivery(order: Order) {
    setDeliveryFor(order);
    setDeliveryForm({
      address: order.delivery?.address ?? "",
      city: order.delivery?.city ?? "",
      country: order.delivery?.country ?? "Tunisie",
      carrier: order.delivery?.carrier ?? "Aramex",
      status: order.delivery?.status ?? "PENDING",
      trackingNumber: order.delivery?.trackingNumber ?? "",
    });
    setDeliveryError(null);
  }

  async function saveDelivery() {
    if (!deliveryFor) return;
    if (!deliveryForm.address.trim() || !deliveryForm.city.trim()) {
      setDeliveryError("L'adresse et la ville sont obligatoires.");
      return;
    }
    setDeliveryBusy(true);
    setDeliveryError(null);
    try {
      if (deliveryFor.delivery) {
        await apiFetch<Delivery>(`/api/v1/deliveries/${deliveryFor.delivery.id}/status`, {
          method: "PATCH",
          body: {
            status: deliveryForm.status,
            carrier: deliveryForm.carrier,
            deliveryDate:
              deliveryForm.status === "DELIVERED" ? new Date().toISOString() : null,
          },
        });
        toast.success("Livraison mise à jour.");
      } else {
        await apiFetch<Delivery>(`/api/v1/orders/${deliveryFor.orderId}/delivery`, {
          method: "POST",
          body: {
            address: deliveryForm.address.trim(),
            city: deliveryForm.city.trim(),
            country: deliveryForm.country,
            carrier: deliveryForm.carrier,
          },
        });
        toast.success("Livraison créée.");
      }
      setDeliveryFor(null);
      await Promise.all([list.mutate(), deliveries.mutate()]);
    } catch (error) {
      setDeliveryError(messageFrom(error));
    } finally {
      setDeliveryBusy(false);
    }
  }

  const deliveryList = deliveries.data?.content ?? [];

  return (
    <div>
      <PageHeader
        eyebrow="Commerce · commandes"
        title="Commandes."
        description="Chaque commande porte ses lignes, son client et sa livraison. Le statut suit la chaîne : en attente, confirmée, préparation, expédition, livrée."
        actions={
          <>
            <Button
              variant="outline"
              size="sm"
              onClick={() => {
                list.mutate();
                deliveries.mutate();
              }}
            >
              Rafraîchir
            </Button>
            <Button size="sm" onClick={() => setCreateOpen(true)}>
              <Plus className="size-3.5" strokeWidth={1.5} />
              Nouvelle commande
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Commandes"
            value={list.isLoading ? "—" : formatNumber(list.data?.totalElements ?? 0)}
            hint="sur la boutique active"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Volume affiché"
            value={list.isLoading ? "—" : formatCurrency(revenue)}
            hint={`${orders.length} commande${orders.length > 1 ? "s" : ""} sur la page`}
            accent="clay"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="À traiter"
            value={
              list.isLoading
                ? "—"
                : formatNumber(
                    orders.filter(
                      (order) =>
                        order.status === "PENDING" || order.status === "CONFIRMED",
                    ).length,
                  )
            }
            hint="en attente ou confirmées"
            accent="saffron"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Livraisons"
            value={
              deliveries.isLoading ? "—" : formatNumber(deliveries.data?.totalElements ?? 0)
            }
            hint="dossiers de livraison"
            accent="sage"
          />
        </StatCell>
      </StatGrid>

      <Tabs value={tab} onValueChange={setTab} className="mt-8">
        <TabsList>
          <TabsTrigger value="commandes">Commandes</TabsTrigger>
          <TabsTrigger value="livraisons" count={deliveryList.length}>
            Livraisons
          </TabsTrigger>
        </TabsList>

        <TabsContent value="commandes" className="pt-6">
          <Panel label="Registre" title="Toutes les commandes" bodyClassName="p-0">
            <div className="flex flex-col gap-3 border-b border-line p-4 sm:flex-row sm:items-end">
              <div className="relative flex-1">
                <Search
                  className="pointer-events-none absolute left-3 top-1/2 size-3.5 -translate-y-1/2 text-muted"
                  strokeWidth={1.5}
                />
                <Input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Numéro, client, email…"
                  className="h-9 pl-9 text-[13px]"
                  aria-label="Filtrer les commandes de la page"
                />
              </div>
              <SelectField
                value={status}
                onValueChange={setStatus}
                options={STATUS_OPTIONS}
                className="h-9 w-[200px] text-[12px]"
                aria-label="Filtrer par statut"
              />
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
                icon={<ShoppingCart className="size-6" strokeWidth={1.25} />}
                title={search ? "Aucune commande correspondante" : "Pas encore de commande"}
                description={
                  search
                    ? "Le filtre porte uniquement sur la page affichée. Élargissez la recherche."
                    : "Une commande se crée depuis cette page ou arrive depuis la vitrine."
                }
                action={
                  <Button size="sm" onClick={() => setCreateOpen(true)}>
                    Créer une commande
                  </Button>
                }
              />
            ) : (
              <>
                <TableShell minWidth={900} className="border-0">
                  <thead>
                    <tr>
                      <Th>Commande</Th>
                      <Th>Client</Th>
                      <Th>Date</Th>
                      <Th>Statut</Th>
                      <Th>Livraison</Th>
                      <Th className="text-right">Total</Th>
                      <Th />
                    </tr>
                  </thead>
                  <tbody>
                    {filtered.map((order) => (
                      <tr key={order.orderId}>
                        <Td>
                          <button
                            type="button"
                            onClick={() => setDetail(order)}
                            className="block text-left"
                          >
                            <span className="num block text-[12.5px] font-medium text-ink hover:text-clay">
                              {order.orderNumber}
                            </span>
                            <span className="mt-0.5 block text-[11.5px] text-white/55">
                              {order.items.length} ligne{order.items.length > 1 ? "s" : ""}
                            </span>
                          </button>
                        </Td>
                        <Td>
                          <span className="block max-w-[200px] truncate text-[12.5px] text-ink">
                            {order.customerName}
                          </span>
                          <span className="block max-w-[200px] truncate text-[11.5px] text-white/55">
                            {order.customerEmail}
                          </span>
                        </Td>
                        <Td className="num whitespace-nowrap text-[12px] text-muted">
                          {formatDate(order.orderDate)}
                        </Td>
                        <Td>
                          <StatusBadge status={order.status} />
                        </Td>
                        <Td>
                          {order.delivery ? (
                            <div className="flex items-center gap-2">
                              <Truck className="size-3.5 text-muted" strokeWidth={1.5} />
                              <span className="text-[12px] text-white/65">
                                {titleCase(order.delivery.status)}
                              </span>
                            </div>
                          ) : (
                            <button
                              type="button"
                              onClick={() => openDelivery(order)}
                              className="text-[12px] font-medium text-clay hover:underline"
                            >
                              Créer
                            </button>
                          )}
                        </Td>
                        <Td className="num text-right text-[12.5px] font-medium text-ink">
                          {formatCurrency(order.total)}
                        </Td>
                        <Td>
                          <div className="flex items-center justify-end gap-1">
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={() => openDelivery(order)}
                              aria-label="Livraison"
                            >
                              <Truck className="size-3.5" strokeWidth={1.5} />
                            </Button>
                            {order.status !== "CANCELLED" &&
                            order.status !== "DELIVERED" ? (
                              <Button
                                variant="ghost"
                                size="sm"
                                onClick={() => setCancelTarget(order)}
                                aria-label="Annuler la commande"
                              >
                                <CircleX className="size-3.5 text-vermilion" strokeWidth={1.5} />
                              </Button>
                            ) : null}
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

        <TabsContent value="livraisons" className="pt-6">
          <Panel label="Dossiers" title="Livraisons" bodyClassName="p-0">
            {deliveries.error ? (
              <div className="p-4">
                <ErrorState
                  message={messageFrom(deliveries.error)}
                  onRetry={() => deliveries.mutate()}
                />
              </div>
            ) : deliveries.isLoading ? (
              <TableSkeleton rows={5} columns={5} />
            ) : deliveryList.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Truck className="size-6" strokeWidth={1.25} />}
                title="Aucune livraison"
                description="Une livraison se crée depuis une commande. Le transporteur et le suivi se renseignent ensuite."
              />
            ) : (
              <TableShell minWidth={820} className="border-0">
                <thead>
                  <tr>
                    <Th>Commande</Th>
                    <Th>Destination</Th>
                    <Th>Transporteur</Th>
                    <Th>Suivi</Th>
                    <Th>Statut</Th>
                    <Th />
                  </tr>
                </thead>
                <tbody>
                  {deliveryList.map((delivery) => (
                    <tr key={delivery.id}>
                      <Td className="num text-[12.5px] font-medium text-ink">
                        {delivery.orderNumber}
                      </Td>
                      <Td>
                        <span className="block max-w-[240px] truncate text-[12.5px] text-ink">
                          {delivery.address}
                        </span>
                        <span className="block text-[11.5px] text-white/55">
                          {delivery.city} · {delivery.country}
                        </span>
                      </Td>
                      <Td className="text-[12px] text-muted">{delivery.carrier ?? "—"}</Td>
                      <Td className="num text-[12px] text-muted">
                        {delivery.trackingNumber ?? "—"}
                      </Td>
                      <Td>
                        <StatusBadge status={delivery.status} />
                      </Td>
                      <Td className="num text-right text-[12px] text-muted">
                        {formatDate(delivery.deliveryDate ?? delivery.createdAt)}
                      </Td>
                    </tr>
                  ))}
                </tbody>
              </TableShell>
            )}
          </Panel>
        </TabsContent>
      </Tabs>

      <Dialog
        open={createOpen}
        onOpenChange={(value) => {
          setCreateOpen(value);
          if (!value) resetCreate();
        }}
      >
        <DialogContent
          title="Nouvelle commande"
          description="Le client, les lignes et l'adresse de livraison. Le total est calculé par le service."
          className="max-w-3xl"
        >
          <div className="space-y-6">
            <section>
              <p className="label mb-3">Client</p>
              <div className="grid gap-4 sm:grid-cols-3">
                <Field label="Nom" htmlFor="order-name" required>
                  <Input
                    id="order-name"
                    value={customer.name}
                    onChange={(event) =>
                      setCustomer({ ...customer, name: event.target.value })
                    }
                    placeholder="Yosra Ben Ali"
                    maxLength={120}
                  />
                </Field>
                <Field label="Email" htmlFor="order-email" required>
                  <Input
                    id="order-email"
                    type="email"
                    value={customer.email}
                    onChange={(event) =>
                      setCustomer({ ...customer, email: event.target.value })
                    }
                    placeholder="client@exemple.tn"
                    maxLength={160}
                  />
                </Field>
                <Field label="Téléphone" htmlFor="order-phone" hint="optionnel">
                  <Input
                    id="order-phone"
                    value={customer.phone}
                    onChange={(event) =>
                      setCustomer({ ...customer, phone: event.target.value })
                    }
                    placeholder="+216 …"
                    maxLength={40}
                  />
                </Field>
              </div>
            </section>

            <section>
              <div className="mb-3 flex items-center justify-between">
                <p className="label">Lignes</p>
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => setLines((current) => [...current, newLine()])}
                >
                  <Plus className="size-3.5" strokeWidth={1.5} />
                  Ajouter une ligne
                </Button>
              </div>
              {productList.length === 0 ? (
                <p className="border border-saffron/40 bg-saffron/[0.07] px-3 py-2.5 text-[12px] leading-relaxed text-ink">
                  Aucun produit sur la boutique active. Créez la fiche produit dans le
                  catalogue, ou saisissez le nom et le prix à la main.
                </p>
              ) : null}
              <div className="space-y-3">
                {lines.map((line) => (
                  <div
                    key={line.key}
                    className="grid gap-2 border border-line p-3 sm:grid-cols-[1.6fr_0.6fr_0.7fr_auto] sm:items-end"
                  >
                    <Field label="Produit" htmlFor={`line-product-${line.key}`}>
                      {productList.length > 0 ? (
                        <SelectField
                          value={line.productId}
                          onValueChange={(value) => pickProduct(line.key, value)}
                          options={productList.map((product) => ({
                            value: String(product.productId),
                            label: `${product.title} · ${formatCurrency(product.price)}`,
                          }))}
                          placeholder="Choisir"
                        />
                      ) : (
                        <Input
                          id={`line-product-${line.key}`}
                          value={line.productName}
                          onChange={(event) =>
                            updateLine(line.key, { productName: event.target.value })
                          }
                          placeholder="Nom du produit"
                          maxLength={160}
                        />
                      )}
                    </Field>
                    <Field label="Qté" htmlFor={`line-qty-${line.key}`}>
                      <Input
                        id={`line-qty-${line.key}`}
                        type="number"
                        min={1}
                        value={line.quantity}
                        onChange={(event) =>
                          updateLine(line.key, { quantity: event.target.value })
                        }
                        className="num text-[13px]"
                      />
                    </Field>
                    <Field label="Prix unitaire" htmlFor={`line-price-${line.key}`}>
                      <Input
                        id={`line-price-${line.key}`}
                        type="number"
                        min={0}
                        step="0.01"
                        value={line.unitPrice}
                        onChange={(event) =>
                          updateLine(line.key, { unitPrice: event.target.value })
                        }
                        className="num text-[13px]"
                      />
                    </Field>
                    <Button
                      variant="ghost"
                      size="sm"
                      className="mb-0.5"
                      disabled={lines.length === 1}
                      onClick={() =>
                        setLines((current) => current.filter((item) => item.key !== line.key))
                      }
                      aria-label="Retirer la ligne"
                    >
                      <Trash className="size-3.5 text-vermilion" strokeWidth={1.5} />
                    </Button>
                  </div>
                ))}
              </div>
              <div className="mt-3 flex items-center justify-between border-t border-line pt-3">
                <span className="label">Total estimé</span>
                <span className="num text-[14px] font-semibold text-ink">
                  {formatCurrency(draftTotal)}
                </span>
              </div>
            </section>

            <section>
              <p className="label mb-3">Livraison</p>
              <div className="grid gap-4 sm:grid-cols-2">
                <Field label="Adresse" htmlFor="order-address" required>
                  <Input
                    id="order-address"
                    value={deliveryDraft.address}
                    onChange={(event) =>
                      setDeliveryDraft({ ...deliveryDraft, address: event.target.value })
                    }
                    placeholder="12 rue de Marseille"
                    maxLength={255}
                  />
                </Field>
                <Field label="Ville" htmlFor="order-city" required>
                  <Input
                    id="order-city"
                    value={deliveryDraft.city}
                    onChange={(event) =>
                      setDeliveryDraft({ ...deliveryDraft, city: event.target.value })
                    }
                    placeholder="Tunis"
                    maxLength={120}
                  />
                </Field>
                <Field label="Pays" htmlFor="order-country">
                  <Input
                    id="order-country"
                    value={deliveryDraft.country}
                    onChange={(event) =>
                      setDeliveryDraft({ ...deliveryDraft, country: event.target.value })
                    }
                    maxLength={80}
                  />
                </Field>
                <Field label="Transporteur" htmlFor="order-carrier">
                  <SelectField
                    value={deliveryDraft.carrier}
                    onValueChange={(value) =>
                      setDeliveryDraft({ ...deliveryDraft, carrier: value })
                    }
                    options={CARRIERS}
                  />
                </Field>
              </div>
            </section>

            <Field label="Note interne" htmlFor="order-notes" hint="optionnel">
              <Textarea
                id="order-notes"
                value={notes}
                onChange={(event) => setNotes(event.target.value)}
                placeholder="Emballage cadeau, créneau de livraison…"
                maxLength={1000}
              />
            </Field>

            <FormError message={createError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setCreateOpen(false)} disabled={creating}>
                Annuler
              </Button>
              <Button onClick={createOrder} loading={creating}>
                Créer la commande
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(detail)}
        onOpenChange={(value) => {
          if (!value) setDetail(null);
        }}
      >
        <DialogContent
          title={detail ? `Commande ${detail.orderNumber}` : "Commande"}
          description={detail ? `${detail.customerName} · ${detail.customerEmail}` : ""}
          className="max-w-3xl"
        >
          {detail ? (
            <div className="space-y-6">
              <div className="grid gap-4 sm:grid-cols-3">
                <div className="border border-line px-3 py-2.5">
                  <p className="label">Statut</p>
                  <div className="mt-1">
                    <StatusBadge status={detail.status} />
                  </div>
                </div>
                <div className="border border-line px-3 py-2.5">
                  <p className="label">Total</p>
                  <p className="num mt-1 text-[14px] font-semibold text-ink">
                    {formatCurrency(detail.total)}
                  </p>
                </div>
                <div className="border border-line px-3 py-2.5">
                  <p className="label">Date</p>
                  <p className="num mt-1 text-[12px] text-ink">
                    {formatDateTime(detail.orderDate)}
                  </p>
                </div>
              </div>

              <div>
                <p className="label mb-2">Lignes</p>
                <TableShell minWidth={520}>
                  <thead>
                    <tr>
                      <Th>Produit</Th>
                      <Th className="text-right">Qté</Th>
                      <Th className="text-right">Prix</Th>
                      <Th className="text-right">Sous-total</Th>
                    </tr>
                  </thead>
                  <tbody>
                    {detail.items.map((item: OrderItem) => (
                      <tr key={item.id}>
                        <Td className="text-[12.5px] text-ink">{item.productName}</Td>
                        <Td className="num text-right text-[12px] text-muted">
                          {formatNumber(item.quantity)}
                        </Td>
                        <Td className="num text-right text-[12px] text-muted">
                          {formatCurrency(item.unitPrice)}
                        </Td>
                        <Td className="num text-right text-[12.5px] font-medium text-ink">
                          {formatCurrency(item.subtotal)}
                        </Td>
                      </tr>
                    ))}
                  </tbody>
                </TableShell>
              </div>

              {detail.delivery ? (
                <div className="border border-line p-4">
                  <p className="label mb-2">Livraison</p>
                  <p className="text-[12.5px] text-ink">
                    {detail.delivery.address}, {detail.delivery.city},{" "}
                    {detail.delivery.country}
                  </p>
                  <div className="mt-2 flex flex-wrap gap-x-5 gap-y-1 text-[12px] text-white/60">
                    <span>{detail.delivery.carrier ?? "Transporteur inconnu"}</span>
                    <span>{titleCase(detail.delivery.status)}</span>
                    {detail.delivery.trackingNumber ? (
                      <span className="num">Suivi {detail.delivery.trackingNumber}</span>
                    ) : null}
                  </div>
                </div>
              ) : null}

              {detail.notes ? (
                <div>
                  <p className="label mb-2">Note</p>
                  <p className="whitespace-pre-wrap border border-line bg-bone-2/30 px-3 py-2.5 text-[12.5px] leading-relaxed text-ink">
                    {detail.notes}
                  </p>
                </div>
              ) : null}

              <div>
                <p className="label mb-2">Changer le statut</p>
                <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
                  {STATUS_OPTIONS.filter((option) => option.value !== "ALL").map(
                    (option) => (
                      <Button
                        key={option.value}
                        variant={detail.status === option.value ? "solid" : "outline"}
                        size="sm"
                        disabled={detail.status === option.value}
                        loading={actionKey === `status-${detail.orderId}-${option.value}`}
                        onClick={() => patchStatus(detail, option.value as OrderStatus)}
                      >
                        {option.label}
                      </Button>
                    ),
                  )}
                </div>
              </div>

              <div className="flex justify-end gap-2 border-t border-line pt-4">
                <Button variant="outline" onClick={() => openDelivery(detail)}>
                  <Truck className="size-3.5" strokeWidth={1.5} />
                  Livraison
                </Button>
                <Button variant="ghost" onClick={() => setDetail(null)}>
                  Fermer
                </Button>
              </div>
            </div>
          ) : null}
        </DialogContent>
      </Dialog>

      <Dialog
        open={Boolean(deliveryFor)}
        onOpenChange={(value) => {
          if (!value) setDeliveryFor(null);
        }}
      >
        <DialogContent
          title={deliveryFor?.delivery ? "Mettre à jour la livraison" : "Créer la livraison"}
          description={deliveryFor ? `Commande ${deliveryFor.orderNumber}` : ""}
        >
          <div className="space-y-5">
            {!deliveryFor?.delivery ? (
              <>
                <Field label="Adresse" htmlFor="delivery-address" required>
                  <Input
                    id="delivery-address"
                    value={deliveryForm.address}
                    onChange={(event) =>
                      setDeliveryForm({ ...deliveryForm, address: event.target.value })
                    }
                    maxLength={255}
                  />
                </Field>
                <div className="grid gap-4 sm:grid-cols-2">
                  <Field label="Ville" htmlFor="delivery-city" required>
                    <Input
                      id="delivery-city"
                      value={deliveryForm.city}
                      onChange={(event) =>
                        setDeliveryForm({ ...deliveryForm, city: event.target.value })
                      }
                      maxLength={120}
                    />
                  </Field>
                  <Field label="Pays" htmlFor="delivery-country">
                    <Input
                      id="delivery-country"
                      value={deliveryForm.country}
                      onChange={(event) =>
                        setDeliveryForm({ ...deliveryForm, country: event.target.value })
                      }
                      maxLength={80}
                    />
                  </Field>
                </div>
                <Field label="Transporteur" htmlFor="delivery-carrier">
                  <SelectField
                    value={deliveryForm.carrier}
                    onValueChange={(value) =>
                      setDeliveryForm({ ...deliveryForm, carrier: value })
                    }
                    options={CARRIERS}
                  />
                </Field>
              </>
            ) : (
              <>
                <div className="border border-line px-3 py-2.5">
                  <p className="label">Destination</p>
                  <p className="mt-1 text-[12.5px] text-ink">
                    {deliveryFor.delivery.address}, {deliveryFor.delivery.city}
                  </p>
                </div>
                <Field label="Statut de livraison" htmlFor="delivery-status">
                  <SelectField
                    value={deliveryForm.status}
                    onValueChange={(value) =>
                      setDeliveryForm({ ...deliveryForm, status: value })
                    }
                    options={DELIVERY_STATUS}
                  />
                </Field>
                <div className="grid gap-4 sm:grid-cols-2">
                  <Field label="Transporteur" htmlFor="delivery-carrier-update">
                    <SelectField
                      value={deliveryForm.carrier}
                      onValueChange={(value) =>
                        setDeliveryForm({ ...deliveryForm, carrier: value })
                      }
                      options={CARRIERS}
                    />
                  </Field>
                  <Field label="Numéro de suivi" htmlFor="delivery-tracking" hint="émis par le service">
                    <Input
                      id="delivery-tracking"
                      value={deliveryFor.delivery.trackingNumber ?? "—"}
                      readOnly
                      disabled
                      className="text-[13px]"
                    />
                  </Field>
                </div>
              </>
            )}
            <FormError message={deliveryError} />
            <DialogFooter>
              <Button
                variant="ghost"
                onClick={() => setDeliveryFor(null)}
                disabled={deliveryBusy}
              >
                Annuler
              </Button>
              <Button onClick={saveDelivery} loading={deliveryBusy}>
                {deliveryFor?.delivery ? "Mettre à jour" : "Créer la livraison"}
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <ConfirmDialog
        open={Boolean(cancelTarget)}
        onOpenChange={(value) => {
          if (!value) setCancelTarget(null);
        }}
        title="Annuler la commande ?"
        description={`${cancelTarget?.orderNumber ?? ""} passera au statut annulé. Les lignes restent consultables.`}
        confirmLabel="Annuler la commande"
        onConfirm={cancelOrder}
      />
    </div>
  );
}
