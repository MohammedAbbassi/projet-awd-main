import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { Container } from "./container";
import { Reveal } from "@/components/motion/reveal";

const STEPS = [
  {
    step: "Étape 1",
    title: "Créez votre boutique",
    detail: "Choisissez votre nom, votre identité visuelle et vos couleurs.",
  },
  {
    step: "Étape 2",
    title: "Ajoutez vos produits",
    detail: "Organisez vos collections, vos prix et vos niveaux de stock.",
  },
  {
    step: "Étape 3",
    title: "Vendez et développez",
    detail: "Suivez vos commandes, vos livraisons et vos campagnes en direct.",
  },
];

export function Cta() {
  return (
    <section className="relative overflow-hidden border-b border-white/10 bg-[#004c3f] py-16 text-white lg:py-24">
      <div
        aria-hidden
        className="pointer-events-none absolute -right-24 -top-24 size-[420px] rounded-full bg-[radial-gradient(circle,rgba(52,211,153,0.28),transparent_68%)] blur-3xl"
      />
      <div
        aria-hidden
        className="pointer-events-none absolute -left-20 bottom-0 size-[320px] rounded-full bg-[radial-gradient(circle,rgba(6,9,8,0.35),transparent_70%)] blur-2xl"
      />

      <Container className="relative max-w-[1320px]">
        <div className="grid grid-cols-12 items-center gap-y-10 lg:gap-x-12">
          <Reveal className="col-span-12 lg:col-span-6">
            <h2 className="display-lg text-white">
              Prêt à lancer votre boutique ?
            </h2>
            <p className="mt-3 max-w-[46ch] text-[15px] leading-relaxed text-white/80">
              Créez votre compte marchand en quelques instants et commencez à vendre partout en
              Tunisie, en Algérie et au Maroc.
            </p>
            <div className="mt-8 flex flex-wrap items-center gap-3.5">
              <Link
                href="/register"
                className="inline-flex h-12 items-center gap-2 rounded-full bg-white px-6 text-[14px] font-semibold text-[#060908] shadow-[0_10px_30px_-8px_rgba(0,0,0,0.4)] transition-all hover:bg-[#e8f5f0]"
              >
                Créer mon compte
                <ArrowRight className="size-4" strokeWidth={2.1} />
              </Link>
              <Link
                href="/login"
                className="inline-flex h-12 items-center rounded-full border border-white/40 bg-white/[0.12] px-6 text-[14px] font-medium text-white backdrop-blur-md transition-colors hover:border-white hover:bg-white/[0.2]"
              >
                Se connecter
              </Link>
            </div>
          </Reveal>

          <Reveal delay={100} className="col-span-12 lg:col-span-6">
            <div className="glass-emerald overflow-hidden rounded-2xl">
              <div className="border-b border-white/15 bg-white/[0.04] px-5 py-3 text-[12px] font-medium text-white/80">
                Comment démarrer
              </div>
              <div className="divide-y divide-white/10">
                {STEPS.map((item) => (
                  <div
                    key={item.step}
                    className="px-5 py-4 transition-colors hover:bg-white/[0.05]"
                  >
                    <p className="text-[11px] font-medium uppercase tracking-[0.06em] text-[#6ee7b7]">
                      {item.step}
                    </p>
                    <p className="mt-1 text-[15px] font-semibold text-white">{item.title}</p>
                    <p className="mt-0.5 text-[13px] text-white/75">{item.detail}</p>
                  </div>
                ))}
              </div>
            </div>
          </Reveal>
        </div>
      </Container>
    </section>
  );
}
