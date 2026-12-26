import Link from "next/link";
import { Logo } from "@/components/brand";
import { Container } from "./container";

const COLUMNS = [
  {
    label: "Plateforme",
    links: [
      { label: "Accueil", href: "/" },
      { label: "Solutions", href: "/solutions" },
      { label: "Tarifs", href: "/tarifs" },
    ],
  },
  {
    label: "Communauté",
    links: [
      { label: "Rejoindre", href: "/communaute" },
      { label: "À propos", href: "/a-propos" },
    ],
  },
  {
    label: "Espace marchand",
    links: [
      { label: "Tableau de bord", href: "/app" },
      { label: "Boutique", href: "/app/products" },
      { label: "Commandes", href: "/app/orders" },
      { label: "Marketing", href: "/app/campaigns" },
    ],
  },
  {
    label: "Compte",
    links: [
      { label: "Créer une boutique", href: "/register" },
      { label: "Se connecter", href: "/login" },
      { label: "Paramètres", href: "/app/settings" },
    ],
  },
];

export function Footer() {
  return (
    <footer className="bg-[#060908] py-14 text-white">
      <Container className="max-w-[1320px]">
        <div className="grid grid-cols-12 gap-y-10 lg:gap-x-8">
          <div className="col-span-12 lg:col-span-4">
            <Logo inverted />
            <p className="mt-3 max-w-[30ch] text-[13.5px] leading-relaxed text-white/65">
              Plateforme e-commerce tout-en-un pour créer, gérer et développer votre marque en
              Afrique du Nord.
            </p>
            <p className="mt-5 text-[12px] text-white/50">
              Tunisie · Algérie · Maroc
            </p>
          </div>

          {COLUMNS.map((column) => (
            <div key={column.label} className="col-span-6 sm:col-span-3 lg:col-span-2">
              <p className="mb-3 text-[12px] font-semibold text-white/85">
                {column.label}
              </p>
              <ul className="space-y-2.5">
                {column.links.map((link) => (
                  <li key={link.label}>
                    <Link
                      href={link.href}
                      className="text-[13px] text-white/60 transition-colors hover:text-white"
                    >
                      {link.label}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </div>

        <div className="mt-12 flex flex-col gap-2 border-t border-white/10 pt-5 text-[12px] text-white/50 sm:flex-row sm:items-center sm:justify-between">
          <p>© 2026 MarketLab · Tous droits réservés</p>
          <p>Boutiques · Commandes · Marketing · Croissance</p>
        </div>
      </Container>
    </footer>
  );
}
