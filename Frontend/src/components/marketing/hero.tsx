"use client";

import Link from "next/link";
import dynamic from "next/dynamic";
import { ArrowRight } from "lucide-react";
import { Container } from "./container";
import type { HeadsetFinish } from "./headset-scene";

const HeadsetScene = dynamic(() => import("./headset-scene"), {
  ssr: false,
  loading: () => (
    <div className="flex h-full w-full items-center justify-center">
      <div className="size-48 rounded-full bg-[radial-gradient(circle_at_35%_30%,rgba(52,211,153,0.14),transparent_68%)]" />
    </div>
  ),
});

const EMERALD_FINISH: HeadsetFinish = {
  id: "emerald",
  name: "Émeraude",
  swatch: "#0f5e4d",
  shell: "#0e5a49",
  cushion: "#182421",
  metal: "#98a8a3",
  accent: "#34d399",
};

const HIGHLIGHTS = [
  "Tunisie · Algérie · Maroc",
  "Boutique prête en minutes",
  "Commandes & stocks suivis",
  "Marketing intégré",
];

export function Hero() {
  return (
    <section className="relative overflow-hidden border-b border-white/10 bg-[#060908] pb-14 pt-24 text-white sm:pt-28 lg:pb-20 lg:pt-28">
      <div
        aria-hidden
        className="pointer-events-none absolute inset-0 bg-[radial-gradient(52%_58%_at_72%_46%,rgba(0,128,96,0.22),transparent_72%)]"
      />

      <Container className="relative max-w-[1320px]">
        <div className="grid grid-cols-12 items-center gap-y-10 lg:gap-x-8">
          <div className="col-span-12 lg:col-span-5">
            <h1 className="display-xl text-white">
              Votre boutique en ligne, sans limites.
            </h1>
            <p className="mt-5 max-w-[44ch] text-[16px] leading-[1.6] text-white/75">
              Tout ce qu&apos;il faut pour créer votre marque, vendre vos produits, suivre vos
              livraisons et attirer vos clients depuis un seul espace.
            </p>

            <div className="mt-8 flex flex-wrap items-center gap-3.5">
              <Link
                href="/register"
                className="inline-flex h-12 items-center gap-2 rounded-full bg-white px-6 text-[14px] font-semibold text-[#060908] shadow-[0_8px_28px_-8px_rgba(255,255,255,0.32)] transition-all hover:bg-[#e8f5f0]"
              >
                Créer ma boutique
                <ArrowRight className="size-4" strokeWidth={2.1} />
              </Link>
              <a
                href="#modules"
                className="inline-flex h-12 items-center rounded-full border border-white/35 bg-white/[0.1] px-6 text-[14px] font-medium text-white backdrop-blur-md transition-all hover:border-white/60 hover:bg-white/[0.16]"
              >
                Découvrir les outils
              </a>
            </div>

            <div className="mt-10 flex flex-wrap gap-x-5 gap-y-2 border-t border-white/10 pt-5 text-[12px] text-white/60">
              {HIGHLIGHTS.map((item) => (
                <span key={item} className="inline-flex items-center gap-2">
                  <span aria-hidden className="size-1.5 rounded-full bg-[#34d399]" />
                  {item}
                </span>
              ))}
            </div>
          </div>

          <div className="col-span-12 flex items-center justify-center lg:col-span-7">
            <div className="pointer-events-none relative h-[400px] w-full sm:h-[480px] lg:h-[580px]">
              <HeadsetScene finish={EMERALD_FINISH} />
            </div>
          </div>
        </div>
      </Container>
    </section>
  );
}
