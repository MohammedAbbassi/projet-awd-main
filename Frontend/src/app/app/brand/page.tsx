"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import {
  Download,
  ExternalLink,
  Image as ImageIcon,
  Palette,
  Plus,
  Save,
  Trash,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Panel, TableShell, Td, Th } from "@/components/app/panel";
import { Button, IconButton } from "@/components/ui/button";
import { Field, FormError, Input, Textarea } from "@/components/ui/field";
import { SelectField } from "@/components/ui/select";
import { Dialog, DialogContent, DialogFooter } from "@/components/ui/dialog";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Chip } from "@/components/ui/badge";
import { EmptyState, ErrorState, Skeleton, TableSkeleton } from "@/components/ui/states";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { apiFetch, fetcher, messageFrom } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { cn, formatDate, formatNumber } from "@/lib/utils";
import type {
  AssetType,
  Brand,
  BrandAsset,
  BrandIdentityKit,
  PaletteSuggestion,
  StartupProject,
} from "@/lib/types";

const ASSET_TYPE_OPTIONS: { value: AssetType; label: string }[] = [
  { value: "LOGO", label: "Logo" },
  { value: "BANNER", label: "Bannière" },
  { value: "ICON", label: "Icône" },
  { value: "FAVICON", label: "Favicon" },
  { value: "TYPOGRAPHY", label: "Typographie" },
  { value: "GUIDELINE", label: "Charte / Guideline" },
];

const DEFAULT_COLORS = {
  primaryColor: "#1D3557",
  secondaryColor: "#457B9D",
  accentColor: "#E63946",
  backgroundColor: "#F1FAEE",
};

interface BrandForm {
  projectId: string;
  name: string;
  slogan: string;
  description: string;
  brandVoice: string;
  logoUrl: string;
  fontHeading: string;
  fontBody: string;
  primaryColor: string;
  secondaryColor: string;
  accentColor: string;
  backgroundColor: string;
}

const EMPTY_BRAND: BrandForm = {
  projectId: "none",
  name: "",
  slogan: "",
  description: "",
  brandVoice: "",
  logoUrl: "",
  fontHeading: "Playfair Display",
  fontBody: "Inter",
  ...DEFAULT_COLORS,
};

interface AssetForm {
  assetName: string;
  assetType: AssetType;
  fileUrl: string;
  mimeType: string;
  fileSize: string;
}

const EMPTY_ASSET: AssetForm = {
  assetName: "",
  assetType: "LOGO",
  fileUrl: "",
  mimeType: "",
  fileSize: "",
};

function safeHex(value: string | null | undefined, fallback: string): string {
  if (!value) return fallback;
  return /^#[0-9a-fA-F]{6}$/.test(value.trim()) ? value.trim() : fallback;
}

function brandToForm(brand: Brand): BrandForm {
  return {
    projectId: brand.projectId ? String(brand.projectId) : "none",
    name: brand.name ?? "",
    slogan: brand.slogan ?? "",
    description: brand.description ?? "",
    brandVoice: brand.brandVoice ?? "",
    logoUrl: brand.logoUrl ?? "",
    fontHeading: brand.fontHeading ?? "Playfair Display",
    fontBody: brand.fontBody ?? "Inter",
    primaryColor: brand.primaryColor ?? DEFAULT_COLORS.primaryColor,
    secondaryColor: brand.secondaryColor ?? DEFAULT_COLORS.secondaryColor,
    accentColor: brand.accentColor ?? DEFAULT_COLORS.accentColor,
    backgroundColor: brand.backgroundColor ?? DEFAULT_COLORS.backgroundColor,
  };
}

function ColorInput({
  id,
  label,
  value,
  fallback,
  onChange,
}: {
  id: string;
  label: string;
  value: string;
  fallback: string;
  onChange: (value: string) => void;
}) {
  return (
    <Field label={label} htmlFor={id}>
      <div className="flex items-center gap-2">
        <input
          type="color"
          aria-label={label}
          value={safeHex(value, fallback)}
          onChange={(event) => onChange(event.target.value.toUpperCase())}
          className="h-10 w-12 shrink-0 cursor-pointer border border-line bg-transparent p-0.5"
        />
        <Input
          id={id}
          value={value}
          onChange={(event) => onChange(event.target.value)}
          placeholder={fallback}
          className="text-[12.5px] uppercase tracking-[0.04em]"
        />
      </div>
    </Field>
  );
}

