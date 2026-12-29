"use client";

import * as React from "react";
import {
  ArrowUpRight, Check, CheckCircle2, CircleHelp, ClipboardList, Edit3,
  ExternalLink, Flag, LayoutDashboard, Lightbulb, LogOut, Plus, Rocket,
  Target, Trash2, Wallet, X
} from "lucide-react";

const API_BASE = process.env.NEXT_PUBLIC_API_BASE_URL || "http://localhost:5000";
const KEYCLOAK_URL = process.env.NEXT_PUBLIC_KEYCLOAK_URL || "http://localhost:8180";
const KEYCLOAK_REALM = process.env.NEXT_PUBLIC_KEYCLOAK_REALM || "startup-builder";
const KEYCLOAK_CLIENT_ID = process.env.NEXT_PUBLIC_KEYCLOAK_CLIENT_ID || "startup-builder-web";
const TOKEN_KEY = "startup-builder.jwt";
const ID_TOKEN_KEY = "startup-builder.id_token";
const PKCE_VERIFIER_KEY = "startup-builder.pkce_verifier";

function keycloakEndpoint(path: string) {
  return KEYCLOAK_URL.replace(/\/$/, "") + "/realms/" + encodeURIComponent(KEYCLOAK_REALM) + "/protocol/openid-connect/" + path;
}

function base64UrlEncode(bytes: Uint8Array) {
  let binary = "";
  bytes.forEach((b) => { binary += String.fromCharCode(b); });
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

async function createPkcePair() {
  const random = new Uint8Array(32);
  window.crypto.getRandomValues(random);
  const verifier = base64UrlEncode(random);
  const digest = await window.crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier));
  return { verifier, challenge: base64UrlEncode(new Uint8Array(digest)) };
}

function decodeJwtName(jwt: string): string {
  try {
    const payload = jwt.split(".")[1];
    if (!payload) return "Entrepreneur";
    const json = JSON.parse(atob(payload.replace(/-/g, "+").replace(/_/g, "/")));
    return json.preferred_username || json.name || json.email || json.sub || "Entrepreneur";
  } catch {
    return "Entrepreneur";
  }
}

type ProjectStatus = "PLANNING" | "ACTIVE" | "PAUSED" | "COMPLETED";
type ProgressStatus = "TODO" | "IN_PROGRESS" | "COMPLETED";
type Project = {
  id: number; ownerId: number; name: string; description?: string | null;
  category?: string | null; status: ProjectStatus; createdAt?: string;
};
type Idea = {
  id: number; title: string; description?: string | null; targetMarket?: string | null;
  problemSolved?: string | null; projectId: number;
};
type Plan = {
  id: number; objectives: string; targetAudience?: string | null; revenueModel?: string | null;
  estimatedBudget?: number | null; projectId: number;
};
type Goal = {
  id: number; title: string; description?: string | null; deadline?: string | null;
  status: ProgressStatus; projectId: number;
};
type Task = {
  id: number; title: string; description?: string | null; dueDate?: string | null;
  status: ProgressStatus; goalId: number;
};
type EntityKind = "project" | "idea" | "plan" | "goal" | "task";
type Editor = { kind: EntityKind; id?: number };
type Values = Record<string, string>;
type Field = { name: string; label: string; type?: string; options?: string[]; required?: boolean; wide?: boolean };

const FIELDS: Record<EntityKind, Field[]> = {
  project: [
    { name: "name", label: "Nom du projet", required: true },
    { name: "ownerId", label: "ID propriétaire", type: "number", required: true },
    { name: "category", label: "Secteur / catégorie" },
    { name: "status", label: "Statut", type: "select", options: ["PLANNING", "ACTIVE", "PAUSED", "COMPLETED"] },
    { name: "description", label: "Description", type: "textarea", wide: true }
  ],
  idea: [
    { name: "title", label: "Titre de l'idée", required: true },
    { name: "targetMarket", label: "Marché cible" },
    { name: "problemSolved", label: "Problème résolu", type: "textarea", wide: true },
    { name: "description", label: "Description", type: "textarea", wide: true }
  ],
  plan: [
    { name: "objectives", label: "Objectifs stratégiques", type: "textarea", required: true, wide: true },
    { name: "targetAudience", label: "Public cible", type: "textarea", wide: true },
    { name: "revenueModel", label: "Modèle de revenus", type: "textarea", wide: true },
    { name: "estimatedBudget", label: "Budget estimé (TND)", type: "number" }
  ],
  goal: [
    { name: "title", label: "Titre de l'objectif", required: true },
    { name: "deadline", label: "Date limite", type: "date" },
    { name: "status", label: "Statut", type: "select", options: ["TODO", "IN_PROGRESS", "COMPLETED"] },
    { name: "description", label: "Description", type: "textarea", wide: true }
  ],
  task: [
    { name: "title", label: "Titre de la tâche", required: true },
    { name: "dueDate", label: "Échéance", type: "date" },
    { name: "status", label: "Statut", type: "select", options: ["TODO", "IN_PROGRESS", "COMPLETED"] },
    { name: "description", label: "Description", type: "textarea", wide: true }
  ]
};

