"use client";

import * as React from "react";
import useSWR from "swr";
import { toast } from "sonner";
import {
  CheckCircle2,
  ClipboardList,
  Lightbulb,
  Pencil,
  Plus,
  Rocket,
  Target,
  Trash,
} from "lucide-react";
import { PageHeader } from "@/components/ui/page-header";
import { Stat, StatCell, StatGrid } from "@/components/ui/stat";
import { Meter, Panel, TableShell, Td, Th } from "@/components/app/panel";
import { Button, IconButton } from "@/components/ui/button";
import { Field, FormError, Input, Textarea } from "@/components/ui/field";
import { SelectField } from "@/components/ui/select";
import { Dialog, DialogContent, DialogFooter } from "@/components/ui/dialog";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Chip, StatusBadge } from "@/components/ui/badge";
import { EmptyState, ErrorState, Skeleton, TableSkeleton } from "@/components/ui/states";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { ApiError, apiFetch, fetcher, messageFrom } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { cn, formatCurrency, formatDate, formatNumber, toDateInput } from "@/lib/utils";
import type {
  BusinessIdea,
  BusinessPlan,
  GoalTaskStatus,
  ProjectGoal,
  ProjectStatus,
  ProjectTask,
  StartupProject,
} from "@/lib/types";

const PROJECT_STATUS_OPTIONS = [
  { value: "PLANNING", label: "Planification" },
  { value: "ACTIVE", label: "Actif" },
  { value: "PAUSED", label: "En pause" },
  { value: "COMPLETED", label: "Terminé" },
];

const GOAL_TASK_STATUS_OPTIONS = [
  { value: "TODO", label: "À faire" },
  { value: "IN_PROGRESS", label: "En cours" },
  { value: "COMPLETED", label: "Terminé" },
];

async function fetchPlanOrNull(path: string): Promise<BusinessPlan | null> {
  try {
    return await apiFetch<BusinessPlan>(path);
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return null;
    }
    throw error;
  }
}

interface ProjectForm {
  name: string;
  category: string;
  status: ProjectStatus;
  description: string;
}

const EMPTY_PROJECT: ProjectForm = {
  name: "",
  category: "",
  status: "PLANNING",
  description: "",
};

interface IdeaForm {
  title: string;
  targetMarket: string;
  problemSolved: string;
  description: string;
}

const EMPTY_IDEA: IdeaForm = {
  title: "",
  targetMarket: "",
  problemSolved: "",
  description: "",
};

interface PlanForm {
  objectives: string;
  targetAudience: string;
  revenueModel: string;
  estimatedBudget: string;
}

const EMPTY_PLAN: PlanForm = {
  objectives: "",
  targetAudience: "",
  revenueModel: "",
  estimatedBudget: "",
};

interface GoalForm {
  title: string;
  deadline: string;
  status: GoalTaskStatus;
  description: string;
}

const EMPTY_GOAL: GoalForm = {
  title: "",
  deadline: "",
  status: "TODO",
  description: "",
};

interface TaskForm {
  title: string;
  dueDate: string;
  status: GoalTaskStatus;
  description: string;
}

const EMPTY_TASK: TaskForm = {
  title: "",
  dueDate: "",
  status: "TODO",
  description: "",
};

function normalizeProjectStatus(value: string | null | undefined): ProjectStatus {
  if (value === "ACTIVE" || value === "PAUSED" || value === "COMPLETED") return value;
  return "PLANNING";
}

function normalizeGoalTaskStatus(value: string | null | undefined): GoalTaskStatus {
  if (value === "IN_PROGRESS" || value === "COMPLETED") return value;
  return "TODO";
}

