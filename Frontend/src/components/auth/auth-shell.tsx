import Link from "next/link";
import type { ReactNode } from "react";
import { ArrowLeft, CheckCircle2 } from "lucide-react";
import { LogoLink } from "@/components/brand";

const HIGHLIGHTS = [
  "Boutique en ligne prête en quelques minutes",
  "Identité visuelle et palettes inspirées du Maghreb",
  "Commandes, livraisons et stocks synchronisés",
  "Campagnes sociales et calendrier marketing intégrés",
  "Assistant intelligent pour vos textes et fiches produit",
];

export function AuthShell({
  title,
  description,
  children,
  footer,
}: {
  eyebrow?: string;
  title: ReactNode;
  description: string;
  children: ReactNode;
  footer?: ReactNode;
}) {
  return (
    <div className="relative min-h-dvh overflow-hidden bg-[#060908] text-white">
      <div
        aria-hidden
        className="pointer-events-none absolute -left-32 top-1/4 size-[540px] rounded-full bg-[radial-gradient(circle,rgba(0,128,96,0.22),transparent_68%)] blur-3xl"
      />
      <div
        aria-hidden
        className="pointer-events-none absolute -right-24 bottom-0 size-[460px] rounded-full bg-[radial-gradient(circle,rgba(52,211,153,0.12),transparent_70%)] blur-3xl"
      />

      <header className="relative mx-auto flex h-20 w-full max-w-[1320px] items-center justify-between px-5 sm:px-8">
        <LogoLink inverted />
        <Link
          href="/"
          className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/[0.06] px-4 py-2 text-[13px] font-medium text-white/85 backdrop-blur-md transition-colors hover:border-white/40 hover:bg-white/[0.12] hover:text-white"
        >
          <ArrowLeft className="size-3.5" strokeWidth={1.8} />
          Retour
        </Link>
      </header>

      <main className="relative mx-auto grid w-full max-w-[1320px] grid-cols-12 items-center gap-y-10 px-5 pb-16 pt-6 sm:px-8 lg:min-h-[calc(100dvh-5rem)] lg:gap-x-14 lg:pb-20 lg:pt-0">
        <div className="hidden lg:col-span-5 lg:block">
          <h2 className="display-xl text-white">
            Votre boutique commence ici.
          </h2>
          <p className="mt-5 max-w-[42ch] text-[16px] leading-relaxed text-white/70">
            Rejoignez les créateurs et marchands qui gèrent leur marque, leurs ventes et leurs
            campagnes depuis MarketLab.
          </p>

          <ul className="mt-10 space-y-3.5 border-t border-white/12 pt-7">
            {HIGHLIGHTS.map((item) => (
              <li key={item} className="flex items-start gap-3 text-[14px] text-white/80">
                <CheckCircle2
                  className="mt-0.5 size-4 shrink-0 text-[#34d399]"
                  strokeWidth={1.9}
                />
                <span>{item}</span>
              </li>
            ))}
          </ul>

          <p className="mt-10 text-[12.5px] text-white/45">
            Tunisie · Algérie · Maroc
          </p>
        </div>

        <div className="col-span-12 lg:col-span-7">
          <div className="glass-dark mx-auto w-full max-w-[520px] rounded-3xl p-6 sm:p-9 lg:ml-auto lg:mr-0">
            <div className="mb-7">
              <h1 className="font-display text-[32px] font-semibold leading-tight tracking-[-0.03em] text-white">
                {title}
              </h1>
              <p className="mt-2 text-[14.5px] leading-relaxed text-white/65">
                {description}
              </p>
            </div>
            {children}
            {footer ? <div className="mt-7 border-t border-white/12 pt-5">{footer}</div> : null}
          </div>
        </div>
      </main>
    </div>
  );
}