const LABELS: Record<string, string> = {
  PLANNING: "Planification", ACTIVE: "Actif", PAUSED: "En pause", COMPLETED: "Terminé",
  TODO: "À faire", IN_PROGRESS: "En cours"
};

function statusLabel(value: string) { return LABELS[value] || value; }
function initials(value: string) {
  return value.trim().split(/\s+/).slice(0, 2).map((part) => part[0] || "").join("").toUpperCase() || "SB";
}
function money(value?: number | null) {
  if (value === null || value === undefined) return "—";
  return new Intl.NumberFormat("fr-TN", { style: "currency", currency: "TND", maximumFractionDigits: 0 }).format(value);
}
function dateLabel(value?: string | null) {
  if (!value) return "Sans échéance";
  const date = new Date(value + (value.length === 10 ? "T00:00:00" : ""));
  return Number.isNaN(date.getTime()) ? value : new Intl.DateTimeFormat("fr-TN", { day: "2-digit", month: "short", year: "numeric" }).format(date);
}
function defaultValues(kind: EntityKind, item?: Record<string, unknown>): Values {
  const result: Values = {};
  for (const field of FIELDS[kind]) {
    const value = item?.[field.name];
    result[field.name] = value === null || value === undefined
      ? (kind === "project" && field.name === "ownerId" ? "1"
        : field.name === "status" ? (kind === "project" ? "PLANNING" : "TODO") : "")
      : String(value);
  }
  return result;
}

