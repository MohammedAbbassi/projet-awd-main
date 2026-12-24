import Link from "next/link";
import { ShoppingCart } from "lucide-react";
import { cn } from "@/lib/utils";

export function Glyph({
  className,
  inverted = false,
}: {
  className?: string;
  inverted?: boolean;
}) {
  return (
    <span
      aria-hidden
      className={cn(
        "inline-flex size-6 shrink-0 items-center justify-center rounded-md",
        inverted ? "bg-[#008060] text-white" : "bg-clay text-bone",
        className,
      )}
    >
      <ShoppingCart className="size-3.5" strokeWidth={2.1} />
    </span>
  );
}

export function Logo({
  className,
  compact = false,
  inverted = false,
}: {
  className?: string;
  compact?: boolean;
  inverted?: boolean;
}) {
  return (
    <span className={cn("inline-flex items-center gap-2.5", className)}>
      <Glyph
        inverted={inverted}
        className={compact ? "size-5" : "size-6"}
      />
      <span
        className={cn(
          "font-display font-semibold leading-none tracking-[-0.03em]",
          compact ? "text-[16px]" : "text-[19px]",
        )}
      >
        <span className={inverted ? "text-white" : "text-ink"}>Market</span>
        <span className={inverted ? "text-[#6ee7b7]" : "text-clay"}>Lab</span>
      </span>
    </span>
  );
}

export function LogoLink({
  className,
  compact,
  inverted,
  href = "/",
}: {
  className?: string;
  compact?: boolean;
  inverted?: boolean;
  href?: string;
}) {
  return (
    <Link href={href} aria-label="MarketLab, accueil" className={cn("inline-flex", className)}>
      <Logo compact={compact} inverted={inverted} />
    </Link>
  );
}
