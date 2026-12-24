const ITEMS = [
  "Campagnes",
  "Contenus",
  "Calendrier éditorial",
  "Comptes sociaux",
  "Commandes",
  "Livraisons",
  "Inventaire",
  "Mouvements de stock",
  "Boutiques",
  "Produits",
  "Analytique",
  "Rapports",
  "Copilote IA",
  "Recommandations",
];

export function Marquee() {
  const track = [...ITEMS, ...ITEMS];
  return (
    <div className="marquee overflow-hidden border-b border-line bg-ink py-3.5 text-bone">
      <div className="marquee-track items-center gap-8">
        {track.map((item, index) => (
          <span
            key={`${item}-${index}`}
            className="flex shrink-0 items-center gap-8 font-mono text-[10.5px] uppercase tracking-[0.18em] text-bone/80"
          >
            {item}
            <span aria-hidden className="size-1 bg-clay" />
          </span>
        ))}
      </div>
    </div>
  );
}
