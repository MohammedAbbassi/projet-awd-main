import type { Metadata, Viewport } from "next";
import { Golos_Text, Schibsted_Grotesk } from "next/font/google";
import { Providers } from "@/components/providers";
import "./globals.css";

const golos = Golos_Text({
  variable: "--font-golos",
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
  display: "swap",
});

const schibsted = Schibsted_Grotesk({
  variable: "--font-schibsted",
  subsets: ["latin"],
  weight: ["500", "600", "700"],
  display: "swap",
});

export const metadata: Metadata = {
  title: {
    default: "MarketLab | Plateforme e-commerce tout-en-un",
    template: "%s | MarketLab",
  },
  description:
    "Une plateforme e-commerce tout-en-un pour créer, gérer et développer votre business en Afrique du Nord.",
  applicationName: "MarketLab",
  authors: [{ name: "MarketLab" }],
  keywords: [
    "e-commerce",
    "Tunisie",
    "Algérie",
    "Maroc",
    "marketing",
    "inventaire",
    "analytics",
    "microservices",
  ],
  openGraph: {
    title: "MarketLab | Plateforme e-commerce tout-en-un",
    description:
      "Une plateforme e-commerce tout-en-un pour créer, gérer et développer votre business en Afrique du Nord.",
    type: "website",
  },
};

export const viewport: Viewport = {
  themeColor: "#ffffff",
  width: "device-width",
  initialScale: 1,
  maximumScale: 5,
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html
      lang="fr"
      className={`${golos.variable} ${schibsted.variable}`}
    >
      <body className="min-h-dvh antialiased">
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
