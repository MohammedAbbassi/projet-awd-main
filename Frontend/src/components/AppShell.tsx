'use client';

import React, { useState } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { APP_ENV } from '@/lib/env';
import { useAuth } from '@/lib/auth-context';
import type { UserRole } from '@/types/auth';
import { RoleGuard, MARKETING_ROLES } from './RoleGuard';
import { StatusBadge } from './StatusBadge';

export function AppShell({
  allowedRoles = MARKETING_ROLES,
  children,
}: {
  allowedRoles?: readonly UserRole[];
  children: React.ReactNode;
}) {
  const pathname = usePathname();
  const { session, isAdmin, logout } = useAuth();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const expiresFormatted = session.expiresAt
    ? new Date(session.expiresAt).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })
    : 'Session active';

  const navClass = (href: string) =>
    pathname === href || pathname.startsWith(`${href}/`) ? 'active' : undefined;

  return (
    <RoleGuard allowedRoles={allowedRoles}>
      <div className="shell">
        <aside className={`sidebar ${sidebarOpen ? 'open' : ''}`}>
          <div className="brand">
            <div className="brand-logo">T360</div>
            <div>
              <div className="brand-name">Tijara360</div>
              <div className="brand-tag">Marketing Studio</div>
            </div>
          </div>

          <nav className="nav-list">
            <div className="nav-group-label">Espace Marketing</div>
            <Link href="/dashboard" className={navClass('/dashboard')} onClick={() => setSidebarOpen(false)}>
              Tableau de bord
            </Link>
            <Link href="/campaigns" className={navClass('/campaigns')} onClick={() => setSidebarOpen(false)}>
              Campagnes
            </Link>
            <Link href="/contents" className={navClass('/contents')} onClick={() => setSidebarOpen(false)}>
              Contenus
            </Link>
            <Link
              href="/publications"
              className={navClass('/publications')}
              onClick={() => setSidebarOpen(false)}
            >
              Publications &amp; Calendrier
            </Link>
            <Link
              href="/social-accounts"
              className={navClass('/social-accounts')}
              onClick={() => setSidebarOpen(false)}
            >
              Reseaux sociaux
            </Link>
            <Link
              href="/performance"
              className={navClass('/performance')}
              onClick={() => setSidebarOpen(false)}
            >
              Performances &amp; KPIs
            </Link>

            {isAdmin ? (
              <>
                <div className="nav-group-label">Administration</div>
                <Link
                  href="/admin/observability"
                  className={navClass('/admin/observability')}
                  onClick={() => setSidebarOpen(false)}
                >
                  Observabilite &amp; Actuator
                </Link>
              </>
            ) : null}
          </nav>

          <div className="sidebar-footer">
            <div className="infra-meta">
              <span>Gateway :8080</span>
              <span>MARKETING-SERVICE :8088</span>
            </div>
            <div className="infra-links">
              <a href={APP_ENV.swaggerGatewayUrl} target="_blank" rel="noopener noreferrer">
                Swagger UI
              </a>
              <a href={APP_ENV.eurekaDashboardUrl} target="_blank" rel="noopener noreferrer">
                Eureka :8761
              </a>
            </div>
          </div>
        </aside>

        <div className="main-area">
          <header className="topbar">
            <div className="topbar-left">
              <button
                type="button"
                className="btn btn-secondary btn-sm menu-btn"
                onClick={() => setSidebarOpen((v) => !v)}
              >
                Menu
              </button>
              <span className="gateway-pill">
                API Gateway &bull; {APP_ENV.apiBaseUrl}
              </span>
            </div>

            <div className="topbar-right">
              <span className="mode-pill">
                {session.mode === 'keycloak' ? 'Keycloak OIDC' : 'JWT Bearer Local'}
              </span>
              {session.roles.map((role) => (
                <StatusBadge key={role} value={role} />
              ))}
              <div className="user-chip">
                <strong>{session.email || session.username || 'Utilisateur'}</strong>
                <span className="muted">Exp: {expiresFormatted}</span>
              </div>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => void logout()}
              >
                Deconnexion
              </button>
            </div>
          </header>

          <main className="content">{children}</main>
        </div>
      </div>
    </RoleGuard>
  );
}
