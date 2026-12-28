"use client";

import * as React from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { ArrowRight, Eye, EyeOff, KeyRound, Mail } from "lucide-react";
import { AuthShell } from "@/components/auth/auth-shell";
import { useAuth } from "@/lib/auth";
import { messageFrom } from "@/lib/api";

const schema = z.object({
  email: z.string().min(1, "L'adresse email est obligatoire.").email("Format d'email invalide."),
  password: z.string().min(6, "Le mot de passe doit contenir au moins 6 caractères."),
});

type Values = z.infer<typeof schema>;

const DEMOS = [
  { email: "demo@marketlab.tn", password: "demo1234", role: "Démo instantanée" },
  { email: "seller@esprit.tn", password: "password123", role: "Vendeur" },
  { email: "beginner@esprit.tn", password: "password123", role: "Débutant" },
  { email: "admin@esprit.tn", password: "admin123", role: "Admin" },
];

const inputClass =
  "h-11 w-full rounded-xl border border-white/15 bg-white/[0.06] px-3.5 text-[14px] text-white placeholder:text-white/35 transition-colors focus:border-[#34d399] focus:bg-white/[0.1] focus:outline-none";

export default function LoginPage() {
  const router = useRouter();
  const { login, session, ready } = useAuth();
  const [serverError, setServerError] = React.useState<string | null>(null);
  const [expired, setExpired] = React.useState(false);
  const [showPassword, setShowPassword] = React.useState(false);

  const {
    register,
    handleSubmit,
    setError,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<Values>({ defaultValues: { email: "", password: "" } });

  React.useEffect(() => {
    const params = new URLSearchParams(window.location.search);
    setExpired(params.get("expired") === "1");
  }, []);

  React.useEffect(() => {
    if (ready && session) router.replace("/app");
  }, [ready, session, router]);

  async function onSubmit(values: Values) {
    const parsed = schema.safeParse(values);
    if (!parsed.success) {
      for (const issue of parsed.error.issues) {
        const field = issue.path[0];
        if (field === "email" || field === "password") {
          setError(field, { message: issue.message });
        }
      }
      return;
    }
    setServerError(null);
    try {
      await login(parsed.data);
    } catch (error) {
      setServerError(messageFrom(error));
    }
  }

  return (
    <AuthShell
      title="Connexion"
      description="Accédez à votre boutique, vos commandes et vos campagnes."
      footer={
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-[13px] text-white/60">Pas encore de boutique ?</p>
          <Link
            href="/register"
            className="inline-flex items-center gap-1.5 text-[13px] font-semibold text-[#6ee7b7] transition-colors hover:text-white"
          >
            Créer un compte
            <ArrowRight className="size-3.5" strokeWidth={2} />
          </Link>
        </div>
      }
    >
      {expired ? (
        <div className="mb-5 rounded-xl border border-amber-400/30 bg-amber-400/10 px-4 py-3 text-[13px] leading-relaxed text-amber-100">
          Votre session a expiré. Reconnectez-vous pour reprendre où vous étiez.
        </div>
      ) : null}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <div className="space-y-2">
          <label htmlFor="email" className="block text-[13px] font-medium text-white/85">
            Adresse email <span className="text-[#34d399]">*</span>
          </label>
          <div className="relative">
            <Mail
              className="pointer-events-none absolute left-3.5 top-1/2 size-4 -translate-y-1/2 text-white/40"
              strokeWidth={1.6}
            />
            <input
              id="email"
              type="email"
              autoComplete="email"
              placeholder="vous@boutique.tn"
              className={`${inputClass} pl-10`}
              aria-invalid={Boolean(errors.email)}
              {...register("email")}
            />
          </div>
          {errors.email?.message ? (
            <p role="alert" className="text-[12px] text-red-300">
              {errors.email.message}
            </p>
          ) : null}
        </div>

        <div className="space-y-2">
          <label htmlFor="password" className="block text-[13px] font-medium text-white/85">
            Mot de passe <span className="text-[#34d399]">*</span>
          </label>
          <div className="relative">
            <KeyRound
              className="pointer-events-none absolute left-3.5 top-1/2 size-4 -translate-y-1/2 text-white/40"
              strokeWidth={1.6}
            />
            <input
              id="password"
              type={showPassword ? "text" : "password"}
              autoComplete="current-password"
              placeholder="••••••••"
              className={`${inputClass} pl-10 pr-11`}
              aria-invalid={Boolean(errors.password)}
              {...register("password")}
            />
            <button
              type="button"
              onClick={() => setShowPassword((value) => !value)}
              aria-label={showPassword ? "Masquer le mot de passe" : "Afficher le mot de passe"}
              className="absolute right-2.5 top-1/2 flex size-7 -translate-y-1/2 items-center justify-center rounded-md text-white/45 transition-colors hover:bg-white/10 hover:text-white"
            >
              {showPassword ? (
                <EyeOff className="size-4" strokeWidth={1.6} />
              ) : (
                <Eye className="size-4" strokeWidth={1.6} />
              )}
            </button>
          </div>
          {errors.password?.message ? (
            <p role="alert" className="text-[12px] text-red-300">
              {errors.password.message}
            </p>
          ) : null}
        </div>

        {serverError ? (
          <div
            role="alert"
            className="rounded-xl border border-red-400/35 bg-red-500/10 px-4 py-2.5 text-[12.5px] leading-relaxed text-red-200"
          >
            {serverError}
          </div>
        ) : null}

        <button
          type="submit"
          disabled={isSubmitting}
          className="mt-2 inline-flex h-12 w-full items-center justify-center gap-2 rounded-full bg-white text-[14px] font-semibold text-[#060908] shadow-[0_10px_30px_-8px_rgba(255,255,255,0.28)] transition-all hover:bg-[#e8f5f0] disabled:opacity-55"
        >
          {isSubmitting ? (
            <span
              aria-hidden
              className="size-4 animate-spin rounded-full border-2 border-[#060908] border-t-transparent"
            />
          ) : null}
          Se connecter
          <ArrowRight className="size-4" strokeWidth={2.1} />
        </button>
      </form>

      <div className="mt-7 overflow-hidden rounded-2xl border border-white/12 bg-white/[0.03]">
        <div className="flex items-center justify-between border-b border-white/10 px-4 py-2.5 text-[11.5px] text-white/60">
          <span className="font-medium">Comptes d&apos;essai</span>
          <span>Cliquer pour remplir</span>
        </div>
        <ul className="divide-y divide-white/[0.08]">
          {DEMOS.map((demo) => (
            <li key={demo.email}>
              <button
                type="button"
                onClick={() => {
                  setValue("email", demo.email, { shouldValidate: true });
                  setValue("password", demo.password, { shouldValidate: true });
                  setServerError(null);
                }}
                className="flex w-full items-center justify-between gap-3 px-4 py-2.5 text-left transition-colors hover:bg-white/[0.06]"
              >
                <span>
                  <span className="block text-[12.5px] font-medium text-white">{demo.email}</span>
                  <span className="block text-[11.5px] text-white/50">{demo.password}</span>
                </span>
                <span className="rounded-full bg-[#008060]/30 px-2.5 py-0.5 text-[11px] font-medium text-[#6ee7b7]">
                  {demo.role}
                </span>
              </button>
            </li>
          ))}
        </ul>
      </div>
    </AuthShell>
  );
}