class HttpError extends Error {
  status: number;
  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

async function request<T>(token: string, path: string, options: { method?: string; body?: unknown } = {}): Promise<T> {
  let response: Response;
  try {
    response = await fetch(API_BASE + path, {
      method: options.method || "GET",
      headers: {
        Accept: "application/json",
        ...(options.body === undefined ? {} : { "Content-Type": "application/json" }),
        ...(token ? { Authorization: "Bearer " + token } : {})
      },
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      cache: "no-store"
    });
  } catch {
    throw new Error("Impossible de joindre le Gateway (" + API_BASE + "). Vérifiez que la plateforme est démarrée.");
  }
  if (response.status === 204) return undefined as T;
  const raw = await response.text();
  let payload: unknown = null;
  if (raw) {
    try { payload = JSON.parse(raw); } catch { payload = raw; }
  }
  if (!response.ok) {
    const data = payload && typeof payload === "object" ? payload as Record<string, unknown> : {};
    const message = [data.detail, data.message, data.error, data.title].find((value) => typeof value === "string" && value.trim()) as string | undefined;
    if (response.status === 401) throw new HttpError("Session refusée ou expirée. Reconnectez-vous avec un jeton JWT valide.", 401);
    if (response.status === 403) throw new HttpError("Accès refusé par le Gateway ou le service.", 403);
    throw new HttpError(message || ("Erreur HTTP " + response.status), response.status);
  }
  return payload as T;
}

const inflightCodeExchanges = new Map<string, Promise<{ access_token: string; id_token?: string }>>();

function exchangeCodeOnce(code: string, verifier: string, redirectUri: string) {
  const existing = inflightCodeExchanges.get(code);
  if (existing) return existing;
  const promise = (async () => {
    const body = new URLSearchParams({
      grant_type: "authorization_code",
      client_id: KEYCLOAK_CLIENT_ID,
      code,
      redirect_uri: redirectUri,
      code_verifier: verifier
    });
    const res = await fetch(keycloakEndpoint("token"), {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: body.toString()
    });
    const data = await res.json().catch(() => ({}));
    window.sessionStorage.removeItem(PKCE_VERIFIER_KEY);
    window.history.replaceState({}, document.title, window.location.pathname);
    if (!res.ok || !data.access_token) {
      throw new Error(data.error_description || data.error || "Échec de l'échange du code Keycloak.");
    }
    return data as { access_token: string; id_token?: string };
  })();
  inflightCodeExchanges.set(code, promise);
  return promise;
}

async function loadProjectData(token: string, projectId: number) {
  const [ideas, plan, goals] = await Promise.all([
    request<Idea[]>(token, "/api/projects/" + projectId + "/ideas"),
    request<Plan>(token, "/api/projects/" + projectId + "/plan").catch((error) => {
      if (error instanceof HttpError && error.status === 404) return null;
      throw error;
    }),
    request<Goal[]>(token, "/api/projects/" + projectId + "/goals")
  ]);
  return { ideas, plan, goals };
}

export default function StartupBuilderPage() {
  const [token, setToken] = React.useState("");
  const [userLabel, setUserLabel] = React.useState("Entrepreneur");
  const [showManualToken, setShowManualToken] = React.useState(false);
  const [authenticated, setAuthenticated] = React.useState(false);
  const [tokenReady, setTokenReady] = React.useState(false);
  const [projects, setProjects] = React.useState<Project[]>([]);
  const [projectId, setProjectId] = React.useState<number | null>(null);
  const [ideas, setIdeas] = React.useState<Idea[]>([]);
  const [plan, setPlan] = React.useState<Plan | null>(null);
  const [goals, setGoals] = React.useState<Goal[]>([]);
  const [goalId, setGoalId] = React.useState<number | null>(null);
  const [tasks, setTasks] = React.useState<Task[]>([]);
  const [tab, setTab] = React.useState("overview");
  const [loading, setLoading] = React.useState(false);
  const [error, setError] = React.useState("");
  const [notice, setNotice] = React.useState("");
  const [editor, setEditor] = React.useState<Editor | null>(null);
  const [values, setValues] = React.useState<Values>({});
  const [saving, setSaving] = React.useState(false);

  React.useEffect(() => {
    let cancelled = false;
    async function initAuth() {
      const params = new URLSearchParams(window.location.search);
      const code = params.get("code");
      const verifier = window.sessionStorage.getItem(PKCE_VERIFIER_KEY);
      if (code && verifier) {
        try {
          const data = await exchangeCodeOnce(code, verifier, window.location.origin + window.location.pathname);
          window.localStorage.setItem(TOKEN_KEY, data.access_token);
          if (data.id_token) window.localStorage.setItem(ID_TOKEN_KEY, data.id_token);
          if (cancelled) return;
          setToken(data.access_token);
          setUserLabel(decodeJwtName(data.access_token));
          setAuthenticated(true);
          setNotice("Connecté via Keycloak.");
          setTokenReady(true);
          return;
        } catch (cause) {
          if (!cancelled) {
            setError(cause instanceof Error ? cause.message : "Connexion Keycloak impossible.");
          }
        }
      }
      const saved = window.localStorage.getItem(TOKEN_KEY);
      if (saved && !cancelled) {
        setToken(saved);
        setUserLabel(decodeJwtName(saved));
        setAuthenticated(true);
      }
      if (!cancelled) setTokenReady(true);
    }
    void initAuth();
    return () => { cancelled = true; };
  }, []);

  React.useEffect(() => {
    if (!authenticated || !token) return;
    let cancelled = false;
    request<Project[]>(token, "/api/projects")
      .then((rows) => {
        if (cancelled) return;
        setProjects(rows);
        setProjectId((current) => current && rows.some((item) => item.id === current) ? current : (rows[0]?.id ?? null));
      })
      .catch((cause: unknown) => {
        if (cancelled) return;
        setError(cause instanceof Error ? cause.message : "Chargement impossible.");
        if (cause instanceof Error && cause.message.toLowerCase().includes("session")) {
          window.localStorage.removeItem(TOKEN_KEY);
          setAuthenticated(false);
        }
      })
      .finally(() => { if (!cancelled) setLoading(false); });
    return () => { cancelled = true; };
  }, [authenticated, token]);

  React.useEffect(() => {
    if (!authenticated || !token || !projectId) {
      setIdeas([]);
      setPlan(null);
      setGoals([]);
      setGoalId(null);
      setTasks([]);
      return;
    }
    let cancelled = false;
    loadProjectData(token, projectId)
      .then((data) => {
        if (cancelled) return;
        setIdeas(data.ideas);
        setPlan(data.plan);
        setGoals(data.goals);
        setGoalId((current) => current && data.goals.some((goal) => goal.id === current) ? current : (data.goals[0]?.id ?? null));
        setError("");
      })
      .catch((cause: unknown) => {
        if (!cancelled) setError(cause instanceof Error ? cause.message : "Chargement impossible.");
      });
    return () => { cancelled = true; };
  }, [authenticated, token, projectId]);

  const selectedProject = projects.find((project) => project.id === projectId) ?? null;
  const selectedGoal = goals.find((goal) => goal.id === goalId) ?? goals[0] ?? null;

  const selectedGoalId = selectedGoal?.id ?? null;

  React.useEffect(() => {
    if (!authenticated || !token || !selectedGoalId) {
      setTasks([]);
      return;
    }
    let cancelled = false;
    request<Task[]>(token, "/api/goals/" + selectedGoalId + "/tasks")
      .then((rows) => { if (!cancelled) setTasks(rows); })
      .catch((cause: unknown) => { if (!cancelled) setError(cause instanceof Error ? cause.message : "Tâches indisponibles."); });
    return () => { cancelled = true; };
  }, [authenticated, token, selectedGoalId]);

  async function startKeycloakAuth(mode: "auth" | "registrations") {
    setLoading(true);
    setError("");
    try {
      const { verifier, challenge } = await createPkcePair();
      window.sessionStorage.setItem(PKCE_VERIFIER_KEY, verifier);
      const redirectUri = window.location.origin + window.location.pathname;
      const params = new URLSearchParams({
        client_id: KEYCLOAK_CLIENT_ID,
        response_type: "code",
        scope: "openid profile email",
        redirect_uri: redirectUri,
        code_challenge: challenge,
        code_challenge_method: "S256"
      });
      window.location.href = keycloakEndpoint(mode) + "?" + params.toString();
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Redirection Keycloak impossible.");
      setLoading(false);
    }
  }

  async function connect() {
    const candidate = token.trim();
    if (!candidate) { setError("Collez votre jeton JWT pour connecter l'application."); return; }
    setLoading(true);
    setError("");
    try {
      await request<Project[]>(candidate, "/api/projects");
      window.localStorage.setItem(TOKEN_KEY, candidate);
      setToken(candidate);
      setUserLabel(decodeJwtName(candidate));
      setAuthenticated(true);
      setNotice("Connexion réussie au Startup Builder.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Connexion impossible.");
    } finally {
      setLoading(false);
    }
  }

  function disconnect() {
    const idToken = window.localStorage.getItem(ID_TOKEN_KEY);
    window.localStorage.removeItem(TOKEN_KEY);
    window.localStorage.removeItem(ID_TOKEN_KEY);
    window.sessionStorage.removeItem(PKCE_VERIFIER_KEY);
    setAuthenticated(false);
    setProjects([]);
    setProjectId(null);
    setToken("");
    setUserLabel("Entrepreneur");
    if (idToken) {
      const params = new URLSearchParams({
        id_token_hint: idToken,
        post_logout_redirect_uri: window.location.origin + window.location.pathname
      });
      window.location.href = keycloakEndpoint("logout") + "?" + params.toString();
      return;
    }
    setNotice("Déconnexion effectuée.");
  }

  function openEditor(kind: EntityKind, item?: Record<string, unknown> & { id?: number }) {
    setEditor({ kind, id: item?.id });
    setValues(defaultValues(kind, item));
    setError("");
  }

  async function refreshProjects(preferredId?: number) {
    const rows = await request<Project[]>(token, "/api/projects");
    setProjects(rows);
    setProjectId(preferredId ?? (rows.some((row) => row.id === projectId) ? projectId : (rows[0]?.id ?? null)));
  }

  async function refreshProjectData(id = projectId) {
    if (!id) return;
    const data = await loadProjectData(token, id);
    setIdeas(data.ideas);
    setPlan(data.plan);
    setGoals(data.goals);
    setGoalId((current) => current && data.goals.some((goal) => goal.id === current) ? current : (data.goals[0]?.id ?? null));
  }

  async function saveEditor(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!editor) return;
    setSaving(true);
    setError("");
    try {
      const kind = editor.kind;
      const id = editor.id;
      let path = "";
      let method = id ? "PUT" : "POST";
      let body: Record<string, unknown> = {};
      if (kind === "project") {
        path = id ? "/api/projects/" + id : "/api/projects";
        body = {
          ownerId: Number(values.ownerId || 1), name: values.name.trim(),
          description: values.description.trim() || null, category: values.category.trim() || null,
          status: values.status || "PLANNING"
        };
      } else if (kind === "idea") {
        path = id ? "/api/ideas/" + id : "/api/projects/" + projectId + "/ideas";
        body = { title: values.title.trim(), targetMarket: values.targetMarket.trim() || null,
          problemSolved: values.problemSolved.trim() || null, description: values.description.trim() || null };
      } else if (kind === "plan") {
        path = "/api/projects/" + projectId + "/plan";
        method = plan ? "PUT" : "POST";
        body = { objectives: values.objectives.trim(), targetAudience: values.targetAudience.trim() || null,
          revenueModel: values.revenueModel.trim() || null,
          estimatedBudget: values.estimatedBudget.trim() ? Number(values.estimatedBudget) : null };
      } else if (kind === "goal") {
        path = id ? "/api/goals/" + id : "/api/projects/" + projectId + "/goals";
        body = { title: values.title.trim(), description: values.description.trim() || null,
          deadline: values.deadline || null, status: values.status || "TODO" };
      } else {
        path = id ? "/api/tasks/" + id : "/api/goals/" + goalId + "/tasks";
        body = { title: values.title.trim(), description: values.description.trim() || null,
          dueDate: values.dueDate || null, status: values.status || "TODO" };
      }
      const result = await request<{ id?: number }>(token, path, { method, body });
      if (kind === "project") {
        await refreshProjects(id ? projectId ?? undefined : result.id);
      } else if (kind === "plan") {
        await refreshProjectData();
      } else if (kind === "task") {
        if (selectedGoal) setTasks(await request<Task[]>(token, "/api/goals/" + selectedGoal.id + "/tasks"));
      } else {
        await refreshProjectData();
        if (kind === "goal" && result.id) setGoalId(result.id);
      }
      setEditor(null);
      setNotice("Modifications enregistrées.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Enregistrement impossible.");
    } finally {
      setSaving(false);
    }
  }

