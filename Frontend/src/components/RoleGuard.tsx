'use client';

import React, { useEffect } from 'react';
import { usePathname, useRouter } from 'next/navigation';
import type { UserRole } from '@/types/auth';
import { useAuth } from '@/lib/auth-context';

export const MARKETING_ROLES: readonly UserRole[] = ['ROLE_USER', 'ROLE_SELLER', 'ROLE_ADMIN'];

export function RoleGuard({
  allowedRoles = MARKETING_ROLES,
  children,
}: {
  allowedRoles?: readonly UserRole[];
  children: React.ReactNode;
}) {
  const { initialized, isAuthenticated, hasAnyRole } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  const authorized = isAuthenticated && hasAnyRole(allowedRoles);

  useEffect(() => {
    if (!initialized) return;
    if (!isAuthenticated) {
      const target = pathname && pathname !== '/login' ? `?returnUrl=${encodeURIComponent(pathname)}` : '';
      router.replace(`/login${target}`);
    } else if (!authorized) {
      router.replace('/forbidden');
    }
  }, [authorized, initialized, isAuthenticated, pathname, router]);

  if (!initialized || !authorized) {
    return (
      <div style={{ padding: '3rem', textAlign: 'center', color: 'var(--text-muted)' }}>
        Verification de session et des autorisations...
      </div>
    );
  }

  return <>{children}</>;
}
