"use client";

import * as React from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { ArrowRight, Menu, X } from "lucide-react";
import { LogoLink } from "@/components/brand";
import { cn } from "@/lib/utils";

const LINKS = [
  { href: "/solutions", label: "Solutions" },
  { href: "/tarifs", label: "Tarifs" },
  { href: "/communaute", label: "Communauté" },
  { href: "/a-propos", label: "À propos" },
];

export function SiteNav() {
  const pathname = usePathname();
  const [scrolled, setScrolled] = React.useState(false);
  const [open, setOpen] = React.useState(false);

  React.useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 20);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  React.useEffect(() => {
    if (!open) return;
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") setOpen(false);
    };
    document.documentElement.style.overflow = "hidden";
    window.addEventListener("keydown", onKey);
    return () => {
      document.documentElement.style.overflow = "";
      window.removeEventListener("keydown", onKey);
    };
  }, [open]);

  return (
    <>
      <header
        className={cn(
          "fixed inset-x-0 top-0 z-50 transition-all duration-300",
          scrolled ? "px-3 pt-3 sm:px-6" : "px-0 pt-0",
        )}
      >
        <div
          className={cn(
            "relative mx-auto flex w-full items-center justify-between text-white transition-all duration-300",
            scrolled
              ? "h-14 max-w-[1180px] rounded-full border border-white/18 bg-[#0b1210]/82 px-4 shadow-[0_18px_48px_-16px_rgba(0,0,0,0.65),inset_0_1px_0_rgba(255,255,255,0.14)] backdrop-blur-xl sm:px-6"
              : "h-16 max-w-[1320px] border-b border-white/10 bg-[#060908]/85 px-5 backdrop-blur-md sm:px-8",
          )}
        >
          <LogoLink inverted />

          <nav
            aria-label="Navigation principale"
            className="hidden items-center gap-1 rounded-full border border-white/12 bg-white/[0.05] p-1 backdrop-blur-md lg:flex"
          >
            {LINKS.map((link) => {
              const active = pathname === link.href || pathname.startsWith(`${link.href}/`);
              return (
                <Link
                  key={link.href}
                  href={link.href}
                  className={cn(
                    "rounded-full px-4 py-1.5 text-[13px] font-medium transition-all duration-200",
                    active
                      ? "bg-white/20 text-white shadow-[inset_0_1px_0_rgba(255,255,255,0.22)]"
                      : "text-white/75 hover:bg-white/[0.08] hover:text-white",
                  )}
                >
                  {link.label}
                </Link>
              );
            })}
          </nav>

          <div className="hidden items-center gap-3 lg:flex">
            <Link
              href="/login"
              className="rounded-full px-4 py-2 text-[13px] font-medium text-white/90 transition-colors hover:bg-white/10 hover:text-white"
            >
              Se connecter
            </Link>
            <Link
              href="/register"
              className="inline-flex h-10 items-center gap-2 rounded-full bg-white px-5 text-[13px] font-semibold text-[#060908] shadow-[0_6px_20px_-6px_rgba(255,255,255,0.3)] transition-all hover:bg-[#e8f5f0]"
            >
              Démarrer
              <ArrowRight className="size-3.5" strokeWidth={2.1} />
            </Link>
          </div>

          <button
            type="button"
            onClick={() => setOpen(true)}
            aria-label="Ouvrir le menu"
            className="flex size-9 items-center justify-center rounded-full border border-white/25 bg-white/[0.08] text-white backdrop-blur-md lg:hidden"
          >
            <Menu className="size-4" strokeWidth={1.7} />
          </button>
        </div>
      </header>

      {open ? (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Menu"
          className="fixed inset-0 z-[90] flex flex-col bg-[#060908]/95 text-white backdrop-blur-2xl lg:hidden"
        >
          <div className="flex h-16 items-center justify-between border-b border-white/10 px-5">
            <LogoLink inverted />
            <button
              type="button"
              onClick={() => setOpen(false)}
              aria-label="Fermer le menu"
              className="flex size-9 items-center justify-center rounded-full border border-white/25 bg-white/[0.08] text-white"
            >
              <X className="size-4" strokeWidth={1.7} />
            </button>
          </div>
          <nav className="flex flex-1 flex-col justify-between px-5 py-8">
            <ul className="divide-y divide-white/10 border-y border-white/10">
              {LINKS.map((link) => {
                const active = pathname === link.href;
                return (
                  <li key={link.href}>
                    <Link
                      href={link.href}
                      onClick={() => setOpen(false)}
                      className={cn(
                        "flex items-center justify-between py-4 text-[18px] font-semibold",
                        active ? "text-[#6ee7b7]" : "text-white",
                      )}
                    >
                      {link.label}
                      <ArrowRight className="size-4 text-white/55" strokeWidth={1.7} />
                    </Link>
                  </li>
                );
              })}
            </ul>
            <div className="space-y-3 pt-8">
              <Link
                href="/register"
                onClick={() => setOpen(false)}
                className="flex h-12 w-full items-center justify-center rounded-full bg-white text-[14px] font-semibold text-[#060908]"
              >
                Créer ma boutique
              </Link>
              <Link
                href="/login"
                onClick={() => setOpen(false)}
                className="flex h-12 w-full items-center justify-center rounded-full border border-white/30 bg-white/[0.08] text-[14px] font-medium text-white backdrop-blur-md"
              >
                Se connecter
              </Link>
            </div>
          </nav>
        </div>
      ) : null}
    </>
  );
}
