"use client";

import * as React from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import useSWR from "swr";
import * as DropdownMenu from "@radix-ui/react-dropdown-menu";
import * as Tooltip from "@radix-ui/react-tooltip";
import {
  ArrowUpRight,
  BookOpen,
  CalendarDays,
  ChartLine,
  ChevronsUpDown,
  Command,
  CornerDownLeft,
  House,
  LogOut,
  Megaphone,
  Menu,
  Palette,
  PanelLeftClose,
  PanelLeftOpen,
  Rocket,
  Search,
  Settings,
  ShieldCheck,
  ShoppingBag,
  Sparkles,
  Store,
  Users,
  Warehouse,
} from "lucide-react";
import { API_URL } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { DEMO_TOKEN } from "@/lib/demo-backend";
import {
  hasAnyRole,
  ROLE_ADMIN,
  ROLE_SELLER,
  ROLE_USER,
  workspaceLabel,
} from "@/lib/roles";
import { cn, initials } from "@/lib/utils";
import { Glyph, Logo } from "@/components/brand";
import { Dialog, DialogContent } from "@/components/ui/dialog";
import { IconButton } from "@/components/ui/button";

const SIDEBAR_STORAGE_KEY = "marketlab.sidebar.collapsed";

function SidebarTooltip({
  label,
  hint,
  enabled,
  children,
}: {
  label: string;
  hint?: string;
  enabled: boolean;
  children: React.ReactNode;
}) {
  if (!enabled) return <>{children}</>;
  return (
    <Tooltip.Root>
      <Tooltip.Trigger asChild>{children}</Tooltip.Trigger>
      <Tooltip.Portal>
        <Tooltip.Content
          side="right"
          sideOffset={10}
          className="app-portal z-[90] flex items-center gap-2 rounded-xl border border-white/15 bg-[#0e1513]/95 px-3 py-1.5 text-[12px] font-medium text-white shadow-[0_14px_34px_-12px_rgba(0,0,0,0.85)] backdrop-blur-xl"
        >
          <span>{label}</span>
          {hint ? <span className="text-[11px] font-normal text-white/45">{hint}</span> : null}
        </Tooltip.Content>
      </Tooltip.Portal>
    </Tooltip.Root>
  );
}

interface NavItem {
  href: string;
  label: string;
  icon: React.ComponentType<{ className?: string; strokeWidth?: number }>;
  hint: string;
  exact?: boolean;
  /** Roles allowed to see the entry; omitted = every authenticated role. */
  roles?: string[];
}

interface NavGroup {
  label: string;
  items: NavItem[];
}

const FRONTOFFICE = [ROLE_USER, ROLE_SELLER, ROLE_ADMIN];

export const NAV_GROUPS: NavGroup[] = [
  {
    label: "Pilotage",
    items: [
      { href: "/app", label: "Aujourd'hui", icon: House, hint: "Vue d'ensemble", exact: true },
      { href: "/app/analytics", label: "Analytique", icon: ChartLine, hint: "Ventes, rapports & KPI" },
    ],
  },
  {
    label: "Studio",
    items: [
      { href: "/app/startup", label: "Startup", icon: Rocket, hint: "Projets, idées & plan", roles: [ROLE_USER, ROLE_ADMIN] },
      { href: "/app/brand", label: "Marque", icon: Palette, hint: "Charte & assets", roles: [ROLE_USER, ROLE_ADMIN] },
    ],
  },
  {
    label: "Marketing",
    items: [
      { href: "/app/campaigns", label: "Campagnes", icon: Megaphone, hint: "Acquisition", roles: [ROLE_SELLER, ROLE_ADMIN] },
      { href: "/app/publications", label: "Calendrier", icon: CalendarDays, hint: "Publications", roles: [ROLE_SELLER, ROLE_ADMIN] },
      { href: "/app/accounts", label: "Canaux", icon: Users, hint: "Comptes sociaux", roles: [ROLE_SELLER, ROLE_ADMIN] },
      { href: "/app/copilot", label: "Assistant", icon: Sparkles, hint: "Idées & rédaction", roles: FRONTOFFICE },
    ],
  },
  {
    label: "Commerce",
    items: [
      { href: "/app/orders", label: "Commandes", icon: ShoppingBag, hint: "Ventes & livraisons", roles: [ROLE_SELLER, ROLE_ADMIN] },
      { href: "/app/inventory", label: "Stocks", icon: Warehouse, hint: "Mouvements", roles: [ROLE_SELLER, ROLE_ADMIN] },
      { href: "/app/products", label: "Catalogue", icon: Store, hint: "Boutique & produits", roles: [ROLE_SELLER, ROLE_ADMIN] },
    ],
  },
  {
    label: "Backoffice",
    items: [
      { href: "/app/admin", label: "Utilisateurs & rôles", icon: ShieldCheck, hint: "Administration", roles: [ROLE_ADMIN] },
    ],
  },
  {
    label: "Compte",
    items: [{ href: "/app/settings", label: "Réglages", icon: Settings, hint: "Profil & accès" }],
  },
];

