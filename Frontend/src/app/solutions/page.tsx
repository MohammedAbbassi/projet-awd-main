import Link from "next/link";
import {
  ArrowRight,
  ChartLine,
  Megaphone,
  Palette,
  Rocket,
  ShoppingBag,
  Sparkles,
  Store,
  Warehouse,
} from "lucide-react";
import { SiteNav } from "@/components/marketing/site-nav";
import { Footer } from "@/components/marketing/footer";
import { Container } from "@/components/marketing/container";
import { Reveal } from "@/components/motion/reveal";

const SOLUTIONS = [
  {
    icon: Rocket,
    category: "Lancement",
    title: "Structurez votre projet avant d'ouvrir",
    description:
      "Notez vos idées marché, définissez votre offre, préparez votre business plan et suivez vos objectifs et tâches au même endroit.",
    points: ["Validation d'idées", "Plan financier estimatif", "Jalons & tâches"],
  },
  {
    icon: Palette,
    category: "Identité",
    title: "Construisez une marque reconnaissable",
    description:
      "Choisissez vos couleurs, vos polices, votre ton éditorial et centralisez vos logos et bannières avec des palettes adaptées à la région.",
    points: ["Palettes Maghreb", "Aperçu en direct", "Brand kit exportable"],
  },
  {
    icon: Store,
    category: "Boutique",
    title: "Mettez vos produits en ligne sans effort",
    description:
      "Créez vos boutiques, classez vos collections par catégorie et mettez à jour vos prix, descriptions et statuts instantanément.",
    points: ["Multi-boutiques", "Catégories claires", "Fiches complètes"],
  },
  {
    icon: ShoppingBag,
    category: "Commandes",
    title: "Pilotez vos livraisons de bout en bout",
    description:
      "Chaque commande est suivie depuis sa création jusqu'à la remise au client final, avec suivi du transporteur et du statut.",
    points: ["Suivi de livraison", "Historique client", "Annulations propres"],
  },
  {
    icon: Warehouse,
    category: "Stocks",
    title: "Anticipez les ruptures avant qu'elles n'arrivent",
    description:
      "Gardez un inventaire fiable par référence, configurez vos seuils d'alerte et tracez chaque entrée, sortie ou ajustement.",
    points: ["Seuils d'alerte", "Mouvements tracés", "Réassort rapide"],
  },
  {
    icon: Megaphone,
    category: "Marketing",
    title: "Transformez vos réseaux en canal de vente",
    description:
      "Organisez vos campagnes, planifiez vos publications Instagram, TikTok, Facebook ou LinkedIn et mesurez l'engagement réel.",
    points: ["Calendrier éditorial", "Multi-plateformes", "Portée suivie"],
  },
  {
    icon: ChartLine,
    category: "Performance",
    title: "Comprenez ce qui fait grandir votre boutique",
    description:
      "Visualisez vos ventes sur la période, identifiez vos meilleurs produits et générez des rapports exploitables en un clic.",
    points: ["Chiffre d'affaires", "Top produits", "Rapports exportables"],
  },
  {
    icon: Sparkles,
    category: "Assistant",
    title: "Gagnez des heures sur la rédaction",
    description:
      "Trouvez des noms de marque, des slogans, des fiches produit et des recommandations concrètes adaptées à votre activité.",
    points: ["Noms & slogans", "Fiches produit", "Recommandations"],
  },
];

export default function SolutionsPage() {
  return (
    <div className="min-h-dvh bg-white text-ink">
      <SiteNav />
      <main>
        <section className="relative overflow-hidden border-b border-white/10 bg-[#060908] pb-20 pt-32 text-white lg:pt-40">
          <div
            aria-hidden
            className="pointer-events-none absolute inset-0 bg-[radial-gradient(50%_50%_at_70%_20%,rgba(0,128,96,0.2),transparent_70%)]"
          />
          <Container className="relative max-w-[1320px]">
            <h1 className="display-xl max-w-[18ch] text-white">
              Chaque outil qu&apos;il faut pour vendre mieux.
            </h1>
            <p className="mt-5 max-w-[54ch] text-[16px] leading-relaxed text-white/70">
              De la première idée jusqu&apos;à la livraison client, MarketLab remplace les outils
              dispersés par un seul espace cohérent.
            </p>
            <div className="mt-8 flex flex-wrap gap-3.5">
              <Link
                href="/register"
                className="inline-flex h-12 items-center gap-2 rounded-full bg-white px-6 text-[14px] font-semibold text-[#060908] transition-colors hover:bg-[#e8f5f0]"
              >
                Créer ma boutique
                <ArrowRight className="size-4" strokeWidth={2} />
              </Link>
              <Link
                href="/tarifs"
                className="inline-flex h-12 items-center rounded-full border border-white/35 bg-white/[0.1] px-6 text-[14px] font-medium text-white backdrop-blur-md transition-colors hover:bg-white/[0.16]"
              >
                Voir les tarifs
              </Link>
            </div>
          </Container>
        </section>

        <section className="bg-[#f4f7f6] py-20 lg:py-24">
          <Container className="max-w-[1320px]">
            <div className="divide-y divide-line border-y border-line">
              {SOLUTIONS.map((item, index) => {
                const Icon = item.icon;
                return (
                  <Reveal
                    key={item.title}
                    delay={index * 35}
                    className="grid grid-cols-12 items-start gap-y-5 py-9 lg:gap-x-10"
                  >
                    <div className="col-span-12 flex items-center gap-3 lg:col-span-3">
                      <span className="flex size-10 items-center justify-center rounded-xl bg-ink text-white">
                        <Icon className="size-4.5" strokeWidth={1.8} />
                      </span>
                      <span className="text-[13px] font-semibold text-muted">{item.category}</span>
                    </div>
                    <div className="col-span-12 lg:col-span-5">
                      <h2 className="font-display text-[24px] font-semibold leading-tight tracking-[-0.025em] text-ink">
                        {item.title}
                      </h2>
                      <p className="mt-2.5 text-[14.5px] leading-relaxed text-muted">
                        {item.description}
                      </p>
                    </div>
                    <div className="col-span-12 flex flex-wrap gap-2 lg:col-span-4 lg:justify-end">
                      {item.points.map((point) => (
                        <span
                          key={point}
                          className="rounded-full border border-ink/10 bg-white/80 px-3 py-1.5 text-[12px] font-medium text-ink/80"
                        >
                          {point}
                        </span>
                      ))}
                    </div>
                  </Reveal>
                );
              })}
            </div>
          </Container>
        </section>
      </main>
      <Footer />
    </div>
  );
}
