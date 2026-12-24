"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import {
  Boxes,
  CirclePlus,
  Layers,
  Package,
  Pencil,
  Plus,
  Store as StoreIcon,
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
import { Chip, StatusBadge } from "@/components/ui/badge";
import { EmptyState, ErrorState, Skeleton, TableSkeleton } from "@/components/ui/states";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { apiFetch, fetcher, messageFrom } from "@/lib/api";
import { useActiveStore } from "@/lib/use-store";
import { formatCurrency, formatDate, formatNumber, titleCase } from "@/lib/utils";
import type { Category, Product, Store } from "@/lib/types";

const PRODUCT_STATUS = [
  { value: "ACTIVE", label: "Actif" },
  { value: "DRAFT", label: "Brouillon" },
  { value: "ARCHIVED", label: "Archivé" },
];

interface ProductForm {
  title: string;
  price: string;
  categoryId: string;
  status: string;
  description: string;
  imageUrl: string;
}

const EMPTY_PRODUCT: ProductForm = {
  title: "",
  price: "",
  categoryId: "",
  status: "ACTIVE",
  description: "",
  imageUrl: "",
};

export default function ProductsPage() {
  const { store, stores, isLoading: storesLoading, select } = useActiveStore();
  const [tab, setTab] = React.useState("produits");

  const storesList = stores ?? [];
  const products = useSWR<Product[]>(
    store ? `/stores/${store.id}/products` : null,
    fetcher,
  );
  const categories = useSWR<Category[]>(
    store ? `/stores/${store.id}/categories` : null,
    fetcher,
  );

  const [storeOpen, setStoreOpen] = React.useState(false);
  const [storeForm, setStoreForm] = React.useState({ name: "", description: "" });
  const [creatingStore, setCreatingStore] = React.useState(false);
  const [storeError, setStoreError] = React.useState<string | null>(null);

  const [productOpen, setProductOpen] = React.useState(false);
  const [editing, setEditing] = React.useState<Product | null>(null);
  const [productForm, setProductForm] = React.useState<ProductForm>(EMPTY_PRODUCT);
  const [savingProduct, setSavingProduct] = React.useState(false);
  const [productError, setProductError] = React.useState<string | null>(null);
  const [deletingProduct, setDeletingProduct] = React.useState<Product | null>(null);

  const [categoryOpen, setCategoryOpen] = React.useState(false);
  const [categoryForm, setCategoryForm] = React.useState({ name: "", description: "" });
  const [creatingCategory, setCreatingCategory] = React.useState(false);
  const [categoryError, setCategoryError] = React.useState<string | null>(null);

  const productList = products.data ?? [];
  const categoryList = categories.data ?? [];

  const activeProducts = productList.filter((product) => product.status === "ACTIVE");
  const catalogueValue = productList.reduce(
    (total, product) => total + Number(product.price || 0),
    0,
  );

  async function createStore() {
    if (!storeForm.name.trim()) {
      setStoreError("Le nom de la boutique est obligatoire.");
      return;
    }
    setCreatingStore(true);
    setStoreError(null);
    try {
      const created = await apiFetch<Store>("/stores", {
        method: "POST",
        body: {
          name: storeForm.name.trim(),
          description: storeForm.description.trim() || null,
          imageUrl: null,
        },
      });
      toast.success("Boutique créée", { description: created.name });
      setStoreOpen(false);
      setStoreForm({ name: "", description: "" });
      select(created.id);
    } catch (error) {
      setStoreError(messageFrom(error));
    } finally {
      setCreatingStore(false);
    }
  }

  function openProductCreate() {
    setEditing(null);
    setProductForm(EMPTY_PRODUCT);
    setProductError(null);
    setProductOpen(true);
  }

  function openProductEdit(product: Product) {
    setEditing(product);
    setProductForm({
      title: product.title,
      price: String(product.price),
      categoryId: product.categoryId ? String(product.categoryId) : "",
      status: product.status ?? "ACTIVE",
      description: product.description ?? "",
      imageUrl: product.imageUrl ?? "",
    });
    setProductError(null);
    setProductOpen(true);
  }

  async function saveProduct() {
    if (!store) return;
    if (!productForm.title.trim()) {
      setProductError("Le titre est obligatoire.");
      return;
    }
    const price = Number(productForm.price);
    if (!Number.isFinite(price) || price < 0) {
      setProductError("Indiquez un prix valide.");
      return;
    }
    if (productForm.imageUrl && !/^https?:\/\/\S+$/.test(productForm.imageUrl)) {
      setProductError("L'URL de l'image doit commencer par http:// ou https://.");
      return;
    }
    setSavingProduct(true);
    setProductError(null);
    try {
      const body = {
        title: productForm.title.trim(),
        price,
        status: productForm.status,
        categoryId: productForm.categoryId ? Number(productForm.categoryId) : null,
        description: productForm.description.trim() || null,
        imageUrl: productForm.imageUrl.trim() || null,
      };
      if (editing) {
        await apiFetch<Product>(`/products/${editing.productId}`, {
          method: "PUT",
          body,
        });
        toast.success("Produit mis à jour.");
      } else {
        await apiFetch<Product>(`/stores/${store.id}/products`, {
          method: "POST",
          body: {
            title: body.title,
            price: body.price,
            categoryId: body.categoryId,
            description: body.description,
            imageUrl: body.imageUrl,
          },
        });
        toast.success("Produit ajouté au catalogue.");
      }
      setProductOpen(false);
      await products.mutate();
    } catch (error) {
      setProductError(messageFrom(error));
    } finally {
      setSavingProduct(false);
    }
  }

  async function removeProduct() {
    if (!deletingProduct) return;
    try {
      await apiFetch<void>(`/products/${deletingProduct.productId}`, { method: "DELETE" });
      toast.success("Produit supprimé.");
      await products.mutate();
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    } finally {
      setDeletingProduct(null);
    }
  }

  async function createCategory() {
    if (!store) return;
    if (!categoryForm.name.trim()) {
      setCategoryError("Le nom de la catégorie est obligatoire.");
      return;
    }
    setCreatingCategory(true);
    setCategoryError(null);
    try {
      await apiFetch<Category>(`/stores/${store.id}/categories`, {
        method: "POST",
        body: {
          name: categoryForm.name.trim(),
          description: categoryForm.description.trim() || null,
        },
      });
      toast.success("Catégorie créée.");
      setCategoryOpen(false);
      setCategoryForm({ name: "", description: "" });
      await Promise.all([categories.mutate(), products.mutate()]);
    } catch (error) {
      setCategoryError(messageFrom(error));
    } finally {
      setCreatingCategory(false);
    }
  }

  function categoryName(id: number | null): string {
    if (!id) return "non classé";
    return categoryList.find((category) => category.id === id)?.name ?? `#${id}`;
  }

  return (
    <div>
      <PageHeader
        eyebrow="Commerce · catalogue"
        title="Catalogue."
        description="Les boutiques, les fiches produit et les catégories vivent dans le service store. Une fiche produit se rattache à une boutique active."
        actions={
          <>
            <Button size="sm" variant="outline" onClick={() => setStoreOpen(true)}>
              <StoreIcon className="size-3.5" strokeWidth={1.5} />
              Nouvelle boutique
            </Button>
            <Button
              size="sm"
              onClick={openProductCreate}
              disabled={!store}
            >
              <Plus className="size-3.5" strokeWidth={1.5} />
              Nouveau produit
            </Button>
          </>
        }
      />

      {!store && !storesLoading ? (
        <div className="mb-6 flex flex-col gap-4 border border-saffron/40 bg-saffron/[0.07] p-5 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-start gap-3">
            <TriangleAlert className="mt-0.5 size-4 shrink-0 text-saffron" strokeWidth={1.5} />
            <div>
              <p className="text-[13px] font-medium text-ink">Aucune boutique active</p>
              <p className="mt-1 max-w-xl text-[12px] leading-relaxed text-muted">
                Le service store démarre vide. Créez une première boutique pour y
                rattacher des produits, des stocks et des campagnes.
              </p>
            </div>
          </div>
          <Button size="sm" onClick={() => setStoreOpen(true)}>
            <CirclePlus className="size-3.5" strokeWidth={1.5} />
            Créer une boutique
          </Button>
        </div>
      ) : null}

      <StatGrid>
        <StatCell>
          <Stat
            label="Boutiques"
            value={storesLoading ? "—" : formatNumber(storesList.length)}
            hint="dans le service store"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Produits"
            value={products.isLoading ? "—" : formatNumber(productList.length)}
            hint={store ? store.name : "aucune boutique active"}
            accent="clay"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Actifs"
            value={products.isLoading ? "—" : formatNumber(activeProducts.length)}
            hint="visibles en vitrine"
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Valeur catalogue"
            value={products.isLoading ? "—" : formatCurrency(catalogueValue)}
            hint="somme des prix affichés"
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6">
        <Panel label="Boutique active" title="Contexte" bodyClassName="p-4">
          {storesLoading ? (
            <Skeleton className="h-10 w-full" />
          ) : storesList.length === 0 ? (
            <p className="text-[12.5px] text-muted">
              Le service ne contient aucune boutique. La première fiche produit exige une
              boutique.
            </p>
          ) : (
            <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
              <Field label="Boutique de travail" className="sm:w-[320px]">
                <SelectField
                  value={store ? String(store.id) : ""}
                  onValueChange={(value) => select(Number(value))}
                  options={storesList.map((item) => ({
                    value: String(item.id),
                    label: item.name,
                  }))}
                  placeholder="Choisir une boutique"
                />
              </Field>
              <div className="flex flex-wrap items-center gap-3 text-[12px] text-white/60">
                <span>{store ? `#${store.id}` : "—"}</span>
                <span>{categoryList.length} catégories</span>
                <span>{productList.length} produits</span>
              </div>
            </div>
          )}
        </Panel>
      </div>

      <Tabs value={tab} onValueChange={setTab} className="mt-6">
        <TabsList>
          <TabsTrigger value="produits" count={productList.length}>
            Produits
          </TabsTrigger>
          <TabsTrigger value="categories" count={categoryList.length}>
            Catégories
          </TabsTrigger>
          <TabsTrigger value="boutiques" count={storesList.length}>
            Boutiques
          </TabsTrigger>
        </TabsList>

        <TabsContent value="produits" className="pt-6">
          <Panel
            label="Catalogue"
            title="Fiches produit"
            bodyClassName="p-0"
            action={
              <Button size="sm" onClick={openProductCreate} disabled={!store}>
                <Plus className="size-3.5" strokeWidth={1.5} />
                Ajouter
              </Button>
            }
          >
            {!store ? (
              <EmptyState
                className="border-0"
                icon={<StoreIcon className="size-6" strokeWidth={1.25} />}
                title="Sélectionnez une boutique"
                description="Le catalogue s'affiche pour la boutique active."
              />
            ) : products.error ? (
              <div className="p-4">
                <ErrorState message={messageFrom(products.error)} onRetry={() => products.mutate()} />
              </div>
            ) : products.isLoading ? (
              <TableSkeleton rows={6} columns={6} />
            ) : productList.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Package className="size-6" strokeWidth={1.25} />}
                title="Catalogue vide"
                description="Une fiche produit porte un titre, un prix, une catégorie et un visuel. Elle alimente ensuite les commandes et les stocks."
                action={
                  <Button size="sm" onClick={openProductCreate}>
                    Créer une fiche produit
                  </Button>
                }
              />
            ) : (
              <TableShell minWidth={860} className="border-0">
                <thead>
                  <tr>
                    <Th>Produit</Th>
                    <Th>Catégorie</Th>
                    <Th>Statut</Th>
                    <Th className="text-right">Prix</Th>
                    <Th>Créé</Th>
                    <Th />
                  </tr>
                </thead>
                <tbody>
                  {productList.map((product) => (
                    <tr key={product.productId}>
                      <Td>
                        <span className="block max-w-[280px] truncate text-[13px] text-ink">
                          {product.title}
                        </span>
                        <span className="block max-w-[280px] truncate text-[11px] text-muted">
                          {product.description || "sans description"}
                        </span>
                      </Td>
                      <Td>
                        <Chip tone="outline">{categoryName(product.categoryId)}</Chip>
                      </Td>
                      <Td>
                        <StatusBadge status={product.status ?? "DRAFT"} />
                      </Td>
                      <Td className="num text-right text-[12.5px] font-medium text-ink">
                        {formatCurrency(product.price)}
                      </Td>
                      <Td className="num text-[12px] text-muted">
                        {formatDate(product.createdAt)}
                      </Td>
                      <Td>
                        <div className="flex items-center justify-end gap-1">
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={() => openProductEdit(product)}
                            aria-label={`Modifier ${product.title}`}
                          >
                            <Pencil className="size-3.5" strokeWidth={1.5} />
                          </Button>
                          <Button
                            variant="ghost"
                            size="sm"
                            onClick={() => setDeletingProduct(product)}
                            aria-label={`Supprimer ${product.title}`}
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

        <TabsContent value="categories" className="pt-6">
          <Panel
            label="Taxonomie"
            title="Catégories"
            bodyClassName="p-0"
            action={
              <Button size="sm" onClick={() => setCategoryOpen(true)} disabled={!store}>
                <Plus className="size-3.5" strokeWidth={1.5} />
                Nouvelle catégorie
              </Button>
            }
          >
            {!store ? (
              <EmptyState
                className="border-0"
                icon={<Layers className="size-6" strokeWidth={1.25} />}
                title="Sélectionnez une boutique"
                description="Les catégories sont propres à chaque boutique."
              />
            ) : categories.error ? (
              <div className="p-4">
                <ErrorState
                  message={messageFrom(categories.error)}
                  onRetry={() => categories.mutate()}
                />
              </div>
            ) : categories.isLoading ? (
              <TableSkeleton rows={4} columns={3} />
            ) : categoryList.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Layers className="size-6" strokeWidth={1.25} />}
                title="Aucune catégorie"
                description="Une catégorie range les produits. Elle est optionnelle sur la fiche."
                action={
                  <Button size="sm" onClick={() => setCategoryOpen(true)}>
                    Créer une catégorie
                  </Button>
                }
              />
            ) : (
              <ul className="divide-y divide-line">
                {categoryList.map((category) => {
                  const count = productList.filter(
                    (product) => product.categoryId === category.id,
                  ).length;
                  return (
                    <li
                      key={category.id}
                      className="flex items-center justify-between gap-4 px-4 py-4"
                    >
                      <div className="min-w-0">
                        <p className="text-[13px] text-ink">{category.name}</p>
                        <p className="truncate text-[11.5px] text-muted">
                          {category.description || "sans description"}
                        </p>
                      </div>
                      <span className="num shrink-0 text-[12px] text-white/60">
                        {formatNumber(count)} produit{count > 1 ? "s" : ""}
                      </span>
                    </li>
                  );
                })}
              </ul>
            )}
          </Panel>
        </TabsContent>

        <TabsContent value="boutiques" className="pt-6">
          <Panel
            label="Réseau"
            title="Boutiques déclarées"
            bodyClassName="p-0"
            action={
              <Button size="sm" onClick={() => setStoreOpen(true)}>
                <Plus className="size-3.5" strokeWidth={1.5} />
                Nouvelle boutique
              </Button>
            }
          >
            {storesLoading ? (
              <div className="space-y-2 p-4">
                <Skeleton className="h-16 w-full" />
                <Skeleton className="h-16 w-full" />
              </div>
            ) : storesList.length === 0 ? (
              <EmptyState
                className="border-0"
                icon={<Boxes className="size-6" strokeWidth={1.25} />}
                title="Aucune boutique"
                description="Le service store est vide. Une boutique est le point d'ancrage des produits, stocks et campagnes."
                action={
                  <Button size="sm" onClick={() => setStoreOpen(true)}>
                    Créer la première boutique
                  </Button>
                }
              />
            ) : (
              <ul className="divide-y divide-line">
                {storesList.map((item) => (
                  <li
                    key={item.id}
                    className="flex flex-col gap-3 px-4 py-4 sm:flex-row sm:items-center sm:justify-between"
                  >
                    <div className="min-w-0">
                      <div className="flex items-center gap-2">
                        <p className="text-[13.5px] font-medium text-ink">{item.name}</p>
                        {store?.id === item.id ? <Chip tone="clay">active</Chip> : null}
                      </div>
                      <p className="mt-0.5 max-w-xl truncate text-[11.5px] text-muted">
                        {item.description || "sans description"}
                      </p>
                    </div>
                    <div className="flex items-center gap-3">
                      <span className="num text-[12px] text-white/55">
                        #{item.id}
                      </span>
                      {store?.id === item.id ? (
                        <Chip tone="outline">sélectionnée</Chip>
                      ) : (
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => select(item.id)}
                        >
                          Activer
                        </Button>
                      )}
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </Panel>
        </TabsContent>
      </Tabs>

      <Dialog open={storeOpen} onOpenChange={setStoreOpen}>
        <DialogContent
          title="Nouvelle boutique"
          description="Un nom suffit. La description reste optionnelle."
        >
          <div className="space-y-5">
            <Field label="Nom" htmlFor="store-name" required>
              <Input
                id="store-name"
                value={storeForm.name}
                onChange={(event) =>
                  setStoreForm({ ...storeForm, name: event.target.value })
                }
                placeholder="Maison Safran"
                maxLength={160}
              />
            </Field>
            <Field label="Description" htmlFor="store-description" hint="optionnel">
              <Textarea
                id="store-description"
                value={storeForm.description}
                onChange={(event) =>
                  setStoreForm({ ...storeForm, description: event.target.value })
                }
                placeholder="Céramique utilitaire, safran, textiles tissés main."
                maxLength={1000}
              />
            </Field>
            <FormError message={storeError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setStoreOpen(false)} disabled={creatingStore}>
                Annuler
              </Button>
              <Button onClick={createStore} loading={creatingStore}>
                Créer la boutique
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <Dialog open={productOpen} onOpenChange={setProductOpen}>
        <DialogContent
          title={editing ? "Modifier le produit" : "Nouveau produit"}
          description={
            store ? `Boutique · ${store.name}` : "Sélectionnez une boutique active."
          }
        >
          <div className="space-y-5">
            <Field label="Titre" htmlFor="product-title" required>
              <Input
                id="product-title"
                value={productForm.title}
                onChange={(event) =>
                  setProductForm({ ...productForm, title: event.target.value })
                }
                placeholder="Bols en céramique — grès émaillé"
                maxLength={200}
              />
            </Field>
            <div className="grid gap-5 sm:grid-cols-2">
              <Field label="Prix" htmlFor="product-price" hint="TND" required>
                <Input
                  id="product-price"
                  type="number"
                  min={0}
                  step="0.01"
                  value={productForm.price}
                  onChange={(event) =>
                    setProductForm({ ...productForm, price: event.target.value })
                  }
                  className="num text-[13px]"
                />
              </Field>
              <Field label="Catégorie" htmlFor="product-category">
                <SelectField
                  value={productForm.categoryId}
                  onValueChange={(value) =>
                    setProductForm({ ...productForm, categoryId: value })
                  }
                  options={categoryList.map((category) => ({
                    value: String(category.id),
                    label: category.name,
                  }))}
                  placeholder="Non classé"
                />
              </Field>
            </div>
            {editing ? (
              <Field label="Statut" htmlFor="product-status">
                <SelectField
                  value={productForm.status}
                  onValueChange={(value) =>
                    setProductForm({ ...productForm, status: value })
                  }
                  options={PRODUCT_STATUS}
                />
              </Field>
            ) : null}
            <Field label="Description" htmlFor="product-description">
              <Textarea
                id="product-description"
                value={productForm.description}
                onChange={(event) =>
                  setProductForm({ ...productForm, description: event.target.value })
                }
                placeholder="Matière, dimensions, usage, entretien."
                maxLength={2000}
              />
            </Field>
            <Field label="Image" htmlFor="product-image" hint="URL http(s)">
              <Input
                id="product-image"
                value={productForm.imageUrl}
                onChange={(event) =>
                  setProductForm({ ...productForm, imageUrl: event.target.value })
                }
                placeholder="https://…"
                maxLength={1000}
              />
            </Field>
            <FormError message={productError} />
            <DialogFooter>
              <Button variant="ghost" onClick={() => setProductOpen(false)} disabled={savingProduct}>
                Annuler
              </Button>
              <Button onClick={saveProduct} loading={savingProduct}>
                {editing ? "Enregistrer" : "Créer le produit"}
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <Dialog open={categoryOpen} onOpenChange={setCategoryOpen}>
        <DialogContent
          title="Nouvelle catégorie"
          description="Un nom, une description. Elle apparaîtra dans les fiches produit de la boutique."
        >
          <div className="space-y-5">
            <Field label="Nom" htmlFor="category-name" required>
              <Input
                id="category-name"
                value={categoryForm.name}
                onChange={(event) =>
                  setCategoryForm({ ...categoryForm, name: event.target.value })
                }
                placeholder="Art de la table"
                maxLength={120}
              />
            </Field>
            <Field label="Description" htmlFor="category-description" hint="optionnel">
              <Textarea
                id="category-description"
                value={categoryForm.description}
                onChange={(event) =>
                  setCategoryForm({ ...categoryForm, description: event.target.value })
                }
                maxLength={500}
              />
            </Field>
            <FormError message={categoryError} />
            <DialogFooter>
              <Button
                variant="ghost"
                onClick={() => setCategoryOpen(false)}
                disabled={creatingCategory}
              >
                Annuler
              </Button>
              <Button onClick={createCategory} loading={creatingCategory}>
                Créer la catégorie
              </Button>
            </DialogFooter>
          </div>
        </DialogContent>
      </Dialog>

      <ConfirmDialog
        open={Boolean(deletingProduct)}
        onOpenChange={(value) => {
          if (!value) setDeletingProduct(null);
        }}
        title="Supprimer ce produit ?"
        description={`« ${deletingProduct?.title ?? ""} » sera retiré du catalogue. Les commandes passées conservent leur historique.`}
        confirmLabel="Supprimer"
        onConfirm={removeProduct}
      />
    </div>
  );
}
