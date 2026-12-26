import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Startup Builder | Tijara360",
  description: "Espace autonome de gestion des projets, idées, business plans et feuilles de route."
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="fr">
      <body>{children}</body>
    </html>
  );
}
