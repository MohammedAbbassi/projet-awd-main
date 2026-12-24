import { SiteNav } from "@/components/marketing/site-nav";
import { Hero } from "@/components/marketing/hero";
import { Modules } from "@/components/marketing/modules";
import { Workflow } from "@/components/marketing/workflow";
import { Proof } from "@/components/marketing/proof";
import { Cta } from "@/components/marketing/cta";
import { Footer } from "@/components/marketing/footer";

export default function LandingPage() {
  return (
    <div className="min-h-dvh bg-bone text-ink">
      <SiteNav />
      <main>
        <Hero />
        <Modules />
        <Workflow />
        <Proof />
        <Cta />
      </main>
      <Footer />
    </div>
  );
}
