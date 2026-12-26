import Link from "next/link";
import { ArrowRight, Globe2, PackageCheck, ShieldCheck, TrendingUp } from "lucide-react";
import { Container } from "./container";
import { Reveal } from "@/components/motion/reveal";

const BENEFITS = [
  {
    icon: Globe2,
    title: "Pensé pour l'Afrique du Nord",
    description:
      "Vendez en dinar tunisien et adaptez votre boutique aux habitudes des clients en Tunisie, en Algérie et au Maroc.",
  },
  {
    icon: PackageCheck,
    title: "Commandes et stocks synchronisés",
    description:
      "Chaque vente met immédiatement à jour vos quantités disponibles et suit l'expédition jusqu'au client final.",
  },
  {
    icon: TrendingUp,
    title: "Visibilité claire sur vos revenus",
    description:
      "Suivez vos produits phares, vos meilleures campagnes et vos tendances de vente sans tableurs compliqués.",
  },
  {
    icon: ShieldCheck,
    title: "Votre boutique, vos accès",
    description:
      "Gérez sereinement votre équipe et vos boutiques depuis un espace sécurisé et simple à prendre en main.",
  },
];

export function Proof() {
  return (
    <section
      id="avantages"
      className="relative overflow-hidden border-b border-white/10 bg-[#070b0a] py-20 text-white lg:py-28"
    >
      <div
        aria-hidden
        className="pointer-events-none absolute left-[18%] top-1/2 size-[520px] -translate-y-1/2 rounded-full bg-[radial-gradient(circle,rgba(0,128,96,0.2),transparent_68%)] blur-3xl"
      />
      <div
        aria-hidden
        className="pointer-events-none absolute right-[6%] top-16 size-[360px] rounded-full bg-[radial-gradient(circle,rgba(52,211,153,0.12),transparent_70%)] blur-2xl"
      />

      <Container className="relative max-w-[1320px]">
        <div className="grid grid-cols-12 items-start gap-y-10 lg:gap-x-12">
          <Reveal className="col-span-12 lg:col-span-4">
            <h2 className="display-lg text-white">Conçu pour les marchands ambitieux</h2>
            <p className="mt-4 text-[15px] leading-relaxed text-white/70">
              Que vous lanciez votre première marque ou gériez déjà des centaines de commandes par
              mois, MarketLab réunit vos outils essentiels au même endroit.
            </p>
            <Link
              href="/register"
              className="mt-7 inline-flex h-11 items-center gap-2 rounded-full bg-white px-6 text-[13.5px] font-semibold text-[#060908] shadow-[0_8px_24px_-8px_rgba(255,255,255,0.28)] transition-all hover:bg-[#e8f5f0]"
            >
              Ouvrir ma boutique
              <ArrowRight className="size-4" strokeWidth={2} />
            </Link>
          </Reveal>

          <div className="col-span-12 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:col-span-8">
            {BENEFITS.map((item, index) => {
              const Icon = item.icon;
              return (
                <Reveal key={item.title} delay={index * 60}>
                  <div className="glass-dark h-full rounded-2xl p-6 transition-all duration-300 hover:bg-white/[0.08]">
                    <span className="flex size-10 items-center justify-center rounded-xl border border-[#34d399]/25 bg-[#008060]/25 text-[#6ee7b7]">
                      <Icon className="size-5" strokeWidth={1.7} />
                    </span>
                    <h3 className="mt-5 text-[17px] font-semibold text-white">{item.title}</h3>
                    <p className="mt-2 text-[14px] leading-relaxed text-white/65">
                      {item.description}
                    </p>
                  </div>
                </Reveal>
              );
            })}
          </div>
        </div>
      </Container>
    </section>
  );
}
