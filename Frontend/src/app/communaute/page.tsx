import Link from "next/link";
import { ArrowRight, BookOpen, Calendar, MessageSquare, Users } from "lucide-react";
import { SiteNav } from "@/components/marketing/site-nav";
import { Footer } from "@/components/marketing/footer";
import { Container } from "@/components/marketing/container";
import { Reveal } from "@/components/motion/reveal";

const SPACES = [
  {
    icon: MessageSquare,
    title: "Entraide entre marchands",
    description:
      "Posez vos questions sur la livraison, la photo produit, la gestion de stock ou les publicités locales.",
  },
  {
    icon: BookOpen,
    title: "Guides pratiques",
    description:
      "Des fiches concrètes pour fixer vos prix, lancer une première collection et fidéliser vos clients.",
  },
  {
    icon: Calendar,
    title: "Ateliers en direct",
    description:
      "Des sessions régulières dédiées au branding, aux réseaux sociaux et au pilotage de boutique.",
  },
  {
    icon: Users,
    title: "Réseau régional",
    description:
      "Échangez avec des créateurs, artisans et entrepreneurs basés en Tunisie, en Algérie et au Maroc.",
  },
];

const EVENTS = [
  {
    date: "14 janv.",
    city: "Tunis & En ligne",
    title: "Construire une identité de marque qui vend sur Instagram",
  },
  {
    date: "28 janv.",
    city: "Casablanca & En ligne",
    title: "Optimiser la livraison et réduire les retours au Maghreb",
  },
  {
    date: "11 fév.",
    city: "Alger & En ligne",
    title: "Préparer ses stocks et ses campagnes pour les temps forts",
  },
];

export default function CommunautePage() {
  return (
    <div className="min-h-dvh bg-white text-ink">
      <SiteNav />
      <main>
        <section className="relative overflow-hidden border-b border-white/10 bg-[#060908] pb-20 pt-32 text-white lg:pt-40">
          <div
            aria-hidden
            className="pointer-events-none absolute inset-0 bg-[radial-gradient(50%_50%_at_75%_25%,rgba(0,128,96,0.2),transparent_70%)]"
          />
          <Container className="relative max-w-[1320px]">
            <h1 className="display-xl max-w-[18ch] text-white">
              Apprenez avec des marchands qui construisent chaque jour.
            </h1>
            <p className="mt-5 max-w-[54ch] text-[16px] leading-relaxed text-white/70">
              Guides concrets, ateliers en ligne et retours d&apos;expérience partagés par des
              entrepreneurs d&apos;Afrique du Nord.
            </p>
            <Link
              href="/register"
              className="mt-8 inline-flex h-12 items-center gap-2 rounded-full bg-white px-6 text-[14px] font-semibold text-[#060908] transition-colors hover:bg-[#e8f5f0]"
            >
              Rejoindre la communauté
              <ArrowRight className="size-4" strokeWidth={2} />
            </Link>
          </Container>
        </section>

        <section className="bg-[#f4f7f6] py-20">
          <Container className="max-w-[1320px]">
            <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
              {SPACES.map((space, index) => {
                const Icon = space.icon;
                return (
                  <Reveal key={space.title} delay={index * 55}>
                    <div className="glass-light h-full rounded-3xl p-7">
                      <span className="flex size-11 items-center justify-center rounded-2xl bg-ink text-white">
                        <Icon className="size-5" strokeWidth={1.8} />
                      </span>
                      <h2 className="mt-6 font-display text-[22px] font-semibold text-ink">
                        {space.title}
                      </h2>
                      <p className="mt-2.5 text-[14.5px] leading-relaxed text-muted">
                        {space.description}
                      </p>
                    </div>
                  </Reveal>
                );
              })}
            </div>
          </Container>
        </section>

        <section className="border-t border-line bg-white py-20">
          <Container className="max-w-[1320px]">
            <h2 className="display-lg text-ink">Prochains rendez-vous</h2>
            <div className="mt-8 divide-y divide-line border-y border-line">
              {EVENTS.map((event) => (
                <div
                  key={event.title}
                  className="grid grid-cols-12 items-center gap-y-2 py-6"
                >
                  <span className="col-span-4 font-mono text-[13px] font-medium text-clay sm:col-span-2">
                    {event.date}
                  </span>
                  <h3 className="col-span-12 text-[17px] font-semibold text-ink sm:col-span-7">
                    {event.title}
                  </h3>
                  <span className="col-span-12 text-[13px] text-muted sm:col-span-3 sm:text-right">
                    {event.city}
                  </span>
                </div>
              ))}
            </div>
          </Container>
        </section>
      </main>
      <Footer />
    </div>
  );
}
