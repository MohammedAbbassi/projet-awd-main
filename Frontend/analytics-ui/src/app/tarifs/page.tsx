"use client";

import * as React from "react";
import Link from "next/link";
import { ArrowRight, Check } from "lucide-react";
import { SiteNav } from "@/components/marketing/site-nav";
import { Footer } from "@/components/marketing/footer";
import { Container } from "@/components/marketing/container";
import { Reveal } from "@/components/motion/reveal";
import { cn } from "@/lib/utils";

const PLANS = [
  {
    name: "Starter",
    description: "Pour lancer sa première boutique et valider son offre.",
    monthly: 0,
    annual: 0,
    cta: "Commencer gratuitement",
    highlighted: false,
    features: [
      "1 boutique active",
      "Jusqu'à 50 produits",
      "Suivi des commandes et livraisons",
      "Studio de marque et palettes Maghreb",
      "Support par email",
    ],
  },
  {
    name: "Croissance",
    description: "Pour les marques actives qui vendent chaque semaine.",
    monthly: 79,
    annual: 64,
    cta: "Choisir Croissance",
    highlighted: true,
    features: [
      "Jusqu'à 5 boutiques",
      "Produits illimités",
      "Alertes de stock automatiques",
      "Calendrier marketing & réseaux sociaux",
      "Analyses détaillées et rapports",
      "Assistant intelligent inclus",
    ],
  },
  {
    name: "Entreprise",
    description: "Pour les équipes avec plusieurs marques ou entrepôts.",
    monthly: 199,
    annual: 159,
    cta: "Contacter l'équipe",
    highlighted: false,
    features: [
      "Boutiques illimitées",
      "Accès multi-utilisateurs et rôles",
      "Rapports personnalisés à la demande",
      "Accompagnement dédié au lancement",
      "Support prioritaire 7j/7",
    ],
  },
];

const FAQS = [
  {
    q: "Puis-je changer d'offre à tout moment ?",
    a: "Oui, vous pouvez passer d'une formule à une autre dès que votre activité évolue, sans perdre vos données ni vos commandes.",
  },
  {
    q: "Y a-t-il un engagement sur la formule mensuelle ?",
    a: "Aucun engagement. Vous pouvez arrêter ou modifier votre abonnement quand vous le souhaitez.",
  },
  {
    q: "Les prix sont-ils adaptés au marché maghrébin ?",
    a: "Oui, la facturation et la gestion de vos boutiques sont pensées pour la Tunisie, l'Algérie et le Maroc.",
  },
];

export default function TarifsPage() {
  const [annual, setAnnual] = React.useState(true);

  return (
    <div className="min-h-dvh bg-white text-ink">
      <SiteNav />
      <main>
        <section className="relative overflow-hidden border-b border-white/10 bg-[#060908] pb-16 pt-32 text-white lg:pt-40">
          <div
            aria-hidden
            className="pointer-events-none absolute inset-0 bg-[radial-gradient(50%_50%_at_50%_0%,rgba(0,128,96,0.22),transparent_70%)]"
          />
          <Container className="relative max-w-[1320px] text-center">
            <h1 className="display-xl mx-auto max-w-[16ch] text-white">
              Des tarifs clairs pour grandir sereinement.
            </h1>
            <p className="mx-auto mt-5 max-w-[50ch] text-[16px] leading-relaxed text-white/70">
              Commencez gratuitement, puis passez à une formule supérieure lorsque vos ventes
              décollent.
            </p>

            <div className="mt-8 inline-flex items-center gap-1 rounded-full border border-white/15 bg-white/[0.08] p-1 backdrop-blur-md">
              <button
                type="button"
                onClick={() => setAnnual(false)}
                className={cn(
                  "rounded-full px-5 py-2 text-[13px] font-medium transition-all",
                  !annual ? "bg-white text-[#060908]" : "text-white/75 hover:text-white",
                )}
              >
                Mensuel
              </button>
              <button
                type="button"
                onClick={() => setAnnual(true)}
                className={cn(
                  "rounded-full px-5 py-2 text-[13px] font-medium transition-all",
                  annual ? "bg-white text-[#060908]" : "text-white/75 hover:text-white",
                )}
              >
                Annuel (-20 %)
              </button>
            </div>
          </Container>
        </section>

        <section className="bg-[#f4f7f6] py-20">
          <Container className="max-w-[1320px]">
            <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
              {PLANS.map((plan, index) => {
                const price = annual ? plan.annual : plan.monthly;
                return (
                  <Reveal key={plan.name} delay={index * 60}>
                    <div
                      className={cn(
                        "flex h-full flex-col justify-between rounded-3xl p-8 transition-all",
                        plan.highlighted
                          ? "bg-[#060908] text-white shadow-[0_24px_64px_-24px_rgba(0,0,0,0.45)] ring-1 ring-[#008060]/50"
                          : "glass-light text-ink",
                      )}
                    >
                      <div>
                        <h2 className="font-display text-[24px] font-semibold">{plan.name}</h2>
                        <p
                          className={cn(
                            "mt-2 text-[14px] leading-relaxed",
                            plan.highlighted ? "text-white/70" : "text-muted",
                          )}
                        >
                          {plan.description}
                        </p>

                        <div className="mt-7 flex items-baseline gap-1.5">
                          <span className="num font-display text-[44px] font-semibold leading-none tracking-[-0.03em]">
                            {price === 0 ? "0" : price}
                          </span>
                          <span
                            className={cn(
                              "text-[14px] font-medium",
                              plan.highlighted ? "text-white/70" : "text-muted",
                            )}
                          >
                            TND / mois
                          </span>
                        </div>

                        <ul className="mt-7 space-y-3 border-t border-current/10 pt-6 text-[14px]">
                          {plan.features.map((feature) => (
                            <li key={feature} className="flex items-start gap-2.5">
                              <Check
                                className={cn(
                                  "mt-0.5 size-4 shrink-0",
                                  plan.highlighted ? "text-[#6ee7b7]" : "text-clay",
                                )}
                                strokeWidth={2.2}
                              />
                              <span
                                className={plan.highlighted ? "text-white/85" : "text-ink/85"}
                              >
                                {feature}
                              </span>
                            </li>
                          ))}
                        </ul>
                      </div>

                      <Link
                        href="/register"
                        className={cn(
                          "mt-8 inline-flex h-12 items-center justify-center gap-2 rounded-full text-[14px] font-semibold transition-all",
                          plan.highlighted
                            ? "bg-white text-[#060908] hover:bg-[#e8f5f0]"
                            : "bg-ink text-white hover:bg-[#008060]",
                        )}
                      >
                        {plan.cta}
                        <ArrowRight className="size-4" strokeWidth={2} />
                      </Link>
                    </div>
                  </Reveal>
                );
              })}
            </div>
          </Container>
        </section>

        <section className="border-t border-line bg-white py-20">
          <Container className="max-w-[820px]">
            <h2 className="display-lg text-ink">Questions fréquentes</h2>
            <div className="mt-8 divide-y divide-line border-y border-line">
              {FAQS.map((item) => (
                <div key={item.q} className="py-6">
                  <h3 className="text-[16px] font-semibold text-ink">{item.q}</h3>
                  <p className="mt-2 text-[14.5px] leading-relaxed text-muted">{item.a}</p>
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