const ALL_ITEMS = NAV_GROUPS.flatMap((group) => group.items);

function visibleGroups(roles: string[] | null | undefined): NavGroup[] {
  return NAV_GROUPS.map((group) => ({
    label: group.label,
    items: group.items.filter((item) => hasAnyRole(roles, item.roles)),
  })).filter((group) => group.items.length > 0);
}

function visibleItems(roles: string[] | null | undefined): NavItem[] {
  return visibleGroups(roles).flatMap((group) => group.items);
}

function isActive(pathname: string, item: NavItem): boolean {
  if (item.exact) return pathname === item.href;
  return pathname === item.href || pathname.startsWith(`${item.href}/`);
}

function Wordmark({ compact = false }: { compact?: boolean }) {
  return <Logo inverted compact={compact} />;
}

function NavList({
  onNavigate,
  collapsed = false,
  groups,
}: {
  onNavigate?: () => void;
  collapsed?: boolean;
  groups: NavGroup[];
}) {
  const pathname = usePathname();
  return (
    <nav className={collapsed ? "space-y-1" : "space-y-4"} aria-label="Navigation principale">
      {groups.map((group, groupIndex) => (
        <div key={group.label}>
          {collapsed ? (
            groupIndex > 0 ? <div aria-hidden className="mx-auto my-2 h-px w-6 bg-white/10" /> : null
          ) : (
            <p className="mb-1.5 px-3 text-[10px] font-medium uppercase tracking-[0.1em] text-white/40">
              {group.label}
            </p>
          )}
          <ul className="space-y-0.5">
            {group.items.map((item) => {
              const active = isActive(pathname, item);
              const Icon = item.icon;
              return (
                <li key={item.href}>
                  <SidebarTooltip label={item.label} hint={item.hint} enabled={collapsed}>
                    <Link
                      href={item.href}
                      onClick={onNavigate}
                      aria-current={active ? "page" : undefined}
                      aria-label={collapsed ? item.label : undefined}
                      className={cn(
                        "group flex items-center rounded-xl transition-all",
                        collapsed
                          ? "mx-auto size-9 justify-center"
                          : "gap-3 px-3 py-1.5 text-[13px] font-medium",
                        active
                          ? "bg-white/[0.11] text-white shadow-[inset_0_1px_0_rgba(255,255,255,0.14)]"
                          : "text-white/60 hover:bg-white/[0.06] hover:text-white",
                      )}
                    >
                      <Icon
                        className={cn("size-4 shrink-0", active ? "text-[#34d399]" : "text-white/50 group-hover:text-white/80")}
                        strokeWidth={1.75}
                      />
                      {!collapsed ? <span className="truncate">{item.label}</span> : null}
                    </Link>
                  </SidebarTooltip>
                </li>
              );
            })}
          </ul>
        </div>
      ))}
    </nav>
  );
}

