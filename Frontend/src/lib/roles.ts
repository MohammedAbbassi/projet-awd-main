export const ROLE_ADMIN = "ROLE_ADMIN";
export const ROLE_SELLER = "ROLE_SELLER";
export const ROLE_USER = "ROLE_USER";

export type Workspace = "backoffice" | "frontoffice";

export function hasRole(roles: string[] | null | undefined, role: string): boolean {
  return (roles ?? []).includes(role);
}

export function hasAnyRole(roles: string[] | null | undefined, allowed?: string[]): boolean {
  if (!allowed || allowed.length === 0) return true;
  return (roles ?? []).some((role) => allowed.includes(role));
}

export function isAdmin(roles: string[] | null | undefined): boolean {
  return hasRole(roles, ROLE_ADMIN);
}

/** Admin = backoffice (supervision); beginner & seller = frontoffice (business workspace). */
export function workspaceOf(roles: string[] | null | undefined): Workspace {
  return isAdmin(roles) ? "backoffice" : "frontoffice";
}

export function workspaceLabel(roles: string[] | null | undefined): string {
  return workspaceOf(roles) === "backoffice" ? "Backoffice" : "Frontoffice";
}

export function audienceLabel(roles: string[] | null | undefined): string {
  if (isAdmin(roles)) return "Administrateur";
  if (hasRole(roles, ROLE_SELLER)) return "Vendeur";
  if (hasRole(roles, ROLE_USER)) return "Débutant";
  return "Membre";
}

interface RouteRule {
  prefix: string;
  roles: string[];
}

/**
 * Role matrix mirrored from the sidebar. The most specific (longest) prefix wins.
 * `/app/analytics` and `/app/settings` stay open to every authenticated role.
 */
export const ROUTE_RULES: RouteRule[] = [
  { prefix: "/app/admin", roles: [ROLE_ADMIN] },
  { prefix: "/app/startup", roles: [ROLE_USER, ROLE_ADMIN] },
  { prefix: "/app/brand", roles: [ROLE_USER, ROLE_ADMIN] },
  { prefix: "/app/campaigns", roles: [ROLE_SELLER, ROLE_ADMIN] },
  { prefix: "/app/publications", roles: [ROLE_SELLER, ROLE_ADMIN] },
  { prefix: "/app/accounts", roles: [ROLE_SELLER, ROLE_ADMIN] },
  { prefix: "/app/copilot", roles: [ROLE_USER, ROLE_SELLER, ROLE_ADMIN] },
  { prefix: "/app/orders", roles: [ROLE_SELLER, ROLE_ADMIN] },
  { prefix: "/app/inventory", roles: [ROLE_SELLER, ROLE_ADMIN] },
  { prefix: "/app/products", roles: [ROLE_SELLER, ROLE_ADMIN] },
];

export function canAccessPath(roles: string[] | null | undefined, pathname: string): boolean {
  const rule = ROUTE_RULES.filter(
    (item) => pathname === item.prefix || pathname.startsWith(`${item.prefix}/`),
  ).sort((a, b) => b.prefix.length - a.prefix.length)[0];
  return hasAnyRole(roles, rule?.roles);
}