  async function remove(kind: EntityKind, id: number) {
    const label = kind === "project" ? "ce projet et ses éléments" : kind === "idea" ? "cette idée" : kind === "plan" ? "ce business plan" : kind === "goal" ? "cet objectif et ses tâches" : "cette tâche";
    if (!window.confirm("Supprimer " + label + " ?")) return;
    try {
      let path = "";
      if (kind === "project") path = "/api/projects/" + id;
      if (kind === "idea") path = "/api/ideas/" + id;
      if (kind === "plan") path = "/api/projects/" + projectId + "/plan";
      if (kind === "goal") path = "/api/goals/" + id;
      if (kind === "task") path = "/api/tasks/" + id;
      await request<void>(token, path, { method: "DELETE" });
      if (kind === "project") await refreshProjects();
      else if (kind === "plan") setPlan(null);
      else if (kind === "task" && selectedGoal) setTasks(await request<Task[]>(token, "/api/goals/" + selectedGoal.id + "/tasks"));
      else await refreshProjectData();
      setNotice("Élément supprimé.");
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Suppression impossible.");
    }
  }

  async function complete(kind: "goal" | "task", id: number) {
    try {
      await request(token, "/api/" + kind + "s/" + id + "/complete", { method: "PATCH" });
      if (kind === "goal") await refreshProjectData();
      else if (selectedGoal) setTasks(await request<Task[]>(token, "/api/goals/" + selectedGoal.id + "/tasks"));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Action impossible.");
    }
  }