function GatewayStatus({ collapsed = false }: { collapsed?: boolean }) {
  const { session } = useAuth();
  const isDemo = session?.accessToken === DEMO_TOKEN;
  const { data } = useSWR(
    isDemo ? null : "/api/health",
    (url: string) => fetch(url).then((res) => res.json() as Promise<{ status: string }>),
    { refreshInterval: 30_000, shouldRetryOnError: false },
  );
  const up = isDemo || data?.status === "UP";
  if (collapsed) {
    return (
      <SidebarTooltip
        label={isDemo ? "Mode démo" : "Statut boutique"}
        hint={up ? "Actif" : "Hors ligne"}
        enabled
      >
        <div
          aria-label={`${isDemo ? "Mode démo" : "Statut boutique"} : ${up ? "Actif" : "Hors ligne"}`}
          className="mx-auto flex size-9 items-center justify-center rounded-xl border border-white/10 bg-white/[0.04]"
        >
          <span
            className={cn(
              "size-2 rounded-full",
              up ? "bg-[#34d399] animate-pulse" : "bg-white/35",
            )}
          />
        </div>
      </SidebarTooltip>
    );
  }
  return (
    <div className="flex items-center justify-between rounded-xl border border-white/10 bg-white/[0.04] px-3 py-2.5">
      <span className="text-[11.5px] font-medium text-white/60">
        {isDemo ? "Mode démo" : "Statut boutique"}
      </span>
      <span
        className={cn(
          "flex items-center gap-1.5 text-[11px] font-medium",
          up ? "text-[#34d399]" : "text-white/45",
        )}
      >
        <span
          className={cn(
            "size-1.5 rounded-full",
            up ? "bg-[#34d399]" : "bg-white/35",
            up && "animate-pulse",
          )}
        />
        {up ? "Actif" : "Hors ligne"}
      </span>
    </div>
  );
}

function CommandPalette({
  open,
  onOpenChange,
  items,
}: {
  open: boolean;
  onOpenChange: (v: boolean) => void;
  items: NavItem[];
}) {
  const router = useRouter();
  const [query, setQuery] = React.useState("");
  const [cursor, setCursor] = React.useState(0);
  const inputRef = React.useRef<HTMLInputElement>(null);

  const results = React.useMemo(() => {
    const normalized = query.trim().toLowerCase();
    if (!normalized) return items;
    return items.filter((item) =>
      `${item.label} ${item.hint} ${item.href}`.toLowerCase().includes(normalized),
    );
  }, [query, items]);

  React.useEffect(() => {
    if (open) {
      setQuery("");
      setCursor(0);
      const timer = window.setTimeout(() => inputRef.current?.focus(), 40);
      return () => window.clearTimeout(timer);
    }
  }, [open]);

  React.useEffect(() => {
    setCursor(0);
  }, [query]);

  function go(item: NavItem) {
    onOpenChange(false);
    router.push(item.href);
  }

  function onKeyDown(event: React.KeyboardEvent<HTMLInputElement>) {
    if (event.key === "ArrowDown") {
      event.preventDefault();
      setCursor((value) => Math.min(value + 1, results.length - 1));
    }
    if (event.key === "ArrowUp") {
      event.preventDefault();
      setCursor((value) => Math.max(value - 1, 0));
    }
    if (event.key === "Enter" && results[cursor]) {
      event.preventDefault();
      go(results[cursor]);
    }
  }

  return (
    <Dialog open={open} onOpenChange={onOpenChange}>
      <DialogContent title="Aller à" description="Navigation rapide dans votre espace." className="max-w-lg">
        <div className="mb-4 flex items-center gap-3 rounded-xl border border-white/15 bg-white/[0.06] px-4 py-3">
          <Search className="size-4 text-white/45" strokeWidth={1.7} />
          <input
            ref={inputRef}
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            onKeyDown={onKeyDown}
            placeholder="Campagnes, commandes, stocks..."
            className="w-full bg-transparent text-[14px] text-white outline-none placeholder:text-white/35"
            aria-label="Rechercher une section"
          />
          <kbd className="rounded border border-white/15 bg-white/[0.06] px-1.5 py-0.5 text-[10.5px] font-medium text-white/55">
            esc
          </kbd>
        </div>
        <div className="max-h-[46vh] overflow-y-auto">
          {results.length === 0 ? (
            <p className="px-1 py-8 text-center text-[13px] text-white/50">Aucun résultat.</p>
          ) : (
            <ul className="space-y-1">
              {results.map((item, index) => {
                const Icon = item.icon;
                return (
                  <li key={item.href}>
                    <button
                      type="button"
                      onMouseEnter={() => setCursor(index)}
                      onClick={() => go(item)}
                      className={cn(
                        "flex w-full items-center gap-3 rounded-xl px-3.5 py-2.5 text-left text-[13.5px] transition-colors",
                        index === cursor
                          ? "bg-white text-[#060908] font-medium"
                          : "text-white/80 hover:bg-white/[0.07]",
                      )}
                    >
                      <Icon className="size-4 shrink-0" strokeWidth={1.7} />
                      <span>{item.label}</span>
                      <span
                        className={cn(
                          "ml-auto text-[11.5px]",
                          index === cursor ? "text-[#060908]/60" : "text-white/40",
                        )}
                      >
                        {item.hint}
                      </span>
                      {index === cursor ? (
                        <CornerDownLeft className="size-3.5 opacity-60" strokeWidth={1.7} />
                      ) : null}
                    </button>
                  </li>
                );
              })}
            </ul>
          )}
        </div>
      </DialogContent>
    </Dialog>
  );
}

