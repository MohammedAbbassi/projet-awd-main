"use client";

import * as React from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { ArrowRight, Eye, EyeOff, KeyRound, Mail, Phone, UserRound } from "lucide-react";
import { AuthShell } from "@/components/auth/auth-shell";
import { useAuth } from "@/lib/auth";
import { messageFrom } from "@/lib/api";

const schema = z
  .object({
    firstName: z.string().min(1, "Le prénom est obligatoire."),
    lastName: z.string().min(1, "Le nom est obligatoire."),
    email: z.string().min(1, "L'adresse email est obligatoire.").email("Format d'email invalide."),
    phone: z
      .string()
      .optional()
      .refine((value) => !value || value.trim().length >= 6, "Numéro trop court."),
    password: z.string().min(6, "Le mot de passe doit contenir au moins 6 caractères."),
    confirm: z.string().min(6, "Confirmez le mot de passe."),
    role: z.enum(["ROLE_SELLER", "ROLE_USER"]),
  })
  .refine((values) => values.password === values.confirm, {
    path: ["confirm"],
    message: "Les deux mots de passe ne correspondent pas.",
  });

type Values = z.infer<typeof schema>;

const inputClass =
  "h-11 w-full rounded-xl border border-white/15 bg-white/[0.06] px-3.5 text-[14px] text-white placeholder:text-white/35 transition-colors focus:border-[#34d399] focus:bg-white/[0.1] focus:outline-none";

export default function RegisterPage() {
  const router = useRouter();
  const { register: createAccount, session, ready } = useAuth();
  const [serverError, setServerError] = React.useState<string | null>(null);
  const [showPassword, setShowPassword] = React.useState(false);

  const {
    register,
    handleSubmit,
    setError,
    watch,
    formState: { errors, isSubmitting },
  } = useForm<Values>({
    defaultValues: {
      firstName: "",
      lastName: "",
      email: "",
      phone: "",
      password: "",
      confirm: "",
      role: "ROLE_SELLER",
    },
  });

  const role = watch("role");

  React.useEffect(() => {
    if (ready && session) router.replace("/app");
  }, [ready, session, router]);

  async function onSubmit(values: Values) {
    const parsed = schema.safeParse(values);
    if (!parsed.success) {
      for (const issue of parsed.error.issues) {
        const field = issue.path[0];
        if (
          field === "firstName" ||
          field === "lastName" ||
          field === "email" ||
          field === "phone" ||
          field === "password" ||
          field === "confirm" ||
          field === "role"
        ) {
          setError(field, { message: issue.message });
        }
      }
      return;
    }
    setServerError(null);
    try {
      await createAccount({
        email: parsed.data.email,
        password: parsed.data.password,
        firstName: parsed.data.firstName,
        lastName: parsed.data.lastName,
        phone: parsed.data.phone || undefined,
        role: parsed.data.role,
      });
    } catch (error) {
      setServerError(messageFrom(error));
    }
  }

  return (
    <AuthShell
      title="Créer votre compte"
      description="Ouvrez votre boutique et commencez à vendre en quelques instants."
      footer={
        <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <p className="text-[13px] text-white/60">Vous avez déjà un compte ?</p>
          <Link
            href="/login"
            className="inline-flex items-center gap-1.5 text-[13px] font-semibold text-[#6ee7b7] transition-colors hover:text-white"
          >
            Se connecter
            <ArrowRight className="size-3.5" strokeWidth={2} />
          </Link>
        </div>
      }
    >
      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="space-y-2">
            <label htmlFor="firstName" className="block text-[13px] font-medium text-white/85">
              Prénom <span className="text-[#34d399]">*</span>
            </label>
            <div className="relative">
              <UserRound
                className="pointer-events-none absolute left-3.5 top-1/2 size-4 -translate-y-1/2 text-white/40"
                strokeWidth={1.6}
              />
              <input
                id="firstName"
                autoComplete="given-name"
                placeholder="Yasmine"
                className={`${inputClass} pl-10`}
                {...register("firstName")}
              />
            </div>
            {errors.firstName?.message ? (
              <p role="alert" className="text-[12px] text-red-300">
                {errors.firstName.message}
              </p>
            ) : null}
          </div>

          <div className="space-y-2">
            <label htmlFor="lastName" className="block text-[13px] font-medium text-white/85">
              Nom <span className="text-[#34d399]">*</span>
            </label>
            <input
              id="lastName"
              autoComplete="family-name"
              placeholder="Ben Ali"
              className={inputClass}
              {...register("lastName")}
            />
            {errors.lastName?.message ? (
              <p role="alert" className="text-[12px] text-red-300">
                {errors.lastName.message}
              </p>
            ) : null}
          </div>
        </div>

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
          <div className="flex items-baseline justify-between">
            <label htmlFor="phone" className="block text-[13px] font-medium text-white/85">
              Téléphone
            </label>
            <span className="text-[11.5px] text-white/45">optionnel</span>
          </div>
          <div className="relative">
            <Phone
              className="pointer-events-none absolute left-3.5 top-1/2 size-4 -translate-y-1/2 text-white/40"
              strokeWidth={1.6}
            />
            <input
              id="phone"
              type="tel"
              autoComplete="tel"
              placeholder="+216 22 333 444"
              className={`${inputClass} pl-10`}
              {...register("phone")}
            />
          </div>
          {errors.phone?.message ? (
            <p role="alert" className="text-[12px] text-red-300">
              {errors.phone.message}
            </p>
          ) : null}
        </div>

        <div className="grid gap-4 sm:grid-cols-2">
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
                autoComplete="new-password"
                placeholder="6 caractères min."
                className={`${inputClass} pl-10 pr-10`}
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

          <div className="space-y-2">
            <label htmlFor="confirm" className="block text-[13px] font-medium text-white/85">
              Confirmation <span className="text-[#34d399]">*</span>
            </label>
            <input
              id="confirm"
              type={showPassword ? "text" : "password"}
              autoComplete="new-password"
              placeholder="Répétez"
              className={inputClass}
              {...register("confirm")}
            />
            {errors.confirm?.message ? (
              <p role="alert" className="text-[12px] text-red-300">
                {errors.confirm.message}
              </p>
            ) : null}
          </div>
        </div>

        <fieldset>
          <legend className="mb-2 text-[13px] font-medium text-white/85">Type de compte</legend>
          <div className="grid grid-cols-2 gap-2.5">
            {[
              { value: "ROLE_SELLER", label: "Vendeur", note: "Boutique, ventes, marketing" },
              { value: "ROLE_USER", label: "Découverte", note: "Explorer la plateforme" },
            ].map((option) => {
              const active = role === option.value;
              return (
                <label
                  key={option.value}
                  className={`cursor-pointer rounded-xl border px-4 py-3 transition-all ${
                    active
                      ? "border-[#34d399]/70 bg-[#008060]/30 text-white"
                      : "border-white/15 bg-white/[0.04] text-white/75 hover:border-white/30 hover:bg-white/[0.08]"
                  }`}
                >
                  <input type="radio" value={option.value} className="sr-only" {...register("role")} />
                  <span className="block text-[13.5px] font-semibold">{option.label}</span>
                  <span
                    className={`mt-0.5 block text-[11.5px] leading-snug ${
                      active ? "text-white/80" : "text-white/45"
                    }`}
                  >
                    {option.note}
                  </span>
                </label>
              );
            })}
          </div>
        </fieldset>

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
          Créer mon compte
          <ArrowRight className="size-4" strokeWidth={2.1} />
        </button>
      </form>
    </AuthShell>
  );
}