export default function BrandStudioPage() {
  const { profile, session } = useAuth();
  const [tab, setTab] = React.useState("charte");
  const [activeBrandId, setActiveBrandId] = React.useState<number | null>(null);

  const brands = useSWR<Brand[]>("/api/brands", fetcher, {
    revalidateOnFocus: false,
  });
  const palettes = useSWR<PaletteSuggestion[]>("/api/brands/palettes/suggestions", fetcher, {
    revalidateOnFocus: false,
  });
  const projects = useSWR<StartupProject[]>("/api/projects", fetcher, {
    revalidateOnFocus: false,
    shouldRetryOnError: false,
  });

  const brandList = brands.data ?? [];
  const paletteList = palettes.data ?? [];
  const projectList = projects.data ?? [];

  React.useEffect(() => {
    if (brandList.length === 0) {
      if (activeBrandId !== null) setActiveBrandId(null);
      return;
    }
    const exists = brandList.some((b) => b.id === activeBrandId);
    if (!exists) setActiveBrandId(brandList[0].id);
  }, [brandList, activeBrandId]);

  const activeBrand = brandList.find((b) => b.id === activeBrandId) ?? null;

  const assets = useSWR<BrandAsset[]>(
    activeBrand ? `/api/brands/${activeBrand.id}/assets` : null,
    fetcher,
    { revalidateOnFocus: false },
  );
  const assetList = assets.data ?? [];

  // Inline editor form synced with activeBrand
  const [editForm, setEditForm] = React.useState<BrandForm>(EMPTY_BRAND);
  const [savingEdit, setSavingEdit] = React.useState(false);
  const [editError, setEditError] = React.useState<string | null>(null);
  const [applyingPalette, setApplyingPalette] = React.useState<string | null>(null);
  const [exportingKit, setExportingKit] = React.useState(false);

  React.useEffect(() => {
    if (activeBrand) {
      setEditForm(brandToForm(activeBrand));
      setEditError(null);
    }
  }, [activeBrand]);

  // Create Brand dialog
  const [createOpen, setCreateOpen] = React.useState(false);
  const [createForm, setCreateForm] = React.useState<BrandForm>(EMPTY_BRAND);
  const [creatingBrand, setCreatingBrand] = React.useState(false);
  const [createError, setCreateError] = React.useState<string | null>(null);
  const [deletingBrand, setDeletingBrand] = React.useState<Brand | null>(null);

  // Add Asset dialog
  const [assetOpen, setAssetOpen] = React.useState(false);
  const [assetForm, setAssetForm] = React.useState<AssetForm>(EMPTY_ASSET);
  const [savingAsset, setSavingAsset] = React.useState(false);
  const [assetError, setAssetError] = React.useState<string | null>(null);
  const [deletingAsset, setDeletingAsset] = React.useState<BrandAsset | null>(null);

  const projectOptions = React.useMemo(
    () => [
      { value: "none", label: "Aucun projet lié" },
      ...projectList.map((project) => ({
        value: String(project.id),
        label: project.name,
      })),
    ],
    [projectList],
  );

  function buildBrandPayload(form: BrandForm, fallbackOwnerEmail?: string | null) {
    return {
      projectId: form.projectId !== "none" ? Number(form.projectId) : null,
      name: form.name.trim(),
      slogan: form.slogan.trim() || null,
      description: form.description.trim() || null,
      ownerEmail: fallbackOwnerEmail ?? profile?.email ?? session?.email ?? null,
      primaryColor: form.primaryColor.trim() || null,
      secondaryColor: form.secondaryColor.trim() || null,
      accentColor: form.accentColor.trim() || null,
      backgroundColor: form.backgroundColor.trim() || null,
      fontHeading: form.fontHeading.trim() || null,
      fontBody: form.fontBody.trim() || null,
      logoUrl: form.logoUrl.trim() || null,
      brandVoice: form.brandVoice.trim() || null,
    };
  }

  async function createBrand() {
    if (!createForm.name.trim()) {
      setCreateError("Le nom de la marque est obligatoire.");
      return;
    }
    setCreatingBrand(true);
    setCreateError(null);
    try {
      const created = await apiFetch<Brand>("/api/brands", {
        method: "POST",
        body: buildBrandPayload(createForm),
      });
      toast.success("Marque créée", { description: created.name });
      setCreateOpen(false);
      setCreateForm(EMPTY_BRAND);
      await brands.mutate();
      setActiveBrandId(created.id);
    } catch (error) {
      setCreateError(messageFrom(error));
    } finally {
      setCreatingBrand(false);
    }
  }

  async function saveBrandChanges() {
    if (!activeBrand) return;
    if (!editForm.name.trim()) {
      setEditError("Le nom de la marque est obligatoire.");
      return;
    }
    setSavingEdit(true);
    setEditError(null);
    try {
      await apiFetch<Brand>(`/api/brands/${activeBrand.id}`, {
        method: "PUT",
        body: buildBrandPayload(editForm, activeBrand.ownerEmail),
      });
      toast.success("Charte mise à jour.");
      await brands.mutate();
    } catch (error) {
      setEditError(messageFrom(error));
    } finally {
      setSavingEdit(false);
    }
  }

  async function applyPalette(palette: PaletteSuggestion) {
    if (!activeBrand) return;
    setApplyingPalette(palette.name);
    try {
      const nextForm: BrandForm = {
        ...brandToForm(activeBrand),
        primaryColor: palette.primary,
        secondaryColor: palette.secondary,
        accentColor: palette.accent,
        backgroundColor: palette.background,
      };
      await apiFetch<Brand>(`/api/brands/${activeBrand.id}`, {
        method: "PUT",
        body: buildBrandPayload(nextForm, activeBrand.ownerEmail),
      });
      toast.success(`Palette « ${palette.name} » appliquée.`);
      await brands.mutate();
    } catch (error) {
      toast.error("Application impossible", { description: messageFrom(error) });
    } finally {
      setApplyingPalette(null);
    }
  }

  async function exportBrandKit() {
    if (!activeBrand) return;
    setExportingKit(true);
    try {
      const kit = await apiFetch<BrandIdentityKit>(`/api/brands/${activeBrand.id}/identity-kit`);
      const blob = new Blob([JSON.stringify(kit, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement("a");
      const slug = kit.brandName.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/(^-|-$)/g, "");
      anchor.href = url;
      anchor.download = `${slug || "brand"}-identity-kit.json`;
      document.body.appendChild(anchor);
      anchor.click();
      anchor.remove();
      URL.revokeObjectURL(url);
      toast.success("Brand Kit exporté.");
    } catch (error) {
      toast.error("Export impossible", { description: messageFrom(error) });
    } finally {
      setExportingKit(false);
    }
  }

  async function removeBrand() {
    if (!deletingBrand) return;
    try {
      await apiFetch<void>(`/api/brands/${deletingBrand.id}`, { method: "DELETE" });
      toast.success("Marque supprimée.");
      setDeletingBrand(null);
      await brands.mutate();
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    }
  }

  async function addAsset() {
    if (!activeBrand) return;
    if (!assetForm.assetName.trim() || !assetForm.fileUrl.trim()) {
      setAssetError("Le nom et l'URL du fichier sont obligatoires.");
      return;
    }
    const rawSize = assetForm.fileSize.trim();
    const parsedSize = rawSize === "" ? null : Number(rawSize);
    if (parsedSize !== null && (!Number.isFinite(parsedSize) || parsedSize < 0)) {
      setAssetError("Indiquez une taille valide (en octets).");
      return;
    }
    setSavingAsset(true);
    setAssetError(null);
    try {
      await apiFetch<BrandAsset>(`/api/brands/${activeBrand.id}/assets`, {
        method: "POST",
        body: {
          assetName: assetForm.assetName.trim(),
          assetType: assetForm.assetType,
          fileUrl: assetForm.fileUrl.trim(),
          mimeType: assetForm.mimeType.trim() || null,
          fileSize: parsedSize,
        },
      });
      toast.success("Ressource ajoutée.");
      setAssetOpen(false);
      setAssetForm(EMPTY_ASSET);
      await assets.mutate();
    } catch (error) {
      setAssetError(messageFrom(error));
    } finally {
      setSavingAsset(false);
    }
  }

  async function removeAsset() {
    if (!deletingAsset) return;
    try {
      await apiFetch<void>(`/api/brands/assets/${deletingAsset.id}`, { method: "DELETE" });
      toast.success("Ressource supprimée.");
      setDeletingAsset(null);
      await assets.mutate();
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    }
  }

  const previewPrimary = safeHex(editForm.primaryColor, DEFAULT_COLORS.primaryColor);
  const previewSecondary = safeHex(editForm.secondaryColor, DEFAULT_COLORS.secondaryColor);
  const previewAccent = safeHex(editForm.accentColor, DEFAULT_COLORS.accentColor);
  const previewBackground = safeHex(editForm.backgroundColor, DEFAULT_COLORS.backgroundColor);

  return (
    <div>
      <PageHeader
        eyebrow="Création · marque"
        title="Brand Studio."
        description="Composez l'identité visuelle, les systèmes de couleurs, les typographies et les ressources de vos marques via le service brand-studio."
        actions={
          <>
            {activeBrand ? (
              <Button
                variant="outline"
                size="sm"
                onClick={exportBrandKit}
                loading={exportingKit}
              >
                <Download className="size-3.5" strokeWidth={1.5} />
                Exporter Brand Kit
              </Button>
            ) : null}
            <Button
              size="sm"
              onClick={() => {
                setCreateForm(EMPTY_BRAND);
                setCreateError(null);
                setCreateOpen(true);
              }}
            >
              <Plus className="size-3.5" strokeWidth={1.5} />
              Nouvelle marque
            </Button>
          </>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Marques configurées"
            value={brands.isLoading ? <Skeleton className="h-9 w-16" /> : formatNumber(brandList.length)}
            hint={activeBrand ? `marque active : ${activeBrand.name}` : "aucune marque créée"}
            accent="clay"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Ressources visuelles"
            value={
              assets.isLoading && activeBrand ? (
                <Skeleton className="h-9 w-16" />
              ) : (
                formatNumber(assetList.length)
              )
            }
            hint="logos, bannières, guidelines"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Typographie active"
            value={
              <span className="text-[18px] leading-tight">
                {activeBrand?.fontHeading || "—"}
              </span>
            }
            hint={`corps : ${activeBrand?.fontBody || "—"}`}
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Palettes Maghreb"
            value={palettes.isLoading ? <Skeleton className="h-9 w-12" /> : formatNumber(paletteList.length)}
            hint="prêtes à appliquer en un clic"
            accent="sage"
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6">
        <Panel
          label="Identité"
          title="Marque active & aperçu en direct"
          action={
            activeBrand ? (
              <Button variant="danger" size="sm" onClick={() => setDeletingBrand(activeBrand)}>
                <Trash className="size-3.5" strokeWidth={1.5} />
                Supprimer
              </Button>
            ) : null
          }
          bodyClassName="p-4"
        >
          {brands.error ? (
            <ErrorState message={messageFrom(brands.error)} onRetry={() => brands.mutate()} />
          ) : brands.isLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-36 w-full" />
            </div>
          ) : brandList.length === 0 ? (
            <EmptyState
              className="border-0"
              icon={<Palette className="size-6" strokeWidth={1.25} />}
              title="Aucune marque configurée"
              description="Créez votre première identité visuelle pour gérer la charte, les ressources et les palettes Maghreb."
              action={
                <Button
                  size="sm"
                  onClick={() => {
                    setCreateForm(EMPTY_BRAND);
                    setCreateError(null);
                    setCreateOpen(true);
                  }}
                >
                  <Plus className="size-3.5" strokeWidth={1.5} />
                  Créer une marque
                </Button>
              }
            />
          ) : (
            <div className="space-y-5">
              <div className="flex flex-wrap gap-2">
                {brandList.map((brand) => {
                  const selected = brand.id === activeBrand?.id;
                  return (
                    <button
                      key={brand.id}
                      type="button"
                      onClick={() => setActiveBrandId(brand.id)}
                      className={cn(
                        "flex items-center gap-2 border px-3 py-2 text-[12px] transition-colors",
                        selected
                          ? "border-ink bg-ink text-bone"
                          : "border-line bg-bone text-ink hover:border-bone-3 hover:bg-bone-2",
                      )}
                    >
                      <span
                        aria-hidden
                        className="size-2.5 shrink-0 border border-black/15"
                        style={{
                          backgroundColor: safeHex(brand.primaryColor, DEFAULT_COLORS.primaryColor),
                        }}
                      />
                      <span className="font-medium">{brand.name}</span>
                    </button>
                  );
                })}
              </div>

              {activeBrand ? (
                <div className="grid grid-cols-12 gap-4 border-t border-line pt-5">
                  <div
                    className="col-span-12 flex flex-col justify-between border border-line p-6 lg:col-span-7"
                    style={{ backgroundColor: previewBackground, color: previewPrimary }}
                  >
                    <div className="flex items-start justify-between gap-4">
                      <div>
                        <p
                          className="text-[11px] font-medium uppercase tracking-[0.12em]"
                          style={{ color: previewSecondary }}
                        >
                          {editForm.brandVoice || "Ton de marque non défini"}
                        </p>
                        <h3
                          className="mt-2 text-3xl font-semibold leading-tight sm:text-4xl"
                          style={{
                            fontFamily: `"${editForm.fontHeading || "Playfair Display"}", serif`,
                          }}
                        >
                          {editForm.name || activeBrand.name}
                        </h3>
                        {editForm.slogan ? (
                          <p
                            className="mt-2 text-[14px]"
                            style={{
                              fontFamily: `"${editForm.fontBody || "Inter"}", sans-serif`,
                              color: previewSecondary,
                            }}
                          >
                            {editForm.slogan}
                          </p>
                        ) : null}
                      </div>
                      <span
                        className="inline-block size-8 shrink-0 border border-black/10"
                        style={{ backgroundColor: previewAccent }}
                        title={`Accent ${previewAccent}`}
                      />
                    </div>
                    <div className="mt-6 flex flex-wrap items-center justify-between gap-3 border-t border-black/10 pt-3 text-[11.5px] font-medium">
                      <span>{editForm.fontHeading || "Playfair Display"} / {editForm.fontBody || "Inter"}</span>
                      <span>Mis à jour le {formatDate(activeBrand.updatedAt)}</span>
                    </div>
                  </div>

                  <div className="col-span-12 grid grid-cols-2 gap-3 lg:col-span-5">
                    {[
                      { label: "Primaire", hex: previewPrimary },
                      { label: "Secondaire", hex: previewSecondary },
                      { label: "Accent", hex: previewAccent },
                      { label: "Fond", hex: previewBackground },
                    ].map((swatch) => (
                      <div key={swatch.label} className="border border-line bg-bone">
                        <div className="h-14 border-b border-line" style={{ backgroundColor: swatch.hex }} />
                        <div className="px-3 py-2">
                          <p className="label text-[9px]">{swatch.label}</p>
                          <p className="num text-[12px] font-medium uppercase text-ink">{swatch.hex}</p>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              ) : null}
            </div>
          )}
        </Panel>
      </div>

      {activeBrand ? (
        <div className="mt-6">
          <Tabs value={tab} onValueChange={setTab}>
            <TabsList>
              <TabsTrigger value="charte">Charte &amp; Identité</TabsTrigger>
              <TabsTrigger value="assets" count={assetList.length}>
                Ressources visuelles
              </TabsTrigger>
              <TabsTrigger value="palettes" count={paletteList.length}>
                Palettes Maghreb
              </TabsTrigger>
            </TabsList>

            <TabsContent value="charte" className="mt-5">
              <Panel
                label="Système de marque"
                title="Paramètres de la charte"
                action={
                  <Button size="sm" onClick={saveBrandChanges} loading={savingEdit}>
                    <Save className="size-3.5" strokeWidth={1.5} />
                    Enregistrer
                  </Button>
                }
                bodyClassName="p-5"
              >
                <div className="space-y-5">
                  <FormError message={editError} />
                  <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
                    <Field label="Nom de la marque" htmlFor="edit-brand-name" required>
                      <Input
                        id="edit-brand-name"
                        value={editForm.name}
                        onChange={(event) =>
                          setEditForm((prev) => ({ ...prev, name: event.target.value }))
                        }
                      />
                    </Field>
                    <Field label="Slogan" htmlFor="edit-brand-slogan">
                      <Input
                        id="edit-brand-slogan"
                        value={editForm.slogan}
                        onChange={(event) =>
                          setEditForm((prev) => ({ ...prev, slogan: event.target.value }))
                        }
                        placeholder="ex. L'artisanat réinventé"
                      />
                    </Field>
                    <Field label="Ton / Brand voice" htmlFor="edit-brand-voice">
                      <Input
                        id="edit-brand-voice"
                        value={editForm.brandVoice}
                        onChange={(event) =>
                          setEditForm((prev) => ({ ...prev, brandVoice: event.target.value }))
                        }
                        placeholder="ex. Élégant, chaleureux, moderne"
                      />
                    </Field>
                    <Field label="Projet lié">
                      <SelectField
                        value={editForm.projectId}
                        onValueChange={(value) =>
                          setEditForm((prev) => ({ ...prev, projectId: value }))
                        }
                        options={projectOptions}
                      />
                    </Field>
                    <Field label="Police des titres" htmlFor="edit-font-heading">
                      <Input
                        id="edit-font-heading"
                        value={editForm.fontHeading}
                        onChange={(event) =>
                          setEditForm((prev) => ({ ...prev, fontHeading: event.target.value }))
                        }
                        placeholder="Playfair Display"
                      />
                    </Field>
                    <Field label="Police du corps" htmlFor="edit-font-body">
                      <Input
                        id="edit-font-body"
                        value={editForm.fontBody}
                        onChange={(event) =>
                          setEditForm((prev) => ({ ...prev, fontBody: event.target.value }))
                        }
                        placeholder="Inter"
                      />
                    </Field>
                  </div>

                  <Field label="URL du logo" htmlFor="edit-logo-url">
                    <Input
                      id="edit-logo-url"
                      value={editForm.logoUrl}
                      onChange={(event) =>
                        setEditForm((prev) => ({ ...prev, logoUrl: event.target.value }))
                      }
                      placeholder="https://…"
                    />
                  </Field>

                  <Field label="Description" htmlFor="edit-brand-desc">
                    <Textarea
                      id="edit-brand-desc"
                      value={editForm.description}
                      onChange={(event) =>
                        setEditForm((prev) => ({ ...prev, description: event.target.value }))
                      }
                      placeholder="Histoire de la marque, positionnement…"
                    />
                  </Field>

                  <div className="border-t border-line pt-5">
                    <p className="label mb-3 text-[9px]">Palette chromatique</p>
                    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
                      <ColorInput
                        id="edit-color-primary"
                        label="Couleur primaire"
                        value={editForm.primaryColor}
                        fallback={DEFAULT_COLORS.primaryColor}
                        onChange={(value) =>
                          setEditForm((prev) => ({ ...prev, primaryColor: value }))
                        }
                      />
                      <ColorInput
                        id="edit-color-secondary"
                        label="Couleur secondaire"
                        value={editForm.secondaryColor}
                        fallback={DEFAULT_COLORS.secondaryColor}
                        onChange={(value) =>
                          setEditForm((prev) => ({ ...prev, secondaryColor: value }))
                        }
                      />
                      <ColorInput
                        id="edit-color-accent"
                        label="Couleur accent"
                        value={editForm.accentColor}
                        fallback={DEFAULT_COLORS.accentColor}
                        onChange={(value) =>
                          setEditForm((prev) => ({ ...prev, accentColor: value }))
                        }
                      />
                      <ColorInput
                        id="edit-color-background"
                        label="Couleur de fond"
                        value={editForm.backgroundColor}
                        fallback={DEFAULT_COLORS.backgroundColor}
                        onChange={(value) =>
                          setEditForm((prev) => ({ ...prev, backgroundColor: value }))
                        }
                      />
                    </div>
                  </div>
                </div>
              </Panel>
            </TabsContent>

            <TabsContent value="assets" className="mt-5">
              <Panel
                label="Médiathèque"
                title="Ressources visuelles"
                action={
                  <Button
                    size="sm"
                    onClick={() => {
                      setAssetForm(EMPTY_ASSET);
                      setAssetError(null);
                      setAssetOpen(true);
                    }}
                  >
                    <Plus className="size-3.5" strokeWidth={1.5} />
                    Ajouter une ressource
                  </Button>
                }
              >
                {assets.error ? (
                  <div className="p-4">
                    <ErrorState
                      message={messageFrom(assets.error)}
                      onRetry={() => assets.mutate()}
                    />
                  </div>
                ) : assets.isLoading ? (
                  <TableSkeleton rows={4} columns={5} />
                ) : assetList.length === 0 ? (
                  <EmptyState
                    className="border-0"
                    icon={<ImageIcon className="size-6" strokeWidth={1.25} />}
                    title="Aucune ressource visuelle"
                    description="Ajoutez vos logos, bannières, icônes, favicons ou fichiers de charte graphique."
                    action={
                      <Button
                        size="sm"
                        variant="outline"
                        onClick={() => {
                          setAssetForm(EMPTY_ASSET);
                          setAssetError(null);
                          setAssetOpen(true);
                        }}
                      >
                        Ajouter une ressource
                      </Button>
                    }
                  />
                ) : (
                  <TableShell minWidth={680} className="border-0">
                    <thead>
                      <tr>
                        <Th>Nom</Th>
                        <Th>Type</Th>
                        <Th>Fichier</Th>
                        <Th>MIME</Th>
                        <Th>Ajouté le</Th>
                        <Th className="w-[70px] text-right">Action</Th>
                      </tr>
                    </thead>
                    <tbody>
                      {assetList.map((asset) => (
                        <tr key={asset.id}>
                          <Td className="font-medium text-ink">{asset.assetName}</Td>
                          <Td>
                            <Chip tone="outline">{asset.assetType}</Chip>
                          </Td>
                          <Td>
                            <a
                              href={asset.fileUrl}
                              target="_blank"
                              rel="noreferrer"
                              className="inline-flex max-w-[260px] items-center gap-1.5 truncate text-[12px] text-clay hover:underline"
                            >
                              <span className="truncate">{asset.fileUrl}</span>
                              <ExternalLink className="size-3 shrink-0" strokeWidth={1.5} />
                            </a>
                          </Td>
                          <Td className="text-[12px] text-muted">
                            {asset.mimeType || "—"}
                          </Td>
                          <Td className="num text-[12px] text-muted">
                            {formatDate(asset.uploadedAt)}
                          </Td>
                          <Td>
                            <div className="flex justify-end">
                              <IconButton
                                label="Supprimer la ressource"
                                className="hover:text-vermilion"
                                onClick={() => setDeletingAsset(asset)}
                              >
                                <Trash className="size-3.5" strokeWidth={1.5} />
                              </IconButton>
                            </div>
                          </Td>
                        </tr>
                      ))}
                    </tbody>
                  </TableShell>
                )}
              </Panel>
            </TabsContent>

            <TabsContent value="palettes" className="mt-5">
              {palettes.error ? (
                <ErrorState
                  message={messageFrom(palettes.error)}
                  onRetry={() => palettes.mutate()}
                />
              ) : palettes.isLoading ? (
                <div className="grid grid-cols-1 gap-5 md:grid-cols-3">
                  <Skeleton className="h-56 w-full" />
                  <Skeleton className="h-56 w-full" />
                  <Skeleton className="h-56 w-full" />
                </div>
              ) : paletteList.length === 0 ? (
                <EmptyState
                  icon={<Palette className="size-6" strokeWidth={1.25} />}
                  title="Aucune palette disponible"
                  description="Les suggestions chromatiques Maghreb ne sont pas accessibles pour le moment."
                />
              ) : (
                <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
                  {paletteList.map((palette) => (
                    <div
                      key={palette.name}
                      className="flex flex-col border border-line bg-bone"
                    >
                      <div className="grid h-24 grid-cols-4 border-b border-line">
                        {[
                          palette.primary,
                          palette.secondary,
                          palette.accent,
                          palette.background,
                        ].map((hex, index) => (
                          <div
                            key={`${palette.name}-${index}`}
                            style={{ backgroundColor: hex }}
                            title={hex}
                          />
                        ))}
                      </div>
                      <div className="flex flex-1 flex-col p-4">
                        <h3 className="font-display text-xl leading-tight text-ink">
                          {palette.name}
                        </h3>
                        <p className="mt-1.5 flex-1 text-[12.5px] leading-relaxed text-muted">
                          {palette.description}
                        </p>
                        <div className="mt-4 flex flex-wrap gap-1.5">
                          {[
                            palette.primary,
                            palette.secondary,
                            palette.accent,
                            palette.background,
                          ].map((hex, index) => (
                            <span
                              key={`${palette.name}-hex-${index}`}
                              className="rounded-md border border-line px-1.5 py-0.5 text-[11px] font-medium uppercase text-muted"
                            >
                              {hex}
                            </span>
                          ))}
                        </div>
                        <Button
                          variant="outline"
                          size="sm"
                          className="mt-4 w-full"
                          loading={applyingPalette === palette.name}
                          onClick={() => applyPalette(palette)}
                        >
                          Appliquer à la marque
                        </Button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </TabsContent>
          </Tabs>
        </div>
      ) : null}

      {/* Create Brand Dialog */}
      <Dialog open={createOpen} onOpenChange={setCreateOpen}>
        <DialogContent
          title="Nouvelle marque"
          description="Créez une identité de marque reliée ou non à un projet startup."
          className="max-w-xl"
        >
          <div className="space-y-4">
            <FormError message={createError} />
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Nom" htmlFor="new-brand-name" required>
                <Input
                  id="new-brand-name"
                  value={createForm.name}
                  onChange={(event) =>
                    setCreateForm((prev) => ({ ...prev, name: event.target.value }))
                  }
                  placeholder="ex. Medina Atelier"
                />
              </Field>
              <Field label="Projet lié">
                <SelectField
                  value={createForm.projectId}
                  onValueChange={(value) =>
                    setCreateForm((prev) => ({ ...prev, projectId: value }))
                  }
                  options={projectOptions}
                />
              </Field>
            </div>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Slogan" htmlFor="new-brand-slogan">
                <Input
                  id="new-brand-slogan"
                  value={createForm.slogan}
                  onChange={(event) =>
                    setCreateForm((prev) => ({ ...prev, slogan: event.target.value }))
                  }
                  placeholder="ex. Savoir-faire méditerranéen"
                />
              </Field>
              <Field label="Ton de marque" htmlFor="new-brand-voice">
                <Input
                  id="new-brand-voice"
                  value={createForm.brandVoice}
                  onChange={(event) =>
                    setCreateForm((prev) => ({ ...prev, brandVoice: event.target.value }))
                  }
                  placeholder="ex. Sobriété & authenticité"
                />
              </Field>
            </div>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Police des titres" htmlFor="new-font-heading">
                <Input
                  id="new-font-heading"
                  value={createForm.fontHeading}
                  onChange={(event) =>
                    setCreateForm((prev) => ({ ...prev, fontHeading: event.target.value }))
                  }
                />
              </Field>
              <Field label="Police du corps" htmlFor="new-font-body">
                <Input
                  id="new-font-body"
                  value={createForm.fontBody}
                  onChange={(event) =>
                    setCreateForm((prev) => ({ ...prev, fontBody: event.target.value }))
                  }
                />
              </Field>
            </div>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              <ColorInput
                id="new-color-primary"
                label="Primaire"
                value={createForm.primaryColor}
                fallback={DEFAULT_COLORS.primaryColor}
                onChange={(value) => setCreateForm((prev) => ({ ...prev, primaryColor: value }))}
              />
              <ColorInput
                id="new-color-secondary"
                label="Secondaire"
                value={createForm.secondaryColor}
                fallback={DEFAULT_COLORS.secondaryColor}
                onChange={(value) => setCreateForm((prev) => ({ ...prev, secondaryColor: value }))}
              />
              <ColorInput
                id="new-color-accent"
                label="Accent"
                value={createForm.accentColor}
                fallback={DEFAULT_COLORS.accentColor}
                onChange={(value) => setCreateForm((prev) => ({ ...prev, accentColor: value }))}
              />
              <ColorInput
                id="new-color-background"
                label="Fond"
                value={createForm.backgroundColor}
                fallback={DEFAULT_COLORS.backgroundColor}
                onChange={(value) =>
                  setCreateForm((prev) => ({ ...prev, backgroundColor: value }))
                }
              />
            </div>
            <Field label="URL du logo" htmlFor="new-brand-logo">
              <Input
                id="new-brand-logo"
                value={createForm.logoUrl}
                onChange={(event) =>
                  setCreateForm((prev) => ({ ...prev, logoUrl: event.target.value }))
                }
                placeholder="https://…"
              />
            </Field>
            <Field label="Description" htmlFor="new-brand-description">
              <Textarea
                id="new-brand-description"
                value={createForm.description}
                onChange={(event) =>
                  setCreateForm((prev) => ({ ...prev, description: event.target.value }))
                }
                placeholder="Présentation courte de la marque…"
              />
            </Field>
          </div>
          <DialogFooter>
            <Button variant="ghost" onClick={() => setCreateOpen(false)} disabled={creatingBrand}>
              Annuler
            </Button>
            <Button onClick={createBrand} loading={creatingBrand}>
              Créer
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Add Asset Dialog */}
      <Dialog open={assetOpen} onOpenChange={setAssetOpen}>
        <DialogContent
          title="Ajouter une ressource visuelle"
          description="Référencez un fichier visuel rattaché à la marque active."
          className="max-w-lg"
        >
          <div className="space-y-4">
            <FormError message={assetError} />
            <Field label="Nom de la ressource" htmlFor="asset-name" required>
              <Input
                id="asset-name"
                value={assetForm.assetName}
                onChange={(event) =>
                  setAssetForm((prev) => ({ ...prev, assetName: event.target.value }))
                }
                placeholder="ex. Logo principal SVG"
              />
            </Field>
            <Field label="Type de ressource">
              <SelectField
                value={assetForm.assetType}
                onValueChange={(value) =>
                  setAssetForm((prev) => ({ ...prev, assetType: value as AssetType }))
                }
                options={ASSET_TYPE_OPTIONS}
              />
            </Field>
            <Field label="URL du fichier" htmlFor="asset-url" required>
              <Input
                id="asset-url"
                value={assetForm.fileUrl}
                onChange={(event) =>
                  setAssetForm((prev) => ({ ...prev, fileUrl: event.target.value }))
                }
                placeholder="https://…"
              />
            </Field>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Type MIME" htmlFor="asset-mime">
                <Input
                  id="asset-mime"
                  value={assetForm.mimeType}
                  onChange={(event) =>
                    setAssetForm((prev) => ({ ...prev, mimeType: event.target.value }))
                  }
                  placeholder="ex. image/svg+xml"
                />
              </Field>
              <Field label="Taille (octets)" htmlFor="asset-size">
                <Input
                  id="asset-size"
                  type="number"
                  min="0"
                  value={assetForm.fileSize}
                  onChange={(event) =>
                    setAssetForm((prev) => ({ ...prev, fileSize: event.target.value }))
                  }
                  placeholder="ex. 24500"
                />
              </Field>
            </div>
          </div>
          <DialogFooter>
            <Button variant="ghost" onClick={() => setAssetOpen(false)} disabled={savingAsset}>
              Annuler
            </Button>
            <Button onClick={addAsset} loading={savingAsset}>
              Ajouter
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Delete Confirmations */}
      <ConfirmDialog
        open={Boolean(deletingBrand)}
        onOpenChange={(open) => {
          if (!open) setDeletingBrand(null);
        }}
        title="Supprimer cette marque ?"
        description={`La marque « ${deletingBrand?.name ?? ""} » et toutes ses ressources visuelles seront supprimées.`}
        confirmLabel="Supprimer"
        onConfirm={removeBrand}
      />
      <ConfirmDialog
        open={Boolean(deletingAsset)}
        onOpenChange={(open) => {
          if (!open) setDeletingAsset(null);
        }}
        title="Supprimer cette ressource ?"
        description={`La ressource « ${deletingAsset?.assetName ?? ""} » sera définitivement supprimée.`}
        confirmLabel="Supprimer"
        onConfirm={removeAsset}
      />
    </div>
  );
}