function UserMenu({ collapsed = false }: { collapsed?: boolean }) {
  const { profile, session, logout } = useAuth();
  const name = profile ? `${profile.firstName ?? ""} ${profile.lastName ?? ""}`.trim() : "";
  const email = profile?.email ?? session?.email ?? "";
  const roles = profile?.roles ?? session?.roles ?? [];

  return (
    <DropdownMenu.Root>
      <DropdownMenu.Trigger asChild>
        <button
          type="button"
          title={collapsed ? (name || email) : undefined}
          className={cn(
            "flex items-center rounded-xl border border-transparent transition-colors hover:border-white/12 hover:bg-white/[0.06]",
            collapsed
              ? "mx-auto size-10 justify-center p-0"
              : "w-full gap-2.5 px-2 py-1.5 text-left",
          )}
          aria-label="Menu du compte"
        >
          <span className="flex size-8 shrink-0 items-center justify-center rounded-full bg-[#008060] text-[11px] font-semibold text-white">
            {initials(name || email)}
          </span>
          {!collapsed ? (
            <>
              <span className="hidden min-w-0 flex-1 text-left sm:block">
                <span className="block max-w-[140px] truncate text-[12.5px] font-medium leading-tight text-white">
                  {name || email.split("@")[0]}
                </span>
                <span className="block truncate text-[10.5px] text-white/45">
                  {workspaceLabel(roles)} · {roles[0]?.replace("ROLE_", "") ?? "Membre"}
                </span>
              </span>
              <ChevronsUpDown className="hidden size-3.5 shrink-0 text-white/40 sm:block" strokeWidth={1.6} />
            </>
          ) : null}
        </button>
      </DropdownMenu.Trigger>
      <DropdownMenu.Portal>
        <DropdownMenu.Content
          side={collapsed ? "right" : undefined}
          align="end"
          sideOffset={8}
          className="app-portal z-[80] w-64 rounded-2xl border border-white/15 bg-[#0e1513]/95 p-1.5 text-white shadow-[0_24px_60px_-24px_rgba(0,0,0,0.8)] backdrop-blur-2xl"
        >
          <div className="border-b border-white/10 px-3 py-3">
            <p className="truncate text-[13.5px] font-semibold text-white">
              {name || email.split("@")[0]}
            </p>
            <p className="truncate text-[11.5px] text-white/50">{email}</p>
          </div>
          <DropdownMenu.Item asChild>
            <Link
              href="/app/settings"
              className="mt-1 flex cursor-pointer items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] text-white/85 outline-none data-[highlighted]:bg-white/[0.08] data-[highlighted]:text-white"
            >
              <Settings className="size-4 text-white/55" strokeWidth={1.6} />
              Profil &amp; réglages
            </Link>
          </DropdownMenu.Item>
          <DropdownMenu.Item asChild>
            <a
              href={`${API_URL}/swagger-ui.html`}
              target="_blank"
              rel="noreferrer"
              className="flex cursor-pointer items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] text-white/85 outline-none data-[highlighted]:bg-white/[0.08] data-[highlighted]:text-white"
            >
              <BookOpen className="size-4 text-white/55" strokeWidth={1.6} />
              Swagger / OpenAPI
            </a>
          </DropdownMenu.Item>
          <DropdownMenu.Item asChild>
            <Link
              href="/"
              className="flex cursor-pointer items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] text-white/85 outline-none data-[highlighted]:bg-white/[0.08] data-[highlighted]:text-white"
            >
              <ArrowUpRight className="size-4 text-white/55" strokeWidth={1.6} />
              Voir le site
            </Link>
          </DropdownMenu.Item>
          <DropdownMenu.Separator className="my-1 h-px bg-white/10" />
          <DropdownMenu.Item
            onSelect={logout}
            className="flex cursor-pointer items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] text-red-300 outline-none data-[highlighted]:bg-red-500/15 data-[highlighted]:text-red-200"
          >
            <LogOut className="size-4" strokeWidth={1.6} />
            Se déconnecter
          </DropdownMenu.Item>
        </DropdownMenu.Content>
      </DropdownMenu.Portal>
    </DropdownMenu.Root>
  );
}

