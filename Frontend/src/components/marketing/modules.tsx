"use client";

import * as React from "react";
import Link from "next/link";
import {
  ArrowRight,
  ChartLine,
  ChevronLeft,
  ChevronRight,
  Megaphone,
  Palette,
  Rocket,
  ShoppingBag,
  Sparkles,
  Store,
  Warehouse,
} from "lucide-react";
import { Container } from "./container";
import { Reveal } from "@/components/motion/reveal";

const MODULES = [
  {
    name: "Lancement de projet",
    category: "Idéation",
    icon: Rocket,
    summary:
      "Structurez votre idée, définissez votre marché cible, préparez votre business plan et suivez vos objectifs pas à pas.",
    tags: ["Projets", "Idées", "Objectifs"],
  },
  {
    name: "Studio de marque",
    category: "Identité",
    icon: Palette,
    summary:
      "Créez une image cohérente avec vos couleurs, vos typographies, vos visuels et des palettes inspirées du Maghreb.",
    tags: ["Couleurs", "Logos", "Charte"],
  },
  {
    name: "Boutique & catalogue",
    category: "Vente",
    icon: Store,
    summary:
      "Mettez vos produits en ligne facilement, organisez vos catégories, ajustez vos prix et gérez vos collections.",
    tags: ["Produits", "Prix", "Collections"],
  },
  {
    name: "Suivi des commandes",
    category: "Expédition",
    icon: ShoppingBag,
    summary:
      "Suivez chaque commande de la confirmation jusqu'à la livraison chez votre client, sans rien laisser au hasard.",
    tags: ["Confirmations", "Livraisons", "Clients"],
  },
  {
    name: "Gestion des stocks",
    category: "Logistique",
    icon: Warehouse,
    summary:
      "Connaissez vos quantités disponibles en temps réel, recevez des alertes avant la rupture et suivez vos mouvements.",
    tags: ["Inventaire", "Alertes", "Réassort"],
  },
  {
    name: "Marketing & réseaux",
    category: "Croissance",
    icon: Megaphone,
    summary:
      "Préparez vos campagnes, planifiez vos publications Instagram, TikTok ou Facebook et mesurez ce qui fait vendre.",
    tags: ["Campagnes", "Calendrier", "Réseaux"],
  },
  {
    name: "Tableaux de bord",
    category: "Performance",
    icon: ChartLine,
    summary:
      "Visualisez votre chiffre d'affaires, vos meilleures ventes et l'évolution de votre activité avec des rapports clairs.",
    tags: ["Ventes", "Tendances", "Rapports"],
  },
  {
    name: "Assistant intelligent",
    category: "Gain de temps",
    icon: Sparkles,
    summary:
      "Trouvez un nom de marque, rédigez vos fiches produit et obtenez des conseils adaptés à votre boutique en quelques secondes.",
    tags: ["Slogans", "Fiches produit", "Conseils"],
  },
];

const LOOP_ITEMS = [...MODULES, ...MODULES];
const EDGE_MASK = "linear-gradient(to right, transparent 0%, black 7%, black 93%, transparent 100%)";

function wrapOffset(value: number, period: number): number {
  if (period <= 0) return 0;
  return ((value % period) + period) % period;
}

