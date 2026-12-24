import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { Container } from "./container";
import { Reveal } from "@/components/motion/reveal";

const ROWS = [
  {
    title: "Suivez vos ventes",
    description:
      "Chiffre d'affaires, commandes confirmées et alertes de rupture mis à jour en temps réel, sans passer par un tableur.",
    metric: "+18,4 %",
    metricLabel: "Croissance suivie sur 30 jours",
    secondary: "312 commandes / mois",
  },
  {
    title: "Publiez sur vos réseaux",
    description:
      "Préparez vos lancements Instagram, TikTok, Facebook et LinkedIn à l'avance et mesurez clairement ce qui génère des ventes.",
    metric: "48 200",
    metricLabel: "Personnes touchées par semaine",
    secondary: "4 canaux réunis",
  },
  {
    title: "Créez plus vite",
    description:
      "Rédigez vos fiches produit, slogans et présentations de marque à partir de votre catalogue en quelques secondes.",
    metric: "10×",
    metricLabel: "Plus rapide pour lancer un produit",
    secondary: "Adapté à votre marque",
  },
];

export function Workflow() {
  return (
    <section
      id="poste"
      className="relative overflow-hidden border-b border-line bg-white py-20 lg:py-24"
    >
      <Container className="relative max-w-[1320px]">
        <Reveal className="flex flex-col gap-5 sm:flex-row sm:items-end sm:justify-between">
          <div className="max-w-xl">
            <h2 className="display-lg text-ink">
              Moins d&apos;outils. Plus de ventes.
            </h2>
            <p className="mt-3 text-[15.5px] leading-relaxed text-muted">
              Tout l&apos;essentiel pour piloter votre activité quotidienne sans interface surchargée.
            </p>
          </div>
          <Link
            href="/register"
            className="inline-flex h-11 w-fit shrink-0 items-center gap-2 rounded-full bg-ink px-6 text-[13.5px] font-semibold text-white transition-colors hover:bg-[#008060]"
          >
            Créer ma boutique
            <ArrowRight className="size-4" strokeWidth={2} />
          </Link>
        </Reveal>

        <div className="mt-12 border-t border-line">
          {ROWS.map((row, index) => (
            <Reveal
              key={row.title}
              delay={index * 60}
              className="grid grid-cols-12 items-center gap-y-5 border-b border-line py-9 transition-colors hover:bg-[#f7faf9] lg:gap-x-10 lg:px-4"
            >
              <div className="col-span-12 lg:col-span-3">
                <h3 className="font-display text-[24px] font-semibold tracking-[-0.025em] text-ink">
                  {row.title}
                </h3>
              </div>

              <div className="col-span-12 lg:col-span-5">
                <p className="max-w-[46ch] text-[15px] leading-relaxed text-muted">
                  {row.description}
                </p>
              </div>

              <div className="col-span-12 flex items-baseline justify-between gap-4 lg:col-span-4 lg:justify-end lg:text-right">
                <div>
                  <p className="num font-display text-[36px] font-semibold leading-none tracking-[-0.035em] text-[#008060] sm:text-[42px]">
                    {row.metric}
                  </p>
                  <p className="mt-1.5 whitespace-nowrap text-[12.5px] text-muted">{row.metricLabel}</p>
                </div>
                <span className="hidden shrink-0 whitespace-nowrap rounded-full border border-line bg-[#f4f7f6] px-3 py-1 text-[11.5px] font-medium text-ink/75 sm:inline-block lg:hidden xl:inline-block">
                  {row.secondary}
                </span>
              </div>
            </Reveal>
          ))}
        </div>
      </Container>
    </section>
  );
}