export default function StartupBuilderPage() {
  const { profile } = useAuth();
  const [tab, setTab] = React.useState("idees");
  const [activeProjectId, setActiveProjectId] = React.useState<number | null>(null);
  const [activeGoalId, setActiveGoalId] = React.useState<number | null>(null);

  const projects = useSWR<StartupProject[]>("/api/projects", fetcher, {
    revalidateOnFocus: false,
  });
  const projectList = projects.data ?? [];

  React.useEffect(() => {
    if (projectList.length === 0) {
      if (activeProjectId !== null) setActiveProjectId(null);
      return;
    }
    const exists = projectList.some((p) => p.id === activeProjectId);
    if (!exists) setActiveProjectId(projectList[0].id);
  }, [projectList, activeProjectId]);

  const activeProject = projectList.find((p) => p.id === activeProjectId) ?? null;

  const ideas = useSWR<BusinessIdea[]>(
    activeProject ? `/api/projects/${activeProject.id}/ideas` : null,
    fetcher,
    { revalidateOnFocus: false },
  );
  const plan = useSWR<BusinessPlan | null>(
    activeProject ? `/api/projects/${activeProject.id}/plan` : null,
    fetchPlanOrNull,
    { revalidateOnFocus: false },
  );
  const goals = useSWR<ProjectGoal[]>(
    activeProject ? `/api/projects/${activeProject.id}/goals` : null,
    fetcher,
    { revalidateOnFocus: false },
  );

  const goalList = goals.data ?? [];

  React.useEffect(() => {
    if (goalList.length === 0) {
      if (activeGoalId !== null) setActiveGoalId(null);
      return;
    }
    const exists = goalList.some((g) => g.id === activeGoalId);
    if (!exists) setActiveGoalId(goalList[0].id);
  }, [goalList, activeGoalId]);

  const activeGoal = goalList.find((g) => g.id === activeGoalId) ?? null;

  const tasks = useSWR<ProjectTask[]>(
    activeGoal ? `/api/goals/${activeGoal.id}/tasks` : null,
    fetcher,
    { revalidateOnFocus: false },
  );

  const ideaList = ideas.data ?? [];
  const taskList = tasks.data ?? [];

  const activeProjectsCount = projectList.filter((p) => p.status === "ACTIVE").length;
  const completedGoalsCount = goalList.filter((g) => g.status === "COMPLETED").length;
  const completedTasksCount = taskList.filter((t) => t.status === "COMPLETED").length;

  // Project dialog state
  const [projectOpen, setProjectOpen] = React.useState(false);
  const [editingProject, setEditingProject] = React.useState<StartupProject | null>(null);
  const [projectForm, setProjectForm] = React.useState<ProjectForm>(EMPTY_PROJECT);
  const [savingProject, setSavingProject] = React.useState(false);
  const [projectError, setProjectError] = React.useState<string | null>(null);
  const [deletingProject, setDeletingProject] = React.useState<StartupProject | null>(null);

  // Idea dialog state
  const [ideaOpen, setIdeaOpen] = React.useState(false);
  const [editingIdea, setEditingIdea] = React.useState<BusinessIdea | null>(null);
  const [ideaForm, setIdeaForm] = React.useState<IdeaForm>(EMPTY_IDEA);
  const [savingIdea, setSavingIdea] = React.useState(false);
  const [ideaError, setIdeaError] = React.useState<string | null>(null);
  const [deletingIdea, setDeletingIdea] = React.useState<BusinessIdea | null>(null);

  // Plan dialog state
  const [planOpen, setPlanOpen] = React.useState(false);
  const [planForm, setPlanForm] = React.useState<PlanForm>(EMPTY_PLAN);
  const [savingPlan, setSavingPlan] = React.useState(false);
  const [planError, setPlanError] = React.useState<string | null>(null);
  const [deletingPlan, setDeletingPlan] = React.useState(false);

  // Goal dialog state
  const [goalOpen, setGoalOpen] = React.useState(false);
  const [editingGoal, setEditingGoal] = React.useState<ProjectGoal | null>(null);
  const [goalForm, setGoalForm] = React.useState<GoalForm>(EMPTY_GOAL);
  const [savingGoal, setSavingGoal] = React.useState(false);
  const [goalError, setGoalError] = React.useState<string | null>(null);
  const [deletingGoal, setDeletingGoal] = React.useState<ProjectGoal | null>(null);

  // Task dialog state
  const [taskOpen, setTaskOpen] = React.useState(false);
  const [editingTask, setEditingTask] = React.useState<ProjectTask | null>(null);
  const [taskForm, setTaskForm] = React.useState<TaskForm>(EMPTY_TASK);
  const [savingTask, setSavingTask] = React.useState(false);
  const [taskError, setTaskError] = React.useState<string | null>(null);
  const [deletingTask, setDeletingTask] = React.useState<ProjectTask | null>(null);

  // Project handlers
  function openProjectCreate() {
    setEditingProject(null);
    setProjectForm(EMPTY_PROJECT);
    setProjectError(null);
    setProjectOpen(true);
  }

  function openProjectEdit(project: StartupProject) {
    setEditingProject(project);
    setProjectForm({
      name: project.name,
      category: project.category ?? "",
      status: normalizeProjectStatus(project.status),
      description: project.description ?? "",
    });
    setProjectError(null);
    setProjectOpen(true);
  }

  async function saveProject() {
    if (!projectForm.name.trim()) {
      setProjectError("Le nom du projet est obligatoire.");
      return;
    }
    setSavingProject(true);
    setProjectError(null);
    try {
      const payload = {
        ownerId: editingProject?.ownerId ?? profile?.id ?? 1,
        name: projectForm.name.trim(),
        category: projectForm.category.trim() || null,
        status: projectForm.status,
        description: projectForm.description.trim() || null,
      };
      if (editingProject) {
        await apiFetch<StartupProject>(`/api/projects/${editingProject.id}`, {
          method: "PUT",
          body: payload,
        });
        toast.success("Projet mis à jour.");
        await projects.mutate();
      } else {
        const created = await apiFetch<StartupProject>("/api/projects", {
          method: "POST",
          body: payload,
        });
        toast.success("Projet créé", { description: created.name });
        await projects.mutate();
        setActiveProjectId(created.id);
      }
      setProjectOpen(false);
    } catch (error) {
      setProjectError(messageFrom(error));
    } finally {
      setSavingProject(false);
    }
  }

  async function removeProject() {
    if (!deletingProject) return;
    try {
      await apiFetch<void>(`/api/projects/${deletingProject.id}`, { method: "DELETE" });
      toast.success("Projet supprimé.");
      setDeletingProject(null);
      await projects.mutate();
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    }
  }

  // Idea handlers
  function openIdeaCreate() {
    setEditingIdea(null);
    setIdeaForm(EMPTY_IDEA);
    setIdeaError(null);
    setIdeaOpen(true);
  }

  function openIdeaEdit(idea: BusinessIdea) {
    setEditingIdea(idea);
    setIdeaForm({
      title: idea.title,
      targetMarket: idea.targetMarket ?? "",
      problemSolved: idea.problemSolved ?? "",
      description: idea.description ?? "",
    });
    setIdeaError(null);
    setIdeaOpen(true);
  }

  async function saveIdea() {
    if (!activeProject) return;
    if (!ideaForm.title.trim()) {
      setIdeaError("Le titre de l'idée est obligatoire.");
      return;
    }
    setSavingIdea(true);
    setIdeaError(null);
    try {
      const payload = {
        title: ideaForm.title.trim(),
        targetMarket: ideaForm.targetMarket.trim() || null,
        problemSolved: ideaForm.problemSolved.trim() || null,
        description: ideaForm.description.trim() || null,
      };
      if (editingIdea) {
        await apiFetch<BusinessIdea>(`/api/ideas/${editingIdea.id}`, {
          method: "PUT",
          body: payload,
        });
        toast.success("Idée mise à jour.");
      } else {
        await apiFetch<BusinessIdea>(`/api/projects/${activeProject.id}/ideas`, {
          method: "POST",
          body: payload,
        });
        toast.success("Idée ajoutée.");
      }
      setIdeaOpen(false);
      await ideas.mutate();
    } catch (error) {
      setIdeaError(messageFrom(error));
    } finally {
      setSavingIdea(false);
    }
  }

  async function removeIdea() {
    if (!deletingIdea) return;
    try {
      await apiFetch<void>(`/api/ideas/${deletingIdea.id}`, { method: "DELETE" });
      toast.success("Idée supprimée.");
      setDeletingIdea(null);
      await ideas.mutate();
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    }
  }

  // Plan handlers
  function openPlanEdit() {
    const current = plan.data;
    setPlanForm({
      objectives: current?.objectives ?? "",
      targetAudience: current?.targetAudience ?? "",
      revenueModel: current?.revenueModel ?? "",
      estimatedBudget:
        current?.estimatedBudget !== null && current?.estimatedBudget !== undefined
          ? String(current.estimatedBudget)
          : "",
    });
    setPlanError(null);
    setPlanOpen(true);
  }

  async function savePlan() {
    if (!activeProject) return;
    if (!planForm.objectives.trim()) {
      setPlanError("Les objectifs stratégiques sont obligatoires.");
      return;
    }
    const rawBudget = planForm.estimatedBudget.trim();
    const parsedBudget = rawBudget === "" ? null : Number(rawBudget);
    if (parsedBudget !== null && (!Number.isFinite(parsedBudget) || parsedBudget < 0)) {
      setPlanError("Indiquez un budget valide.");
      return;
    }
    setSavingPlan(true);
    setPlanError(null);
    try {
      const payload = {
        objectives: planForm.objectives.trim(),
        targetAudience: planForm.targetAudience.trim() || null,
        revenueModel: planForm.revenueModel.trim() || null,
        estimatedBudget: parsedBudget,
      };
      if (plan.data) {
        await apiFetch<BusinessPlan>(`/api/projects/${activeProject.id}/plan`, {
          method: "PUT",
          body: payload,
        });
        toast.success("Business plan mis à jour.");
      } else {
        await apiFetch<BusinessPlan>(`/api/projects/${activeProject.id}/plan`, {
          method: "POST",
          body: payload,
        });
        toast.success("Business plan créé.");
      }
      setPlanOpen(false);
      await plan.mutate();
    } catch (error) {
      setPlanError(messageFrom(error));
    } finally {
      setSavingPlan(false);
    }
  }

  async function removePlan() {
    if (!activeProject) return;
    try {
      await apiFetch<void>(`/api/projects/${activeProject.id}/plan`, { method: "DELETE" });
      toast.success("Business plan supprimé.");
      setDeletingPlan(false);
      await plan.mutate(null, false);
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    }
  }

  // Goal handlers
  function openGoalCreate() {
    setEditingGoal(null);
    setGoalForm(EMPTY_GOAL);
    setGoalError(null);
    setGoalOpen(true);
  }

  function openGoalEdit(goal: ProjectGoal) {
    setEditingGoal(goal);
    setGoalForm({
      title: goal.title,
      deadline: toDateInput(goal.deadline),
      status: normalizeGoalTaskStatus(goal.status),
      description: goal.description ?? "",
    });
    setGoalError(null);
    setGoalOpen(true);
  }

  async function saveGoal() {
    if (!activeProject) return;
    if (!goalForm.title.trim()) {
      setGoalError("Le titre de l'objectif est obligatoire.");
      return;
    }
    setSavingGoal(true);
    setGoalError(null);
    try {
      const payload = {
        title: goalForm.title.trim(),
        deadline: goalForm.deadline.trim() || null,
        status: goalForm.status,
        description: goalForm.description.trim() || null,
      };
      if (editingGoal) {
        await apiFetch<ProjectGoal>(`/api/goals/${editingGoal.id}`, {
          method: "PUT",
          body: payload,
        });
        toast.success("Objectif mis à jour.");
        await goals.mutate();
      } else {
        const created = await apiFetch<ProjectGoal>(`/api/projects/${activeProject.id}/goals`, {
          method: "POST",
          body: payload,
        });
        toast.success("Objectif ajouté.");
        await goals.mutate();
        setActiveGoalId(created.id);
      }
      setGoalOpen(false);
    } catch (error) {
      setGoalError(messageFrom(error));
    } finally {
      setSavingGoal(false);
    }
  }

  async function completeGoal(goal: ProjectGoal) {
    try {
      await apiFetch<ProjectGoal>(`/api/goals/${goal.id}/complete`, { method: "PATCH" });
      toast.success("Objectif marqué comme terminé.");
      await goals.mutate();
    } catch (error) {
      toast.error("Action impossible", { description: messageFrom(error) });
    }
  }

  async function removeGoal() {
    if (!deletingGoal) return;
    try {
      await apiFetch<void>(`/api/goals/${deletingGoal.id}`, { method: "DELETE" });
      toast.success("Objectif supprimé.");
      setDeletingGoal(null);
      await goals.mutate();
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    }
  }

  // Task handlers
  function openTaskCreate() {
    setEditingTask(null);
    setTaskForm(EMPTY_TASK);
    setTaskError(null);
    setTaskOpen(true);
  }

  function openTaskEdit(task: ProjectTask) {
    setEditingTask(task);
    setTaskForm({
      title: task.title,
      dueDate: toDateInput(task.dueDate),
      status: normalizeGoalTaskStatus(task.status),
      description: task.description ?? "",
    });
    setTaskError(null);
    setTaskOpen(true);
  }

  async function saveTask() {
    if (!activeGoal) return;
    if (!taskForm.title.trim()) {
      setTaskError("Le titre de la tâche est obligatoire.");
      return;
    }
    setSavingTask(true);
    setTaskError(null);
    try {
      const payload = {
        title: taskForm.title.trim(),
        dueDate: taskForm.dueDate.trim() || null,
        status: taskForm.status,
        description: taskForm.description.trim() || null,
      };
      if (editingTask) {
        await apiFetch<ProjectTask>(`/api/tasks/${editingTask.id}`, {
          method: "PUT",
          body: payload,
        });
        toast.success("Tâche mise à jour.");
      } else {
        await apiFetch<ProjectTask>(`/api/goals/${activeGoal.id}/tasks`, {
          method: "POST",
          body: payload,
        });
        toast.success("Tâche ajoutée.");
      }
      setTaskOpen(false);
      await tasks.mutate();
    } catch (error) {
      setTaskError(messageFrom(error));
    } finally {
      setSavingTask(false);
    }
  }

  async function completeTask(task: ProjectTask) {
    try {
      await apiFetch<ProjectTask>(`/api/tasks/${task.id}/complete`, { method: "PATCH" });
      toast.success("Tâche terminée.");
      await tasks.mutate();
    } catch (error) {
      toast.error("Action impossible", { description: messageFrom(error) });
    }
  }

  async function removeTask() {
    if (!deletingTask) return;
    try {
      await apiFetch<void>(`/api/tasks/${deletingTask.id}`, { method: "DELETE" });
      toast.success("Tâche supprimée.");
      setDeletingTask(null);
      await tasks.mutate();
    } catch (error) {
      toast.error("Suppression impossible", { description: messageFrom(error) });
    }
  }

  return (
    <div>
      <PageHeader
        eyebrow="Création · startup"
        title="Startup Builder."
        description="Structurez vos projets, vos idées marché, le business plan, les objectifs et les tâches d'exécution via le service startup-builder."
        actions={
          <Button size="sm" onClick={openProjectCreate}>
            <Plus className="size-3.5" strokeWidth={1.5} />
            Nouveau projet
          </Button>
        }
      />

      <StatGrid>
        <StatCell>
          <Stat
            label="Projets actifs / total"
            value={
              projects.isLoading ? (
                <Skeleton className="h-9 w-24" />
              ) : (
                `${formatNumber(activeProjectsCount)} / ${formatNumber(projectList.length)}`
              )
            }
            hint={activeProject ? `projet courant : ${activeProject.name}` : "aucun projet sélectionné"}
            accent="clay"
            size="lg"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Idées enregistrées"
            value={
              ideas.isLoading && activeProject ? (
                <Skeleton className="h-9 w-16" />
              ) : (
                formatNumber(ideaList.length)
              )
            }
            hint="pour le projet actif"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Objectifs terminés"
            value={
              goals.isLoading && activeProject ? (
                <Skeleton className="h-9 w-20" />
              ) : (
                `${formatNumber(completedGoalsCount)} / ${formatNumber(goalList.length)}`
              )
            }
            hint={
              goalList.length > 0
                ? `${Math.round((completedGoalsCount / goalList.length) * 100)} % complété`
                : "aucun objectif défini"
            }
            accent="sage"
          />
        </StatCell>
        <StatCell>
          <Stat
            label="Tâches terminées"
            value={
              tasks.isLoading && activeGoal ? (
                <Skeleton className="h-9 w-20" />
              ) : (
                `${formatNumber(completedTasksCount)} / ${formatNumber(taskList.length)}`
              )
            }
            hint={activeGoal ? `objectif : ${activeGoal.title}` : "sélectionnez un objectif"}
          />
        </StatCell>
      </StatGrid>

      <div className="mt-6">
        <Panel
          label="Portefeuille"
          title="Projet actif"
          action={
            activeProject ? (
              <div className="flex items-center gap-1.5">
                <Button variant="outline" size="sm" onClick={() => openProjectEdit(activeProject)}>
                  <Pencil className="size-3.5" strokeWidth={1.5} />
                  Modifier
                </Button>
                <Button
                  variant="danger"
                  size="sm"
                  onClick={() => setDeletingProject(activeProject)}
                >
                  <Trash className="size-3.5" strokeWidth={1.5} />
                  Supprimer
                </Button>
              </div>
            ) : null
          }
          bodyClassName="p-4"
        >
          {projects.error ? (
            <ErrorState message={messageFrom(projects.error)} onRetry={() => projects.mutate()} />
          ) : projects.isLoading ? (
            <div className="space-y-3">
              <Skeleton className="h-10 w-full" />
              <Skeleton className="h-14 w-2/3" />
            </div>
          ) : projectList.length === 0 ? (
            <EmptyState
              className="border-0"
              icon={<Rocket className="size-6" strokeWidth={1.25} />}
              title="Aucun projet startup"
              description="Créez votre premier projet pour débloquer les idées, le business plan et les objectifs."
              action={
                <Button size="sm" onClick={openProjectCreate}>
                  <Plus className="size-3.5" strokeWidth={1.5} />
                  Créer un projet
                </Button>
              }
            />
          ) : (
            <div className="space-y-4">
              <div className="flex flex-wrap gap-2">
                {projectList.map((project) => {
                  const selected = project.id === activeProject?.id;
                  return (
                    <button
                      key={project.id}
                      type="button"
                      onClick={() => setActiveProjectId(project.id)}
                      className={cn(
                        "flex items-center gap-2 border px-3 py-2 text-[12px] transition-colors",
                        selected
                          ? "border-ink bg-ink text-bone"
                          : "border-line bg-bone text-ink hover:border-bone-3 hover:bg-bone-2",
                      )}
                    >
                      <span className="font-medium">{project.name}</span>
                      {project.category ? (
                        <span
                          className={cn(
                            "text-[11px] font-medium",
                            selected ? "text-bone/70" : "text-muted",
                          )}
                        >
                          {project.category}
                        </span>
                      ) : null}
                    </button>
                  );
                })}
              </div>

              {activeProject ? (
                <div className="grid grid-cols-12 gap-4 border-t border-line pt-4">
                  <div className="col-span-12 space-y-2 md:col-span-8">
                    <div className="flex flex-wrap items-center gap-2.5">
                      <h3 className="font-display text-2xl leading-none tracking-[-0.02em]">
                        {activeProject.name}
                      </h3>
                      <StatusBadge status={activeProject.status ?? "PLANNING"} />
                      {activeProject.category ? <Chip>{activeProject.category}</Chip> : null}
                    </div>
                    <p className="max-w-2xl text-[13px] leading-relaxed text-muted">
                      {activeProject.description || "Aucune description renseignée pour ce projet."}
                    </p>
                  </div>
                  <div className="col-span-12 flex flex-col justify-end gap-1 md:col-span-4 md:items-end">
                    <span className="label text-[9px]">Créé le</span>
                    <span className="num text-[12.5px] font-medium text-ink">
                      {formatDate(activeProject.createdAt)}
                    </span>
                  </div>
                </div>
              ) : null}
            </div>
          )}
        </Panel>
      </div>

      {activeProject ? (
        <div className="mt-6">
          <Tabs value={tab} onValueChange={setTab}>
            <TabsList>
              <TabsTrigger value="idees" count={ideaList.length}>
                Idées
              </TabsTrigger>
              <TabsTrigger value="plan">Business Plan</TabsTrigger>
              <TabsTrigger value="objectifs" count={goalList.length}>
                Objectifs &amp; Tâches
              </TabsTrigger>
            </TabsList>

            <TabsContent value="idees" className="mt-5">
              <Panel
                label="Exploration"
                title="Idées métier"
                action={
                  <Button size="sm" onClick={openIdeaCreate}>
                    <Plus className="size-3.5" strokeWidth={1.5} />
                    Nouvelle idée
                  </Button>
                }
              >
                {ideas.error ? (
                  <div className="p-4">
                    <ErrorState message={messageFrom(ideas.error)} onRetry={() => ideas.mutate()} />
                  </div>
                ) : ideas.isLoading ? (
                  <TableSkeleton rows={4} columns={4} />
                ) : ideaList.length === 0 ? (
                  <EmptyState
                    className="border-0"
                    icon={<Lightbulb className="size-6" strokeWidth={1.25} />}
                    title="Aucune idée enregistrée"
                    description="Ajoutez vos hypothèses de valeur, segments cibles et problèmes adressés."
                    action={
                      <Button size="sm" variant="outline" onClick={openIdeaCreate}>
                        Ajouter une idée
                      </Button>
                    }
                  />
                ) : (
                  <TableShell minWidth={720} className="border-0">
                    <thead>
                      <tr>
                        <Th>Idée</Th>
                        <Th>Marché cible</Th>
                        <Th>Problème résolu</Th>
                        <Th className="w-[100px] text-right">Actions</Th>
                      </tr>
                    </thead>
                    <tbody>
                      {ideaList.map((idea) => (
                        <tr key={idea.id}>
                          <Td>
                            <p className="font-medium text-ink">{idea.title}</p>
                            {idea.description ? (
                              <p className="mt-0.5 line-clamp-2 text-[12px] text-muted">
                                {idea.description}
                              </p>
                            ) : null}
                          </Td>
                          <Td className="text-[12.5px] text-muted">
                            {idea.targetMarket || "—"}
                          </Td>
                          <Td className="text-[12.5px] text-muted">
                            {idea.problemSolved || "—"}
                          </Td>
                          <Td>
                            <div className="flex justify-end gap-1">
                              <IconButton label="Modifier l'idée" onClick={() => openIdeaEdit(idea)}>
                                <Pencil className="size-3.5" strokeWidth={1.5} />
                              </IconButton>
                              <IconButton
                                label="Supprimer l'idée"
                                className="hover:text-vermilion"
                                onClick={() => setDeletingIdea(idea)}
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

            <TabsContent value="plan" className="mt-5">
              <Panel
                label="Stratégie"
                title="Business Plan"
                action={
                  plan.data ? (
                    <div className="flex items-center gap-1.5">
                      <Button variant="outline" size="sm" onClick={openPlanEdit}>
                        <Pencil className="size-3.5" strokeWidth={1.5} />
                        Modifier
                      </Button>
                      <Button variant="danger" size="sm" onClick={() => setDeletingPlan(true)}>
                        <Trash className="size-3.5" strokeWidth={1.5} />
                        Supprimer
                      </Button>
                    </div>
                  ) : null
                }
                bodyClassName="p-5"
              >
                {plan.error ? (
                  <ErrorState message={messageFrom(plan.error)} onRetry={() => plan.mutate()} />
                ) : plan.isLoading ? (
                  <div className="space-y-4">
                    <Skeleton className="h-16 w-full" />
                    <Skeleton className="h-12 w-2/3" />
                  </div>
                ) : !plan.data ? (
                  <EmptyState
                    className="border-0"
                    icon={<ClipboardList className="size-6" strokeWidth={1.25} />}
                    title="Aucun business plan pour ce projet"
                    description="Définissez les objectifs stratégiques, l'audience cible, le modèle de revenus et le budget estimé."
                    action={
                      <Button size="sm" onClick={openPlanEdit}>
                        <Plus className="size-3.5" strokeWidth={1.5} />
                        Créer le business plan
                      </Button>
                    }
                  />
                ) : (
                  <div className="grid grid-cols-12 gap-6">
                    <div className="col-span-12 space-y-2 border-b border-line pb-5">
                      <p className="label text-[9px]">Objectifs stratégiques</p>
                      <p className="whitespace-pre-line text-[14px] leading-relaxed text-ink">
                        {plan.data.objectives}
                      </p>
                    </div>
                    <div className="col-span-12 space-y-1.5 md:col-span-4">
                      <p className="label text-[9px]">Audience cible</p>
                      <p className="text-[13.5px] text-ink">{plan.data.targetAudience || "—"}</p>
                    </div>
                    <div className="col-span-12 space-y-1.5 md:col-span-4">
                      <p className="label text-[9px]">Modèle de revenus</p>
                      <p className="text-[13.5px] text-ink">{plan.data.revenueModel || "—"}</p>
                    </div>
                    <div className="col-span-12 space-y-1.5 md:col-span-4">
                      <p className="label text-[9px]">Budget estimé</p>
                      <p className="font-display text-2xl leading-none text-clay">
                        {plan.data.estimatedBudget !== null &&
                        plan.data.estimatedBudget !== undefined
                          ? formatCurrency(plan.data.estimatedBudget)
                          : "—"}
                      </p>
                    </div>
                  </div>
                )}
              </Panel>
            </TabsContent>

            <TabsContent value="objectifs" className="mt-5">
              <div className="grid grid-cols-12 gap-6">
                <div className="col-span-12 lg:col-span-6">
                  <Panel
                    label="Feuille de route"
                    title="Objectifs"
                    action={
                      <Button size="sm" onClick={openGoalCreate}>
                        <Plus className="size-3.5" strokeWidth={1.5} />
                        Nouvel objectif
                      </Button>
                    }
                  >
                    {goalList.length > 0 ? (
                      <div className="border-b border-line px-4 py-3">
                        <div className="mb-1.5 flex items-center justify-between text-[12px] font-medium text-white/60">
                          <span>Progression</span>
                          <span>
                            {completedGoalsCount} / {goalList.length}
                          </span>
                        </div>
                        <Meter value={completedGoalsCount} max={goalList.length} />
                      </div>
                    ) : null}

                    {goals.error ? (
                      <div className="p-4">
                        <ErrorState
                          message={messageFrom(goals.error)}
                          onRetry={() => goals.mutate()}
                        />
                      </div>
                    ) : goals.isLoading ? (
                      <div className="space-y-3 p-4">
                        <Skeleton className="h-14 w-full" />
                        <Skeleton className="h-14 w-full" />
                      </div>
                    ) : goalList.length === 0 ? (
                      <EmptyState
                        className="border-0"
                        icon={<Target className="size-6" strokeWidth={1.25} />}
                        title="Aucun objectif"
                        description="Découpez le lancement en jalons datés."
                        action={
                          <Button size="sm" variant="outline" onClick={openGoalCreate}>
                            Ajouter un objectif
                          </Button>
                        }
                      />
                    ) : (
                      <ul className="divide-y divide-line">
                        {goalList.map((goal) => {
                          const selected = goal.id === activeGoal?.id;
                          const done = goal.status === "COMPLETED";
                          return (
                            <li
                              key={goal.id}
                              onClick={() => setActiveGoalId(goal.id)}
                              className={cn(
                                "cursor-pointer px-4 py-3.5 transition-colors",
                                selected ? "bg-bone-2" : "hover:bg-bone-2/60",
                              )}
                            >
                              <div className="flex items-start justify-between gap-3">
                                <div className="min-w-0 flex-1 space-y-1">
                                  <div className="flex flex-wrap items-center gap-2">
                                    <p className="truncate text-[13.5px] font-medium text-ink">
                                      {goal.title}
                                    </p>
                                    <StatusBadge status={goal.status ?? "TODO"} />
                                  </div>
                                  {goal.description ? (
                                    <p className="line-clamp-2 text-[12px] text-muted">
                                      {goal.description}
                                    </p>
                                  ) : null}
                                  <p className="num text-[12px] text-white/55">
                                    Échéance : {formatDate(goal.deadline)}
                                  </p>
                                </div>
                                <div
                                  className="flex shrink-0 items-center gap-1"
                                  onClick={(event) => event.stopPropagation()}
                                >
                                  {!done ? (
                                    <IconButton
                                      label="Marquer comme terminé"
                                      className="hover:text-sage"
                                      onClick={() => completeGoal(goal)}
                                    >
                                      <CheckCircle2 className="size-3.5" strokeWidth={1.5} />
                                    </IconButton>
                                  ) : null}
                                  <IconButton
                                    label="Modifier l'objectif"
                                    onClick={() => openGoalEdit(goal)}
                                  >
                                    <Pencil className="size-3.5" strokeWidth={1.5} />
                                  </IconButton>
                                  <IconButton
                                    label="Supprimer l'objectif"
                                    className="hover:text-vermilion"
                                    onClick={() => setDeletingGoal(goal)}
                                  >
                                    <Trash className="size-3.5" strokeWidth={1.5} />
                                  </IconButton>
                                </div>
                              </div>
                            </li>
                          );
                        })}
                      </ul>
                    )}
                  </Panel>
                </div>

                <div className="col-span-12 lg:col-span-6">
                  <Panel
                    label="Exécution"
                    title={activeGoal ? `Tâches · ${activeGoal.title}` : "Tâches"}
                    action={
                      activeGoal ? (
                        <Button size="sm" onClick={openTaskCreate}>
                          <Plus className="size-3.5" strokeWidth={1.5} />
                          Nouvelle tâche
                        </Button>
                      ) : null
                    }
                  >
                    {!activeGoal ? (
                      <EmptyState
                        className="border-0"
                        icon={<CheckCircle2 className="size-6" strokeWidth={1.25} />}
                        title="Sélectionnez un objectif"
                        description="Cliquez sur un objectif à gauche pour afficher et gérer ses tâches."
                      />
                    ) : (
                      <>
                        {taskList.length > 0 ? (
                          <div className="border-b border-line px-4 py-3">
                            <div className="mb-1.5 flex items-center justify-between text-[12px] font-medium text-white/60">
                              <span>Progression</span>
                              <span>
                                {completedTasksCount} / {taskList.length}
                              </span>
                            </div>
                            <Meter value={completedTasksCount} max={taskList.length} />
                          </div>
                        ) : null}

                        {tasks.error ? (
                          <div className="p-4">
                            <ErrorState
                              message={messageFrom(tasks.error)}
                              onRetry={() => tasks.mutate()}
                            />
                          </div>
                        ) : tasks.isLoading ? (
                          <div className="space-y-3 p-4">
                            <Skeleton className="h-12 w-full" />
                            <Skeleton className="h-12 w-full" />
                          </div>
                        ) : taskList.length === 0 ? (
                          <EmptyState
                            className="border-0"
                            icon={<CheckCircle2 className="size-6" strokeWidth={1.25} />}
                            title="Aucune tâche pour cet objectif"
                            description="Ajoutez des actions concrètes avec date d'échéance."
                            action={
                              <Button size="sm" variant="outline" onClick={openTaskCreate}>
                                Ajouter une tâche
                              </Button>
                            }
                          />
                        ) : (
                          <ul className="divide-y divide-line">
                            {taskList.map((task) => {
                              const done = task.status === "COMPLETED";
                              return (
                                <li key={task.id} className="px-4 py-3.5">
                                  <div className="flex items-start justify-between gap-3">
                                    <div className="min-w-0 flex-1 space-y-1">
                                      <div className="flex flex-wrap items-center gap-2">
                                        <p
                                          className={cn(
                                            "truncate text-[13.5px] font-medium",
                                            done ? "text-muted line-through" : "text-ink",
                                          )}
                                        >
                                          {task.title}
                                        </p>
                                        <StatusBadge status={task.status ?? "TODO"} />
                                      </div>
                                      {task.description ? (
                                        <p className="line-clamp-2 text-[12px] text-muted">
                                          {task.description}
                                        </p>
                                      ) : null}
                                      <p className="num text-[12px] text-white/55">
                                        Échéance : {formatDate(task.dueDate)}
                                      </p>
                                    </div>
                                    <div className="flex shrink-0 items-center gap-1">
                                      {!done ? (
                                        <IconButton
                                          label="Marquer comme terminée"
                                          className="hover:text-sage"
                                          onClick={() => completeTask(task)}
                                        >
                                          <CheckCircle2 className="size-3.5" strokeWidth={1.5} />
                                        </IconButton>
                                      ) : null}
                                      <IconButton
                                        label="Modifier la tâche"
                                        onClick={() => openTaskEdit(task)}
                                      >
                                        <Pencil className="size-3.5" strokeWidth={1.5} />
                                      </IconButton>
                                      <IconButton
                                        label="Supprimer la tâche"
                                        className="hover:text-vermilion"
                                        onClick={() => setDeletingTask(task)}
                                      >
                                        <Trash className="size-3.5" strokeWidth={1.5} />
                                      </IconButton>
                                    </div>
                                  </div>
                                </li>
                              );
                            })}
                          </ul>
                        )}
                      </>
                    )}
                  </Panel>
                </div>
              </div>
            </TabsContent>
          </Tabs>
        </div>
      ) : null}

      {/* Project Dialog */}
      <Dialog open={projectOpen} onOpenChange={setProjectOpen}>
        <DialogContent
          title={editingProject ? "Modifier le projet" : "Nouveau projet"}
          description="Renseignez les informations principales du projet startup."
          className="max-w-lg"
        >
          <div className="space-y-4">
            <FormError message={projectError} />
            <Field label="Nom du projet" htmlFor="project-name" required>
              <Input
                id="project-name"
                value={projectForm.name}
                onChange={(event) =>
                  setProjectForm((prev) => ({ ...prev, name: event.target.value }))
                }
                placeholder="ex. Carthage Craft Marketplace"
              />
            </Field>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Catégorie" htmlFor="project-category">
                <Input
                  id="project-category"
                  value={projectForm.category}
                  onChange={(event) =>
                    setProjectForm((prev) => ({ ...prev, category: event.target.value }))
                  }
                  placeholder="ex. E-commerce, GreenTech"
                />
              </Field>
              <Field label="Statut">
                <SelectField
                  value={projectForm.status}
                  onValueChange={(value) =>
                    setProjectForm((prev) => ({
                      ...prev,
                      status: normalizeProjectStatus(value),
                    }))
                  }
                  options={PROJECT_STATUS_OPTIONS}
                />
              </Field>
            </div>
            <Field label="Description" htmlFor="project-description">
              <Textarea
                id="project-description"
                value={projectForm.description}
                onChange={(event) =>
                  setProjectForm((prev) => ({ ...prev, description: event.target.value }))
                }
                placeholder="Vision produit, proposition de valeur, périmètre…"
              />
            </Field>
          </div>
          <DialogFooter>
            <Button variant="ghost" onClick={() => setProjectOpen(false)} disabled={savingProject}>
              Annuler
            </Button>
            <Button onClick={saveProject} loading={savingProject}>
              {editingProject ? "Enregistrer" : "Créer"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Idea Dialog */}
      <Dialog open={ideaOpen} onOpenChange={setIdeaOpen}>
        <DialogContent
          title={editingIdea ? "Modifier l'idée" : "Nouvelle idée"}
          description="Documentez une opportunité ou hypothèse produit pour ce projet."
          className="max-w-lg"
        >
          <div className="space-y-4">
            <FormError message={ideaError} />
            <Field label="Titre" htmlFor="idea-title" required>
              <Input
                id="idea-title"
                value={ideaForm.title}
                onChange={(event) => setIdeaForm((prev) => ({ ...prev, title: event.target.value }))}
                placeholder="ex. Livraison éco-responsable express"
              />
            </Field>
            <Field label="Marché cible" htmlFor="idea-market">
              <Input
                id="idea-market"
                value={ideaForm.targetMarket}
                onChange={(event) =>
                  setIdeaForm((prev) => ({ ...prev, targetMarket: event.target.value }))
                }
                placeholder="ex. Artisans et PME urbaines en Tunisie"
              />
            </Field>
            <Field label="Problème résolu" htmlFor="idea-problem">
              <Textarea
                id="idea-problem"
                value={ideaForm.problemSolved}
                onChange={(event) =>
                  setIdeaForm((prev) => ({ ...prev, problemSolved: event.target.value }))
                }
                placeholder="Quel point de douleur cette idée supprime-t-elle ?"
              />
            </Field>
            <Field label="Description" htmlFor="idea-description">
              <Textarea
                id="idea-description"
                value={ideaForm.description}
                onChange={(event) =>
                  setIdeaForm((prev) => ({ ...prev, description: event.target.value }))
                }
                placeholder="Détails complémentaires…"
              />
            </Field>
          </div>
          <DialogFooter>
            <Button variant="ghost" onClick={() => setIdeaOpen(false)} disabled={savingIdea}>
              Annuler
            </Button>
            <Button onClick={saveIdea} loading={savingIdea}>
              {editingIdea ? "Enregistrer" : "Ajouter"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Plan Dialog */}
      <Dialog open={planOpen} onOpenChange={setPlanOpen}>
        <DialogContent
          title={plan.data ? "Modifier le business plan" : "Créer le business plan"}
          description="Posez les bases stratégiques et financières du projet."
          className="max-w-lg"
        >
          <div className="space-y-4">
            <FormError message={planError} />
            <Field label="Objectifs stratégiques" htmlFor="plan-objectives" required>
              <Textarea
                id="plan-objectives"
                value={planForm.objectives}
                onChange={(event) =>
                  setPlanForm((prev) => ({ ...prev, objectives: event.target.value }))
                }
                placeholder="ex. Atteindre 500 marchands actifs la première année"
              />
            </Field>
            <Field label="Audience cible" htmlFor="plan-audience">
              <Input
                id="plan-audience"
                value={planForm.targetAudience}
                onChange={(event) =>
                  setPlanForm((prev) => ({ ...prev, targetAudience: event.target.value }))
                }
                placeholder="ex. PME retail 5–50 employés"
              />
            </Field>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Modèle de revenus" htmlFor="plan-revenue">
                <Input
                  id="plan-revenue"
                  value={planForm.revenueModel}
                  onChange={(event) =>
                    setPlanForm((prev) => ({ ...prev, revenueModel: event.target.value }))
                  }
                  placeholder="ex. Abonnement SaaS + commission"
                />
              </Field>
              <Field label="Budget estimé (TND)" htmlFor="plan-budget">
                <Input
                  id="plan-budget"
                  type="number"
                  min="0"
                  step="0.01"
                  value={planForm.estimatedBudget}
                  onChange={(event) =>
                    setPlanForm((prev) => ({ ...prev, estimatedBudget: event.target.value }))
                  }
                  placeholder="ex. 45000"
                />
              </Field>
            </div>
          </div>
          <DialogFooter>
            <Button variant="ghost" onClick={() => setPlanOpen(false)} disabled={savingPlan}>
              Annuler
            </Button>
            <Button onClick={savePlan} loading={savingPlan}>
              Enregistrer
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Goal Dialog */}
      <Dialog open={goalOpen} onOpenChange={setGoalOpen}>
        <DialogContent
          title={editingGoal ? "Modifier l'objectif" : "Nouvel objectif"}
          description="Définissez un jalon mesurable et une échéance."
          className="max-w-lg"
        >
          <div className="space-y-4">
            <FormError message={goalError} />
            <Field label="Titre" htmlFor="goal-title" required>
              <Input
                id="goal-title"
                value={goalForm.title}
                onChange={(event) => setGoalForm((prev) => ({ ...prev, title: event.target.value }))}
                placeholder="ex. Lancer le MVP"
              />
            </Field>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Échéance" htmlFor="goal-deadline">
                <Input
                  id="goal-deadline"
                  type="date"
                  value={goalForm.deadline}
                  onChange={(event) =>
                    setGoalForm((prev) => ({ ...prev, deadline: event.target.value }))
                  }
                />
              </Field>
              <Field label="Statut">
                <SelectField
                  value={goalForm.status}
                  onValueChange={(value) =>
                    setGoalForm((prev) => ({
                      ...prev,
                      status: normalizeGoalTaskStatus(value),
                    }))
                  }
                  options={GOAL_TASK_STATUS_OPTIONS}
                />
              </Field>
            </div>
            <Field label="Description" htmlFor="goal-description">
              <Textarea
                id="goal-description"
                value={goalForm.description}
                onChange={(event) =>
                  setGoalForm((prev) => ({ ...prev, description: event.target.value }))
                }
                placeholder="Critères de réussite…"
              />
            </Field>
          </div>
          <DialogFooter>
            <Button variant="ghost" onClick={() => setGoalOpen(false)} disabled={savingGoal}>
              Annuler
            </Button>
            <Button onClick={saveGoal} loading={savingGoal}>
              {editingGoal ? "Enregistrer" : "Ajouter"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Task Dialog */}
      <Dialog open={taskOpen} onOpenChange={setTaskOpen}>
        <DialogContent
          title={editingTask ? "Modifier la tâche" : "Nouvelle tâche"}
          description="Ajoutez une action rattachée à l'objectif sélectionné."
          className="max-w-lg"
        >
          <div className="space-y-4">
            <FormError message={taskError} />
            <Field label="Titre" htmlFor="task-title" required>
              <Input
                id="task-title"
                value={taskForm.title}
                onChange={(event) => setTaskForm((prev) => ({ ...prev, title: event.target.value }))}
                placeholder="ex. Configurer le paiement mobile"
              />
            </Field>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <Field label="Échéance" htmlFor="task-due">
                <Input
                  id="task-due"
                  type="date"
                  value={taskForm.dueDate}
                  onChange={(event) =>
                    setTaskForm((prev) => ({ ...prev, dueDate: event.target.value }))
                  }
                />
              </Field>
              <Field label="Statut">
                <SelectField
                  value={taskForm.status}
                  onValueChange={(value) =>
                    setTaskForm((prev) => ({
                      ...prev,
                      status: normalizeGoalTaskStatus(value),
                    }))
                  }
                  options={GOAL_TASK_STATUS_OPTIONS}
                />
              </Field>
            </div>
            <Field label="Description" htmlFor="task-description">
              <Textarea
                id="task-description"
                value={taskForm.description}
                onChange={(event) =>
                  setTaskForm((prev) => ({ ...prev, description: event.target.value }))
                }
                placeholder="Notes d'exécution…"
              />
            </Field>
          </div>
          <DialogFooter>
            <Button variant="ghost" onClick={() => setTaskOpen(false)} disabled={savingTask}>
              Annuler
            </Button>
            <Button onClick={saveTask} loading={savingTask}>
              {editingTask ? "Enregistrer" : "Ajouter"}
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

      {/* Delete Confirmations */}
      <ConfirmDialog
        open={Boolean(deletingProject)}
        onOpenChange={(open) => {
          if (!open) setDeletingProject(null);
        }}
        title="Supprimer ce projet ?"
        description={`Le projet « ${deletingProject?.name ?? ""} » ainsi que ses idées, son business plan, ses objectifs et ses tâches seront supprimés.`}
        confirmLabel="Supprimer"
        onConfirm={removeProject}
      />
      <ConfirmDialog
        open={Boolean(deletingIdea)}
        onOpenChange={(open) => {
          if (!open) setDeletingIdea(null);
        }}
        title="Supprimer cette idée ?"
        description={`L'idée « ${deletingIdea?.title ?? ""} » sera définitivement supprimée.`}
        confirmLabel="Supprimer"
        onConfirm={removeIdea}
      />
      <ConfirmDialog
        open={deletingPlan}
        onOpenChange={setDeletingPlan}
        title="Supprimer le business plan ?"
        description="Le business plan associé au projet actif sera définitivement supprimé."
        confirmLabel="Supprimer"
        onConfirm={removePlan}
      />
      <ConfirmDialog
        open={Boolean(deletingGoal)}
        onOpenChange={(open) => {
          if (!open) setDeletingGoal(null);
        }}
        title="Supprimer cet objectif ?"
        description={`L'objectif « ${deletingGoal?.title ?? ""} » et toutes ses tâches associées seront supprimés.`}
        confirmLabel="Supprimer"
        onConfirm={removeGoal}
      />
      <ConfirmDialog
        open={Boolean(deletingTask)}
        onOpenChange={(open) => {
          if (!open) setDeletingTask(null);
        }}
        title="Supprimer cette tâche ?"
        description={`La tâche « ${deletingTask?.title ?? ""} » sera définitivement supprimée.`}
        confirmLabel="Supprimer"
        onConfirm={removeTask}
      />
    </div>
  );
}
