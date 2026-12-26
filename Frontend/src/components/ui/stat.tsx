import type { ReactNode } from "react";
import { cn } from "@/lib/utils";

export function Stat({
  label,
  value,
  hint,
  accent,
  className,
  size = "md",
}: {
  label: string;
  value: ReactNode;
  hint?: ReactNode;
  accent?: "clay" | "sage" | "saffron" | "vermilion" | "ink";
  className?: string;
  size?: "sm" | "md" | "lg";
}) {
  const accents = {
    clay: "text-[#34d399]",
    sage: "text-[#4ade80]",
    saffron: "text-[#fbbf24]",
    vermilion: "text-[#f87171]",
    ink: "text-white",
  } as const;

  return (
    <div className={cn("flex min-w-0 flex-col justify-between gap-2.5 p-5", className)}>
      <span className="truncate text-[11px] font-medium uppercase tracking-[0.08em] text-white/55">
        {label}
      </span>
      <span
        className={cn(
          "num whitespace-nowrap font-display font-semibold leading-none tracking-[-0.03em]",
          size === "sm" && "text-[20px] xl:text-[22px]",
          size === "md" && "text-[22px] xl:text-[26px]",
          size === "lg" && "text-[22px] xl:text-[27px]",
          accent ? accents[accent] : "text-white",
        )}
      >
        {value}
      </span>
      {hint ? <span className="text-[12px] leading-relaxed text-white/55">{hint}</span> : null}
    </div>
  );
}

export function StatGrid({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <div className={cn("grid grid-cols-2 gap-4 lg:grid-cols-4", className)}>
      {children}
    </div>
  );
}

export function StatCell({ children }: { children: ReactNode }) {
  return (
    <div className="min-w-0 overflow-hidden rounded-2xl border border-white/12 bg-[#0f1715]/70 shadow-[inset_0_1px_0_rgba(255,255,255,0.08),0_16px_40px_-24px_rgba(0,0,0,0.6)] backdrop-blur-xl">
      {children}
    </div>
  );
}