  const activeProjectCount = projects.filter((item) => item.status === "ACTIVE").length;
  const completedGoalCount = goals.filter((item) => item.status === "COMPLETED").length;
  const completedTaskCount = tasks.filter((item) => item.status === "COMPLETED").length;

  if (!tokenReady) return <main className="boot-screen">Ouverture de Startup Builder…</main>;

  if (!authenticated) {
    return (
      <main className="auth-screen">
        <section className="auth-panel">
          <div className="brand-mark"><Rocket size={22} /></div>
          <p className="eyebrow">4SSA10 · MICROSERVICE AUTONOME</p>
          <h1>Startup Builder</h1>
          <p className="auth-copy">Connectez-vous via Keycloak pour gérer vos projets, idées, business plans, objectifs et tâches à travers l&apos;API Gateway.</p>
          <button className="primary-button full" onClick={() => startKeycloakAuth("auth")} disabled={loading}>
            {loading ? "Redirection vers Keycloak…" : "Se connecter avec Keycloak"} <ArrowUpRight size={17} />
          </button>
          <button className="secondary-button full" style={{ marginTop: 10, width: "100%" }} onClick={() => startKeycloakAuth("registrations")} disabled={loading}>
            Créer un compte
          </button>
          <button type="button" className="text-link" style={{ marginTop: 14 }} onClick={() => setShowManualToken((v) => !v)}>
            {showManualToken ? "Masquer la saisie manuelle JWT" : "Mode avancé : coller un jeton JWT"}
          </button>
          {showManualToken ? (
            <div style={{ marginTop: 10 }}>
              <label className="field-label" htmlFor="jwt-token">Jeton d&apos;accès JWT</label>
              <textarea id="jwt-token" className="token-input" rows={4} value={token} onChange={(event) => setToken(event.target.value)} placeholder="Collez ici un access token émis par Keycloak…" />
              <button className="primary-button full" onClick={connect} disabled={loading}>
                {loading ? "Connexion…" : "Connecter avec ce JWT"} <ArrowUpRight size={17} />
              </button>
            </div>
          ) : null}
          {error ? <p className="error-text">{error}</p> : null}
          <p className="auth-footnote">Toutes les requêtes API passent exclusivement par le Gateway ({API_BASE}).</p>
          <div className="auth-links"><a href={API_BASE + "/swagger-ui.html"} target="_blank" rel="noreferrer">Documentation API <ExternalLink size={13} /></a><span>Keycloak : {KEYCLOAK_REALM}</span></div>
        </section>
      </main>
    );
  }

  const editorTitle = editor ? (editor.id ? "Modifier " : "Ajouter ") + ({
    project: "un projet", idea: "une idée", plan: "le business plan", goal: "un objectif", task: "une tâche"
  }[editor.kind]) : "";

