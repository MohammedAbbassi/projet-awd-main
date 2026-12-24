"use client";

import { useEffect } from "react";
import { usePathname, useRouter } from "next/navigation";
import { AppShell } from "@/components/app/shell";
import { Logo } from "@/components/brand";
import { useAuth } from "@/lib/auth";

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
  return <AppShell>{children}</AppShell>;
}
