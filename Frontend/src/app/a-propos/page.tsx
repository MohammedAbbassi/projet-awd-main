import Link from "next/link";
import { ArrowRight } from "lucide-react";
import { SiteNav } from "@/components/marketing/site-nav";
import { Footer } from "@/components/marketing/footer";
import { Container } from "@/components/marketing/container";
import { Reveal } from "@/components/motion/reveal";

const PRINCIPLES = [
  {
    title: "Pensé pour la réalité locale",
    description:
      "Du dinar tunisien à la gestion des livraisons régionales, chaque parcours tient compte du terrain au Maghreb.",
  },
  {
    title: "Simple dès le premier jour",
    description:
      "Pas besoin d'équipe technique ni d'empilement d'outils : créez, vendez et suivez vos chiffres dans un seul espace.",
  },
  {
    title: "Fait pour durer",
    description:
      "Une plateforme fiable qui accompagne aussi bien une première boutique qu'une marque en forte croissance.",
  },
];

export default function AProposPage() {
  return (
    <div className="min-h-dvh bg-white text-ink">
      <SiteNav />
      <main>
        <section className="relative overflow-hidden border-b border-white/10 bg-[#060908] pb-20 pt-32 text-white lg:pt-40">
          <div
            aria-hidden
            className="pointer-events-none absolute inset-0 bg-[radial-gradient(50%_50%_at_25%_30%,rgba(0,128,96,0.2),transparent_70%)]"
          />
          <Container className="relative max-w-[1320px]">
            <h1 className="display-xl max-w-[18ch] text-white">
              Rendre le commerce en ligne accessible à chaque créateur.
            </h1>
            <p className="mt-5 max-w-[56ch] text-[16px] leading-relaxed text-white/70">
              MarketLab aide les entrepreneurs, artisans et marques de Tunisie, d&apos;Algérie et
              du Maroc à lancer leur boutique, bâtir leur image et piloter leur croissance.
            </p>
          </Container>
        </section>

        <section className="bg-white py-20 lg:py-24">
          <Container className="max-w-[1320px]">
            <div className="grid grid-cols-12 gap-y-10 lg:gap-x-12">
              <div className="col-span-12 lg:col-span-5">
                <h2 className="display-lg text-ink">Notre mission</h2>
              </div>
              <div className="col-span-12 space-y-5 text-[16px] leading-relaxed text-muted lg:col-span-7">
                <p>
                  Trop de vendeurs perdent du temps entre les messages privés, les fichiers Excel
                  et les outils marketing séparés. Notre objectif est de réunir toute la chaîne
                  dans une expérience claire et rapide.
                </p>
                <p>
                  De la première idée jusqu&apos;à l&apos;expédition quotidienne, MarketLab donne
                  aux équipes ambitieuses les mêmes standards que les grandes enseignes.
                </p>
              </div>
            </div>

            <div className="mt-16 grid grid-cols-1 gap-6 border-t border-line pt-12 md:grid-cols-3">
              {PRINCIPLES.map((item, index) => (
                <Reveal key={item.title} delay={index * 60}>
                  <h3 className="font-display text-[22px] font-semibold text-ink">
                    {item.title}
                  </h3>
                  <p className="mt-3 text-[14.5px] leading-relaxed text-muted">
                    {item.description}
                  </p>
                </Reveal>
              ))}
            </div>

            <div className="mt-16 rounded-3xl bg-[#004c3f] p-8 text-white sm:p-12">
              <div className="flex flex-col gap-6 sm:flex-row sm:items-center sm:justify-between">
                <div>
                  <h2 className="display-md text-white">Prêt à démarrer ?</h2>
                  <p className="mt-2 text-[15px] text-white/80">
                    Ouvrez votre espace marchand en moins d&apos;une minute.
                  </p>
                </div>
                <Link
                  href="/register"
                  className="inline-flex h-12 w-fit shrink-0 items-center gap-2 rounded-full bg-white px-6 text-[14px] font-semibold text-[#060908] transition-colors hover:bg-[#e8f5f0]"
                >
                  Créer ma boutique
                  <ArrowRight className="size-4" strokeWidth={2} />
                </Link>
              </div>
            </div>
          </Container>
        </section>
      </main>
      <Footer />
    </div>
  );
}
