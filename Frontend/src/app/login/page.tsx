'use client';

import React, { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import type { UserRole } from '@/types/auth';
import { useAuth } from '@/lib/auth-context';
import { useToast } from '@/lib/toast-context';

export default function LoginPage() {
  const router = useRouter();
  const toast = useToast();
  const { initialized, isAuthenticated, keycloakSettings, loginWithKeycloak, loginWithLocalHmac, loginWithBearerToken } =
    useAuth();

  const [activeTab, setActiveTab] = useState<'keycloak' | 'dev'>('keycloak');
  const [devMode, setDevMode] = useState<'generate' | 'paste'>('generate');
  const [busy, setBusy] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const [kcDraft, setKcDraft] = useState<{ url?: string; realm?: string; clientId?: string }>({});
  const kcUrl = kcDraft.url ?? keycloakSettings.url;
  const kcRealm = kcDraft.realm ?? keycloakSettings.realm;
  const kcClientId = kcDraft.clientId ?? keycloakSettings.clientId;

  const [email, setEmail] = useState('seller@esprit.tn');
  const [role, setRole] = useState<UserRole>('ROLE_SELLER');
  const [secret, setSecret] = useState('');
  const [rawToken, setRawToken] = useState('');

  const navigateAfterLogin = () => {
    const returnUrl =
      typeof window !== 'undefined'
        ? new URLSearchParams(window.location.search).get('returnUrl') || '/dashboard'
        : '/dashboard';
    router.replace(returnUrl.startsWith('/login') ? '/dashboard' : returnUrl);
  };

  useEffect(() => {
    if (initialized && isAuthenticated) {
      router.replace('/dashboard');
    }
  }, [initialized, isAuthenticated, router]);

  const handleKeycloakSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setErrorMsg(null);
    try {
      await loginWithKeycloak({ url: kcUrl, realm: kcRealm, clientId: kcClientId });
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : 'Impossible de contacter Keycloak. Utilisez le mode Dev JWT local si Keycloak est arrete.'
      );
    } finally {
      setBusy(false);
    }
  };

  const handleLocalHmacSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!email.trim() || secret.length < 32) {
      setErrorMsg('Email valide et secret JWT >= 32 caracteres obligatoires.');
      return;
    }
    setBusy(true);
    setErrorMsg(null);
    try {
      await loginWithLocalHmac(email, [role], secret);
      toast.success('Connexion JWT locale reussie', `Connecte en tant que ${email} (${role})`);
      navigateAfterLogin();
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Echec de generation du jeton JWT');
    } finally {
      setBusy(false);
    }
  };

  const handlePasteSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!rawToken.trim()) {
      setErrorMsg('Veuillez coller un jeton JWT Bearer.');
      return;
    }
    setBusy(true);
    setErrorMsg(null);
    try {
      loginWithBearerToken(rawToken);
      toast.success('Jeton Bearer valide', 'Session Marketing Studio ouverte.');
      navigateAfterLogin();
    } catch (err) {
      setErrorMsg(err instanceof Error ? err.message : 'Jeton JWT invalide');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-grid">
        <section className="login-hero">
          <div className="hero-badge">Next.js App Router &bull; Spring Cloud Gateway + Keycloak</div>
          <h1>Tijara360 Marketing Studio</h1>
          <p>
            Interface Next.js dediee au microservice <strong>MARKETING-SERVICE</strong> (:8088),
            connectee via l&apos;API Gateway (:8080) et enregistree dans Eureka (:8761).
          </p>
          <ul className="hero-points">
            <li>Gestion complete des campagnes, contenus visuels et comptes sociaux</li>
            <li>Calendrier editorial, diffusion immediate et verrouillage concurrentiel</li>
            <li>Suivi des KPIs (reach, likes, commentaires, partages, taux d&apos;engagement)</li>
            <li>Validation OIDC Keycloak (RS256 PKCE) et compatibilite JWT Bearer (Seller / Admin)</li>
          </ul>
        </section>

        <section className="login-card card">
          <div className="tab-bar">
            <button
              type="button"
              className={`tab-btn ${activeTab === 'keycloak' ? 'active' : ''}`}
              onClick={() => {
                setActiveTab('keycloak');
                setErrorMsg(null);
              }}
            >
              Keycloak SSO (OIDC)
            </button>
            <button
              type="button"
              className={`tab-btn ${activeTab === 'dev' ? 'active' : ''}`}
              onClick={() => {
                setActiveTab('dev');
                setErrorMsg(null);
              }}
            >
              Mode Dev / JWT Bearer
            </button>
          </div>

          {errorMsg ? (
            <div className="banner-error" style={{ marginBottom: '1rem' }}>
              {errorMsg}
            </div>
          ) : null}

          {activeTab === 'keycloak' ? (
            <form onSubmit={handleKeycloakSubmit} className="stack-form">
              <div className="banner-info">
                Redirige vers votre serveur Keycloak (Authorization Code + PKCE S256). Activez{' '}
                <code>docker compose --profile keycloak up -d</code> ou saisissez les coordonnees du
                realm du groupe.
              </div>
              <div className="field">
                <label htmlFor="kc-url">URL Keycloak</label>
                <input
                  id="kc-url"
                  type="url"
                  value={kcUrl}
                  onChange={(e) => setKcDraft((prev) => ({ ...prev, url: e.target.value }))}
                  required
                />
              </div>
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="kc-realm">Realm</label>
                  <input
                    id="kc-realm"
                    type="text"
                    value={kcRealm}
                    onChange={(e) => setKcDraft((prev) => ({ ...prev, realm: e.target.value }))}
                    required
                  />
                </div>
                <div className="field">
                  <label htmlFor="kc-client">Client ID (public PKCE)</label>
                  <input
                    id="kc-client"
                    type="text"
                    value={kcClientId}
                    onChange={(e) => setKcDraft((prev) => ({ ...prev, clientId: e.target.value }))}
                    required
                  />
                </div>
              </div>
              <button type="submit" className="btn btn-primary" disabled={busy}>
                {busy ? 'Redirection SSO...' : 'Se connecter avec Keycloak'}
              </button>
            </form>
          ) : (
            <>
              <div className="subtab-bar">
                <button
                  type="button"
                  className={`btn btn-sm ${devMode === 'generate' ? 'btn-primary' : 'btn-secondary'}`}
                  onClick={() => {
                    setDevMode('generate');
                    setErrorMsg(null);
                  }}
                >
                  Signer un JWT HS256 local
                </button>
                <button
                  type="button"
                  className={`btn btn-sm ${devMode === 'paste' ? 'btn-primary' : 'btn-secondary'}`}
                  onClick={() => {
                    setDevMode('paste');
                    setErrorMsg(null);
                  }}
                >
                  Coller un Bearer Token
                </button>
              </div>

              {devMode === 'generate' ? (
                <form onSubmit={handleLocalHmacSubmit} className="stack-form">
                  <div className="presets">
                    <span className="muted">Profils rapides :</span>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => {
                        setEmail('seller@esprit.tn');
                        setRole('ROLE_SELLER');
                      }}
                    >
                      Vendeur 1
                    </button>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => {
                        setEmail('other@esprit.tn');
                        setRole('ROLE_SELLER');
                      }}
                    >
                      Vendeur 2
                    </button>
                    <button
                      type="button"
                      className="btn btn-secondary btn-sm"
                      onClick={() => {
                        setEmail('admin@esprit.tn');
                        setRole('ROLE_ADMIN');
                      }}
                    >
                      Admin
                    </button>
                  </div>

                  <div className="form-grid">
                    <div className="field">
                      <label htmlFor="dev-email">Email / Subject</label>
                      <input
                        id="dev-email"
                        type="email"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        required
                      />
                    </div>
                    <div className="field">
                      <label htmlFor="dev-role">Role RBAC</label>
                      <select
                        id="dev-role"
                        value={role}
                        onChange={(e) => setRole(e.target.value as UserRole)}
                      >
                        <option value="ROLE_SELLER">ROLE_SELLER</option>
                        <option value="ROLE_USER">ROLE_USER</option>
                        <option value="ROLE_ADMIN">ROLE_ADMIN</option>
                      </select>
                    </div>
                  </div>

                  <div className="field">
                    <label htmlFor="dev-secret">
                      JWT_SECRET (identique a marketing-service/.env, min 32 octets)
                    </label>
                    <input
                      id="dev-secret"
                      type="password"
                      value={secret}
                      onChange={(e) => setSecret(e.target.value)}
                      autoComplete="off"
                      placeholder="Collez votre JWT_SECRET local ici (non stocke dans le code)"
                      required
                    />
                  </div>

                  <button type="submit" className="btn btn-primary" disabled={busy}>
                    Ouvrir la session Marketing Studio
                  </button>
                </form>
              ) : (
                <form onSubmit={handlePasteSubmit} className="stack-form">
                  <div className="field">
                    <label htmlFor="paste-jwt">
                      Jeton JWT Bearer (issu de Keycloak, identity-service ou Swagger)
                    </label>
                    <textarea
                      id="paste-jwt"
                      rows={5}
                      value={rawToken}
                      onChange={(e) => setRawToken(e.target.value)}
                      placeholder="eyJhbGciOi..."
                      required
                    />
                  </div>
                  <button type="submit" className="btn btn-primary" disabled={busy}>
                    Valider le jeton et entrer
                  </button>
                </form>
              )}
            </>
          )}
        </section>
      </div>
    </div>
  );
}