  return (
    <main className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-brand">
          <div className="brand-mark small"><Rocket size={19} /></div>
          <div><strong>Startup Builder</strong><span>WORKSPACE</span></div>
        </div>
        <div className="workspace-label">ESPACE DE TRAVAIL</div>
        <nav className="side-nav">
          <button className={tab === "overview" ? "nav-item active" : "nav-item"} onClick={() => setTab("overview")}><LayoutDashboard size={17} /> Vue générale</button>
          <button className={tab === "ideas" ? "nav-item active" : "nav-item"} onClick={() => setTab("ideas")}><Lightbulb size={17} /> Idées</button>
          <button className={tab === "plan" ? "nav-item active" : "nav-item"} onClick={() => setTab("plan")}><ClipboardList size={17} /> Business plan</button>
          <button className={tab === "roadmap" ? "nav-item active" : "nav-item"} onClick={() => setTab("roadmap")}><Target size={17} /> Objectifs & tâches</button>
        </nav>
        <div className="sidebar-bottom">
          <div className="connected-pill"><span /> Connecté au Gateway</div>
          <button className="nav-item logout" onClick={disconnect}><LogOut size={17} /> Déconnexion</button>
          <a className="side-doc" href={API_BASE + "/swagger-ui.html"} target="_blank" rel="noreferrer"><CircleHelp size={15} /> Documentation API <ExternalLink size={12} /></a>
        </div>
      </aside>

      <section className="main-area">
        <header className="topbar">
          <div className="crumb"><span>Tijara360</span><span>/</span><strong>Startup Builder</strong></div>
          <div className="top-actions"><span className="live-status"><i /> {userLabel}</span><button className="avatar" title={userLabel}>{initials(userLabel)}</button></div>
        </header>

        <div className="content-wrap">
          <div className="page-heading">
            <div><p className="eyebrow">STUDIO ENTREPRENEURIAL</p><h1>Construisez votre prochaine étape.</h1><p className="subheading">Un espace dédié à vos projets, de l&apos;idée à l&apos;exécution.</p></div>
            <button className="primary-button" onClick={() => openEditor("project")}><Plus size={17} /> Nouveau projet</button>
          </div>

          {error ? <div className="alert-error"><span>{error}</span><button onClick={() => setError("")}><X size={16} /></button></div> : null}
          {notice ? <div className="alert-success"><CheckCircle2 size={16} /><span>{notice}</span><button onClick={() => setNotice("")}><X size={15} /></button></div> : null}

          <div className="stats-grid">
            <article className="stat-card"><div className="stat-icon green"><Rocket size={18} /></div><span>Projets</span><strong>{projects.length}</strong><small>{activeProjectCount} actifs</small></article>
            <article className="stat-card"><div className="stat-icon amber"><Lightbulb size={18} /></div><span>Idées</span><strong>{ideas.length}</strong><small>sur le projet sélectionné</small></article>
            <article className="stat-card"><div className="stat-icon blue"><Target size={18} /></div><span>Objectifs terminés</span><strong>{completedGoalCount}<em> / {goals.length}</em></strong><small>feuille de route</small></article>
            <article className="stat-card"><div className="stat-icon violet"><CheckCircle2 size={18} /></div><span>Tâches terminées</span><strong>{completedTaskCount}<em> / {tasks.length}</em></strong><small>objectif sélectionné</small></article>
          </div>

          <section className="project-panel">
            <div className="section-title"><div><p className="eyebrow">VOTRE PORTEFEUILLE</p><h2>Projets</h2></div><span className="count-pill">{projects.length} projet(s)</span></div>
            {loading && projects.length === 0 ? <div className="empty-panel">Chargement de vos projets…</div> : projects.length === 0 ? (
              <div className="empty-panel"><div className="empty-icon"><Rocket size={23} /></div><h3>Votre premier projet commence ici.</h3><p>Créez un projet pour ajouter des idées, un business plan et une feuille de route.</p><button className="primary-button" onClick={() => openEditor("project")}><Plus size={16} /> Créer mon premier projet</button></div>
            ) : (
              <div className="project-list">
                {projects.map((project) => (
                  <button key={project.id} className={project.id === projectId ? "project-tile selected" : "project-tile"} onClick={() => setProjectId(project.id)}>
                    <span className="project-avatar">{initials(project.name)}</span>
                    <span className="project-info"><strong>{project.name}</strong><small>{project.category || "Catégorie non définie"}</small></span>
                    <span className={"status-badge " + project.status.toLowerCase()}>{statusLabel(project.status)}</span>
                    <span className="project-arrow"><ArrowUpRight size={16} /></span>
                  </button>
                ))}
              </div>
            )}
          </section>

          {selectedProject ? (
            <>
              <div className="selected-project-heading">
                <div><p className="eyebrow">PROJET SÉLECTIONNÉ</p><h2>{selectedProject.name}</h2><p>{selectedProject.description || "Ajoutez une description pour présenter votre projet."}</p></div>
                <div className="item-actions"><button className="icon-button" title="Modifier le projet" onClick={() => openEditor("project", selectedProject as unknown as Record<string, unknown> & { id: number })}><Edit3 size={16} /></button><button className="icon-button danger" title="Supprimer le projet" onClick={() => remove("project", selectedProject.id)}><Trash2 size={16} /></button></div>
              </div>

              <div className="tabs">
                <button className={tab === "overview" ? "tab active" : "tab"} onClick={() => setTab("overview")}>Vue générale</button>
                <button className={tab === "ideas" ? "tab active" : "tab"} onClick={() => setTab("ideas")}>Idées <span>{ideas.length}</span></button>
                <button className={tab === "plan" ? "tab active" : "tab"} onClick={() => setTab("plan")}>Business plan</button>
                <button className={tab === "roadmap" ? "tab active" : "tab"} onClick={() => setTab("roadmap")}>Objectifs <span>{goals.length}</span></button>
              </div>

              {tab === "overview" ? (
                <div className="dashboard-grid">
                  <article className="surface-card">
                    <div className="card-heading"><div><p className="eyebrow">EXPLORATION</p><h3>Idées récentes</h3></div><button className="text-link" onClick={() => setTab("ideas")}>Tout voir <ArrowUpRight size={14} /></button></div>
                    {ideas.length ? ideas.slice(0, 3).map((idea) => <div className="idea-row" key={idea.id}><span className="idea-dot"><Lightbulb size={15} /></span><div><strong>{idea.title}</strong><small>{idea.targetMarket || "Marché cible à définir"}</small></div></div>) : <p className="muted-empty">Aucune idée ajoutée pour le moment.</p>}
                  </article>
                  <article className="surface-card">
                    <div className="card-heading"><div><p className="eyebrow">EXÉCUTION</p><h3>Prochaines échéances</h3></div><button className="text-link" onClick={() => setTab("roadmap")}>Roadmap <ArrowUpRight size={14} /></button></div>
                    {goals.length ? goals.slice(0, 3).map((goal) => <div className="deadline-row" key={goal.id}><span className={goal.status === "COMPLETED" ? "check-dot done" : "check-dot"}>{goal.status === "COMPLETED" ? <Check size={13} /> : <Flag size={13} />}</span><div><strong>{goal.title}</strong><small>{dateLabel(goal.deadline)}</small></div></div>) : <p className="muted-empty">Ajoutez des objectifs pour structurer le lancement.</p>}
                  </article>
                </div>
              ) : null}

              {tab === "ideas" ? (
                <section className="surface-card">
                  <div className="card-heading"><div><p className="eyebrow">OPPORTUNITÉS</p><h3>Vos idées</h3></div><button className="primary-button compact" onClick={() => openEditor("idea")}><Plus size={15} /> Ajouter une idée</button></div>
                  {ideas.length === 0 ? <p className="muted-empty">Aucune idée pour ce projet.</p> : <div className="entity-grid">{ideas.map((idea) => <article className="entity-card" key={idea.id}><div className="entity-top"><span className="idea-dot"><Lightbulb size={16} /></span><div className="item-actions"><button className="icon-button" onClick={() => openEditor("idea", idea as unknown as Record<string, unknown> & { id: number })}><Edit3 size={14} /></button><button className="icon-button danger" onClick={() => remove("idea", idea.id)}><Trash2 size={14} /></button></div></div><h4>{idea.title}</h4><p>{idea.description || "Aucune description."}</p><div className="entity-meta"><span>Marché cible</span><strong>{idea.targetMarket || "À définir"}</strong></div><div className="entity-meta"><span>Problème résolu</span><strong>{idea.problemSolved || "À définir"}</strong></div></article>)}</div>}
                </section>
              ) : null}

              {tab === "plan" ? (
                <section className="surface-card">
                  <div className="card-heading"><div><p className="eyebrow">STRATÉGIE</p><h3>Business plan</h3></div><button className="primary-button compact" onClick={() => openEditor("plan", plan ? plan as unknown as Record<string, unknown> & { id: number } : undefined)}><Edit3 size={15} /> {plan ? "Modifier le plan" : "Créer le plan"}</button></div>
                  {plan ? <div className="plan-content"><div className="plan-objectives"><span className="field-label">Objectifs stratégiques</span><p>{plan.objectives}</p></div><div className="plan-columns"><div><span className="field-label">Public cible</span><p>{plan.targetAudience || "Non défini"}</p></div><div><span className="field-label">Modèle de revenus</span><p>{plan.revenueModel || "Non défini"}</p></div><div><span className="field-label">Budget estimé</span><strong className="budget-value">{money(plan.estimatedBudget)}</strong></div></div><button className="delete-link" onClick={() => remove("plan", plan.id)}><Trash2 size={14} /> Supprimer le business plan</button></div> : <div className="empty-inline"><Wallet size={24} /><strong>Votre stratégie reste à écrire.</strong><p>Définissez votre audience, vos objectifs, votre modèle de revenus et votre budget.</p></div>}
                </section>
              ) : null}

              {tab === "roadmap" ? (
                <div className="roadmap-grid">
                  <section className="surface-card">
                    <div className="card-heading"><div><p className="eyebrow">FEUILLE DE ROUTE</p><h3>Objectifs</h3></div><button className="primary-button compact" onClick={() => openEditor("goal")}><Plus size={15} /> Nouvel objectif</button></div>
                    {goals.length === 0 ? <p className="muted-empty">Aucun objectif défini pour ce projet.</p> : goals.map((goal) => <div key={goal.id} role="button" tabIndex={0} className={selectedGoal?.id === goal.id ? "goal-item selected" : "goal-item"} onClick={() => setGoalId(goal.id)} onKeyDown={(event) => { if (event.key === "Enter" || event.key === " ") { event.preventDefault(); setGoalId(goal.id); } }}><span className={goal.status === "COMPLETED" ? "goal-check completed" : "goal-check"}>{goal.status === "COMPLETED" ? <Check size={14} /> : null}</span><span className="goal-copy"><strong>{goal.title}</strong><small>{dateLabel(goal.deadline)}</small></span><span className={"status-badge " + goal.status.toLowerCase()}>{statusLabel(goal.status)}</span><span className="goal-tools" onClick={(event) => event.stopPropagation()}><button type="button" className="icon-button" onClick={() => openEditor("goal", goal as unknown as Record<string, unknown> & { id: number })}><Edit3 size={13} /></button><button type="button" className="icon-button danger" onClick={() => remove("goal", goal.id)}><Trash2 size={13} /></button></span></div>)}
                  </section>
                  <section className="surface-card">
                    <div className="card-heading"><div><p className="eyebrow">MISE EN ŒUVRE</p><h3>{selectedGoal ? selectedGoal.title : "Tâches"}</h3></div><button className="primary-button compact" onClick={() => selectedGoal && openEditor("task")} disabled={!selectedGoal}><Plus size={15} /> Ajouter</button></div>
                    {!selectedGoal ? <p className="muted-empty">Sélectionnez un objectif pour gérer ses tâches.</p> : tasks.length === 0 ? <p className="muted-empty">Aucune tâche pour cet objectif.</p> : tasks.map((task) => <div className="task-row" key={task.id}><button className={task.status === "COMPLETED" ? "task-toggle done" : "task-toggle"} title="Changer le statut" onClick={() => complete("task", task.id)}>{task.status === "COMPLETED" ? <Check size={13} /> : null}</button><div className="task-copy"><strong className={task.status === "COMPLETED" ? "struck" : ""}>{task.title}</strong><small>{dateLabel(task.dueDate)} · {statusLabel(task.status)}</small></div><div className="item-actions"><button className="icon-button" onClick={() => openEditor("task", task as unknown as Record<string, unknown> & { id: number })}><Edit3 size={13} /></button><button className="icon-button danger" onClick={() => remove("task", task.id)}><Trash2 size={13} /></button></div></div>)}
                    {selectedGoal && selectedGoal.status !== "COMPLETED" ? <button className="complete-goal" onClick={() => complete("goal", selectedGoal.id)}><CheckCircle2 size={15} /> Marquer l&apos;objectif comme terminé</button> : null}
                  </section>
                </div>
              ) : null}
            </>
          ) : null}
          <footer className="page-footer"><span>Startup Builder · Service autonome</span><span>API : {API_BASE} · Database : startup_builder_db</span></footer>
        </div>
      </section>

      {editor ? (
        <div className="modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setEditor(null); }}>
          <form className="editor-modal" onSubmit={saveEditor}>
            <div className="modal-heading"><div><p className="eyebrow">STARTUP BUILDER</p><h2>{editorTitle}</h2></div><button type="button" className="icon-button" onClick={() => setEditor(null)}><X size={18} /></button></div>
            <div className="form-grid">
              {FIELDS[editor.kind].map((field) => <label key={field.name} className={field.wide ? "form-field wide" : "form-field"}><span>{field.label}{field.required ? " *" : ""}</span>{field.type === "textarea" ? <textarea required={field.required} rows={4} value={values[field.name] || ""} onChange={(event) => setValues((current) => ({ ...current, [field.name]: event.target.value }))} /> : field.type === "select" ? <select value={values[field.name] || ""} onChange={(event) => setValues((current) => ({ ...current, [field.name]: event.target.value }))}>{(field.options || []).map((option) => <option key={option} value={option}>{statusLabel(option)}</option>)}</select> : <input type={field.type || "text"} required={field.required} value={values[field.name] || ""} onChange={(event) => setValues((current) => ({ ...current, [field.name]: event.target.value }))} />}</label>)}
            </div>
            {error ? <p className="error-text">{error}</p> : null}
            <div className="modal-actions"><button type="button" className="secondary-button" onClick={() => setEditor(null)}>Annuler</button><button className="primary-button" disabled={saving}>{saving ? "Enregistrement…" : "Enregistrer"} <ArrowUpRight size={16} /></button></div>
          </form>
        </div>
      ) : null}
    </main>
  );
}
