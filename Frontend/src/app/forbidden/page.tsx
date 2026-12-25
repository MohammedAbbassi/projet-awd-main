'use client';

import React, { useEffect } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/lib/auth-context';
import { StatusBadge } from '@/components/StatusBadge';

export default function ForbiddenPage() {
  const router = useRouter();
  const { initialized, isAuthenticated, session, logout } = useAuth();

  useEffect(() => {
    if (initialized && !isAuthenticated) {
      router.replace('/login');
    }
  }, [initialized, isAuthenticated, router]);

  return (
    <div className="card" style={{ maxWidth: 560, margin: '2rem auto', textAlign: 'center' }}>
      <h1 className="page-title" style={{ color: 'var(--danger)' }}>
        403 — Acces refuse
      </h1>
      <p className="page-subtitle" style={{ margin: '0.7rem 0 1rem' }}>
        Votre session ne dispose pas des autorisations RBAC requises pour consulter cette ressource.
      </p>
      <div style={{ display: 'flex', justifyContent: 'center', gap: '0.4rem', marginBottom: '1.2rem' }}>
        {session.roles.map((r) => (
          <StatusBadge key={r} value={r} />
        ))}
      </div>
      <div style={{ display: 'flex', justifyContent: 'center', gap: '0.6rem' }}>
        <Link className="btn btn-primary" href="/dashboard">
          Retour au tableau de bord
        </Link>
        <button type="button" className="btn btn-secondary" onClick={() => void logout()}>
          Changer de compte
        </button>
      </div>
    </div>
  );
}
