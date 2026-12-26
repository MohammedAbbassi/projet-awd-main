"use client";

import { useEffect } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { ShieldAlert } from "lucide-react";
import { AppShell } from "@/components/app/shell";
import { Logo } from "@/components/brand";
import { Button } from "@/components/ui/button";
import { useAuth } from "@/lib/auth";
import { canAccessPath, workspaceLabel } from "@/lib/roles";

function BootScreen() {
  return (
    <div className="app-theme flex min-h-dvh flex-col items-center justify-center gap-6 bg-[#060908] text-white">
      <Logo inverted />
      <div className="flex items-center gap-3">
        <span className="size-1.5 animate-pulse rounded-full bg-[#34d399]" />
        <span className="text-[12px] font-medium text-white/60">
          Chargement de votre espace...
        </span>
      </div>
      <div className="h-[2px] w-44 overflow-hidden rounded-full bg-white/10">
        <div className="h-full w-1/3 animate-[marquee-x_1.4s_linear_infinite] rounded-full bg-[#34d399]" />
      </div>
    </div>
  );
}

export default function AppLayout({ children }: { children: React.ReactNode }) {
  const { session, ready } = useAuth();
  const router = useRouter();
  const pathname = usePathname();

  useEffect(() => {
    if (!ready || session) return;
    const next = pathname && pathname.startsWith("/app") ? pathname : "/app";
    router.replace(`/login?next=${encodeURIComponent(next)}`);
  }, [ready, session, pathname, router]);

  if (!ready || !session) return <BootScreen />;

  const roles = session.roles ?? [];
  if (pathname && !canAccessPath(roles, pathname)) {
    return (
      <div className="app-theme flex min-h-dvh items-center justify-center bg-[#060908] px-6 text-white">
        <div className="w-full max-w-md rounded-3xl border border-white/12 bg-[#0f1715]/80 p-8 text-center shadow-[0_24px_60px_-24px_rgba(0,0,0,0.8)] backdrop-blur-xl">
          <div className="mx-auto flex size-12 items-center justify-center rounded-2xl bg-red-500/10 text-red-300">
            <ShieldAlert className="size-6" strokeWidth={1.6} />
          </div>
          <h1 className="mt-5 font-display text-[22px] font-semibold leading-tight text-white">
            Accès réservé
          </h1>
          <p className="mt-2 text-[13px] leading-relaxed text-white/60">
            Votre espace <span className="font-medium text-white">{workspaceLabel(roles)}</span>{" "}
            ne dispose pas des autorisations nécessaires pour ouvrir cette page. Revenez au
            tableau de bord ou demandez une élévation de rôle à un administrateur.
          </p>
          <div className="mt-6 flex flex-wrap items-center justify-center gap-2">
            <Button asChild>
              <Link href="/app">Retour au tableau de bord</Link>
            </Button>
            <Button asChild variant="outline">
              <Link href="/app/settings">Voir mes rôles</Link>
            </Button>
          </div>
        </div>
      </div>
    );
  }

  return <AppShell>{children}</AppShell>;
}