export function Modules() {
  const trackRef = React.useRef<HTMLDivElement>(null);
  const offsetRef = React.useRef(0);
  const velocityRef = React.useRef(0);
  const dragRef = React.useRef({
    active: false,
    startX: 0,
    lastX: 0,
    lastTime: 0,
    moved: false,
    pauseUntil: 0,
  });
  const [dragging, setDragging] = React.useState(false);

  React.useEffect(() => {
    const track = trackRef.current;
    if (!track) return;

    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    let frameId = 0;
    let lastTimestamp = performance.now();

    const tick = (now: number) => {
      const dt = Math.min((now - lastTimestamp) / 1000, 0.05);
      lastTimestamp = now;

      const period = track.scrollWidth / 2;
      if (period > 0) {
        if (!dragRef.current.active) {
          if (Math.abs(velocityRef.current) > 1) {
            offsetRef.current += velocityRef.current * dt;
            velocityRef.current *= Math.pow(0.08, dt);
          } else {
            velocityRef.current = 0;
            if (!reduceMotion && now >= dragRef.current.pauseUntil) {
              offsetRef.current += 44 * dt;
            }
          }
        }
        offsetRef.current = wrapOffset(offsetRef.current, period);
        track.style.transform = `translate3d(${-offsetRef.current}px, 0, 0)`;
      }

      frameId = window.requestAnimationFrame(tick);
    };

    frameId = window.requestAnimationFrame(tick);
    return () => window.cancelAnimationFrame(frameId);
  }, []);

  function nudge(direction: 1 | -1) {
    dragRef.current.pauseUntil = performance.now() + 900;
    velocityRef.current = direction * 780;
  }

  function onPointerDown(event: React.PointerEvent<HTMLDivElement>) {
    if (event.button !== 0 && event.pointerType === "mouse") return;
    dragRef.current.active = true;
    dragRef.current.startX = event.clientX;
    dragRef.current.lastX = event.clientX;
    dragRef.current.lastTime = performance.now();
    dragRef.current.moved = false;
    velocityRef.current = 0;
    setDragging(true);
    event.currentTarget.setPointerCapture(event.pointerId);
  }

  function onPointerMove(event: React.PointerEvent<HTMLDivElement>) {
    if (!dragRef.current.active) return;
    const now = performance.now();
    const dx = event.clientX - dragRef.current.lastX;
    const dt = Math.max((now - dragRef.current.lastTime) / 1000, 0.008);

    if (Math.abs(event.clientX - dragRef.current.startX) > 6) {
      dragRef.current.moved = true;
    }

    offsetRef.current -= dx;
    velocityRef.current = (-dx / dt) * 0.65;
    dragRef.current.lastX = event.clientX;
    dragRef.current.lastTime = now;
  }

  function endDrag(event: React.PointerEvent<HTMLDivElement>) {
    if (!dragRef.current.active) return;
    dragRef.current.active = false;
    dragRef.current.pauseUntil = performance.now() + 1100;
    setDragging(false);
    if (event.currentTarget.hasPointerCapture(event.pointerId)) {
      event.currentTarget.releasePointerCapture(event.pointerId);
    }
  }

  function onClickCapture(event: React.MouseEvent<HTMLDivElement>) {
    if (dragRef.current.moved) {
      event.preventDefault();
      event.stopPropagation();
      dragRef.current.moved = false;
    }
  }

  return (
    <section
      id="modules"
      className="relative overflow-hidden border-b border-line bg-[#eef3f1] py-20 lg:py-28"
    >
      <div
        aria-hidden
        className="pointer-events-none absolute -left-32 top-20 size-[440px] rounded-full bg-[radial-gradient(circle,rgba(0,128,96,0.14),transparent_68%)] blur-3xl"
      />
      <div
        aria-hidden
        className="pointer-events-none absolute -right-24 bottom-12 size-[380px] rounded-full bg-[radial-gradient(circle,rgba(12,14,16,0.08),transparent_70%)] blur-2xl"
      />

      <Container className="relative max-w-[1320px]">
        <Reveal className="max-w-xl">
          <h2 className="display-lg text-ink">
            Tout pour lancer et développer votre marque.
          </h2>
          <p className="mt-3 text-[15.5px] leading-relaxed text-muted">
            Faites glisser les cartes pour découvrir les outils pensés pour les marchands.
          </p>
        </Reveal>
      </Container>

      <Reveal delay={80} className="relative mt-10">
        <div className="mx-auto flex max-w-[1440px] items-center gap-2 px-3 sm:px-6 lg:gap-4 lg:px-8">
          <button
            type="button"
            onClick={() => nudge(-1)}
            aria-label="Défiler vers la gauche"
            className="hidden size-12 shrink-0 items-center justify-center rounded-full border border-ink/20 bg-white/85 text-ink shadow-md backdrop-blur-md transition-all hover:border-ink/50 hover:bg-white md:flex"
          >
            <ChevronLeft className="size-5" strokeWidth={2} />
          </button>

          <div
            onPointerDown={onPointerDown}
            onPointerMove={onPointerMove}
            onPointerUp={endDrag}
            onPointerCancel={endDrag}
            onClickCapture={onClickCapture}
            style={{ maskImage: EDGE_MASK, WebkitMaskImage: EDGE_MASK }}
            className={`relative flex-1 overflow-hidden py-5 select-none touch-pan-y ${
              dragging ? "cursor-grabbing" : "cursor-grab"
            }`}
          >
            <div ref={trackRef} className="flex w-max gap-5 pr-5 will-change-transform">
              {LOOP_ITEMS.map((module, index) => {
                const Icon = module.icon;
                return (
                  <article
                    key={`${module.name}-${index}`}
                    className="glass-light relative flex min-h-[340px] w-[80vw] max-w-[410px] shrink-0 flex-col justify-between rounded-3xl p-7 transition-shadow duration-300 hover:bg-white/88 hover:shadow-[0_24px_56px_-22px_rgba(12,14,16,0.18)] sm:w-[375px] sm:p-8"
                  >
                    <div>
                      <span className="flex size-12 items-center justify-center rounded-2xl bg-ink text-white">
                        <Icon className="size-5" strokeWidth={1.8} />
                      </span>

                      <h3 className="mt-7 font-display text-[28px] font-semibold leading-tight tracking-[-0.03em] text-ink">
                        {module.name}
                      </h3>
                      <p className="mt-3 text-[14.5px] leading-relaxed text-muted">
                        {module.summary}
                      </p>
                    </div>

                    <div className="mt-8 space-y-5 border-t border-ink/10 pt-5">
                      <div className="flex flex-wrap gap-2">
                        {module.tags.map((tag) => (
                          <span
                            key={tag}
                            className="rounded-full border border-ink/10 bg-white/75 px-3 py-1 text-[11.5px] font-medium text-ink/75"
                          >
                            {tag}
                          </span>
                        ))}
                      </div>

                      <div className="flex items-center justify-between gap-3">
                        <span className="text-[12.5px] font-medium text-muted">
                          {module.category}
                        </span>
                        <Link
                          href="/register"
                          draggable={false}
                          className="inline-flex h-10 items-center gap-2 rounded-full bg-ink px-4 text-[13px] font-semibold text-white transition-colors hover:bg-[#008060]"
                        >
                          Essayer
                          <ArrowRight className="size-3.5" strokeWidth={2} />
                        </Link>
                      </div>
                    </div>
                  </article>
                );
              })}
            </div>
          </div>

          <button
            type="button"
            onClick={() => nudge(1)}
            aria-label="Défiler vers la droite"
            className="hidden size-12 shrink-0 items-center justify-center rounded-full bg-ink text-white shadow-md transition-all hover:bg-[#008060] md:flex"
          >
            <ChevronRight className="size-5" strokeWidth={2} />
          </button>
        </div>
      </Reveal>
    </section>
  );
}