function Breadcrumb({ items }: { items: NavItem[] }) {
  const pathname = usePathname();
  const current =
    items.filter((item) => isActive(pathname, item)).sort(
      (a, b) => b.href.length - a.href.length,
    )[0] ?? items[0] ?? ALL_ITEMS[0];
  return (
    <div className="flex items-center gap-2 text-[13px]">
      <span className="hidden text-white/45 sm:inline">MarketLab</span>
      <span className="hidden text-white/25 sm:inline">/</span>
      <span className="font-medium text-white">{current.label}</span>
    </div>
  );
}

export function AppShell({ children }: { children: React.ReactNode }) {
  const { session, profile } = useAuth();
  const roles = profile?.roles ?? session?.roles ?? [];
  const groups = React.useMemo(() => visibleGroups(roles), [roles]);
  const items = React.useMemo(() => visibleItems(roles), [roles]);
  const [paletteOpen, setPaletteOpen] = React.useState(false);
  const [mobileOpen, setMobileOpen] = React.useState(false);
  const [collapsed, setCollapsed] = React.useState(false);

  React.useEffect(() => {
    try {
      if (window.localStorage.getItem(SIDEBAR_STORAGE_KEY) === "1") {
        setCollapsed(true);
      }
    } catch {
      // Ignore storage access errors.
    }
  }, []);

  const toggleSidebar = React.useCallback(() => {
    setCollapsed((prev) => {
      const next = !prev;
      try {
        window.localStorage.setItem(SIDEBAR_STORAGE_KEY, next ? "1" : "0");
      } catch {
        // Ignore storage access errors.
      }
      return next;
    });
  }, []);

  React.useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        setPaletteOpen((value) => !value);
        return;
      }
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "b") {
        const target = event.target as HTMLElement | null;
        if (
          target instanceof HTMLInputElement ||
          target instanceof HTMLTextAreaElement ||
          target?.isContentEditable
        ) {
          return;
        }
        event.preventDefault();
        toggleSidebar();
      }
    }
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, [toggleSidebar]);

  return (
    <Tooltip.Provider delayDuration={150} skipDelayDuration={100}>
      <div className="app-theme relative min-h-dvh overflow-x-clip bg-[#060908] text-white">
        {/* Subtle ambient emerald washes behind frosted glass panels */}
        <div
          aria-hidden
          className="pointer-events-none fixed left-[18%] top-0 size-[560px] rounded-full bg-[radial-gradient(circle,rgba(0,128,96,0.16),transparent_68%)] blur-3xl"
        />
        <div
          aria-hidden
          className="pointer-events-none fixed bottom-0 right-[8%] size-[480px] rounded-full bg-[radial-gradient(circle,rgba(52,211,153,0.1),transparent_70%)] blur-3xl"
        />

        <aside
          className={cn(
            "fixed inset-y-0 left-0 z-40 hidden flex-col border-r border-white/10 bg-[#0a100e]/85 py-5 backdrop-blur-xl transition-[width,padding] duration-200 ease-out lg:flex",
            collapsed ? "w-[76px] px-3" : "w-[264px] px-4",
          )}
        >
          <SidebarTooltip label="MarketLab" enabled={collapsed}>
            {collapsed ? (
              <Link
                href="/app"
                aria-label="MarketLab"
                className="mx-auto mb-5 flex size-9 items-center justify-center rounded-xl"
              >
                <Glyph inverted className="size-8 rounded-lg" />
              </Link>
            ) : (
              <Link href="/app" className="flex items-center px-2 pb-5">
                <Wordmark />
              </Link>
            )}
          </SidebarTooltip>

          <SidebarTooltip label="Rechercher" hint="⌘K" enabled={collapsed}>
            {collapsed ? (
              <button
                type="button"
                onClick={() => setPaletteOpen(true)}
                aria-label="Rechercher"
                className="mx-auto mb-4 flex size-9 items-center justify-center rounded-xl border border-white/12 bg-white/[0.04] text-white/55 transition-colors hover:border-white/25 hover:bg-white/[0.08] hover:text-white"
              >
                <Search className="size-4" strokeWidth={1.7} />
              </button>
            ) : (
              <button
                type="button"
                onClick={() => setPaletteOpen(true)}
                className="mb-6 flex items-center gap-2 rounded-xl border border-white/12 bg-white/[0.04] px-3 py-2 text-left text-[12.5px] text-white/50 transition-colors hover:border-white/25 hover:bg-white/[0.07] hover:text-white"
              >
                <Search className="size-3.5" strokeWidth={1.7} />
                <span className="flex-1">Rechercher...</span>
                <span className="flex items-center gap-0.5 rounded border border-white/12 bg-white/[0.04] px-1.5 py-0.5 text-[10.5px] font-medium text-white/55">
                  <Command className="size-2.5" strokeWidth={2} />K
                </span>
              </button>
            )}
          </SidebarTooltip>

          <div className="no-scrollbar flex-1 overflow-y-auto pb-4">
            <NavList collapsed={collapsed} groups={groups} />
          </div>

          <div className="space-y-3 pt-3">
            <GatewayStatus collapsed={collapsed} />
            <div className="border-t border-white/10 pt-3">
              <UserMenu collapsed={collapsed} />
            </div>
          </div>
        </aside>

        <div
          className={cn(
            "relative transition-[padding] duration-200 ease-out",
            collapsed ? "lg:pl-[76px]" : "lg:pl-[264px]",
          )}
        >
          <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-4 border-b border-white/10 bg-[#060908]/75 px-4 backdrop-blur-xl sm:px-6 lg:px-10">
            <div className="flex items-center gap-3">
              <IconButton
                label="Ouvrir la navigation"
                className="lg:hidden"
                onClick={() => setMobileOpen(true)}
              >
                <Menu className="size-4" strokeWidth={1.6} />
              </IconButton>
              <button
                type="button"
                onClick={toggleSidebar}
                aria-label={collapsed ? "Déplier le menu latéral" : "Réduire le menu latéral"}
                aria-expanded={!collapsed}
                title={collapsed ? "Déplier le menu (Ctrl+B)" : "Réduire le menu (Ctrl+B)"}
                className="hidden size-8 items-center justify-center rounded-lg border border-white/10 bg-white/[0.04] text-white/65 transition-colors hover:border-white/25 hover:bg-white/[0.08] hover:text-white lg:inline-flex"
              >
                {collapsed ? (
                  <PanelLeftOpen className="size-4" strokeWidth={1.7} />
                ) : (
                  <PanelLeftClose className="size-4" strokeWidth={1.7} />
                )}
              </button>
              <span aria-hidden className="hidden h-4 w-px bg-white/10 lg:block" />
              <Breadcrumb items={items} />
            </div>
            <div className="flex items-center gap-2 sm:gap-3">
              <button
                type="button"
                onClick={() => setPaletteOpen(true)}
                className="flex size-9 items-center justify-center rounded-full border border-white/12 bg-white/[0.05] text-white/70 transition-colors hover:text-white lg:hidden"
                aria-label="Rechercher"
              >
                <Search className="size-4" strokeWidth={1.6} />
              </button>
              {hasAnyRole(roles, [ROLE_SELLER, ROLE_ADMIN]) ? (
                <Link
                  href="/app/campaigns"
                  className="hidden h-9 items-center gap-2 rounded-full bg-white px-4 text-[12.5px] font-semibold text-[#060908] transition-colors hover:bg-[#e8f5f0] sm:flex"
                >
                  <Megaphone className="size-3.5" strokeWidth={1.9} />
                  Nouvelle campagne
                </Link>
              ) : null}
              <div className="w-auto">
                <UserMenu />
              </div>
            </div>
          </header>

          <main className="relative mx-auto w-full max-w-[1440px] px-4 pb-24 pt-7 sm:px-6 lg:px-10 lg:pt-9">
            {children}
          </main>
        </div>

        <Dialog open={mobileOpen} onOpenChange={setMobileOpen}>
          <DialogContent variant="right" title="MarketLab" description="Espace marchand.">
            <div className="space-y-6">
              <NavList onNavigate={() => setMobileOpen(false)} groups={groups} />
              <GatewayStatus />
              <div className="border-t border-white/10 pt-4">
                <UserMenu />
              </div>
            </div>
          </DialogContent>
        </Dialog>

        <CommandPalette open={paletteOpen} onOpenChange={setPaletteOpen} items={items} />
      </div>
    </Tooltip.Provider>
  );
}

export { Wordmark };
